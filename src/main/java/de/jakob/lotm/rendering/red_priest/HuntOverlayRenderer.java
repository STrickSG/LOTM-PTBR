package de.jakob.lotm.rendering.red_priest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.red_priest.CullAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.WeaknessInvestigationAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.hunt.CullTiming;
import de.jakob.lotm.beyonders.abilities.red_priest.hunt.WeakSpots;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class HuntOverlayRenderer {

    private static final double CULL_RANGE = 32;

    private HuntOverlayRenderer() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            RedPriestClient.clear();
            return;
        }
        long now = mc.level.getGameTime();
        RedPriestClient.WEAK_SPOTS.values().removeIf(s -> s.expires() < now);
        RedPriestClient.WEAK_HITS.removeIf(f -> now - f.start() > 14);
        RedPriestClient.CULL_HITS.removeIf(f -> now - f.start() > 12);
        if (RedPriestClient.CULL_STARTS.size() > 256) RedPriestClient.CULL_STARTS.clear();

        if (!CullAbility.isActive(player)) {
            RedPriestClient.LAST_SEEN.clear();
            RedPriestClient.VISIBLE.clear();
            return;
        }
        Vec3 eye = player.getEyePosition();
        RedPriestClient.VISIBLE.clear();
        for (LivingEntity e : enemies(mc, player)) {
            boolean visible = sees(mc, eye, e);
            RedPriestClient.VISIBLE.put(e.getId(), visible);
            if (visible) RedPriestClient.LAST_SEEN.put(e.getId(), now);
        }
        RedPriestClient.LAST_SEEN.values().removeIf(t -> now - t > RedPriestClient.CULL_MEMORY + 20);
    }

    private static List<LivingEntity> enemies(Minecraft mc, LocalPlayer player) {
        var allies = player.getData(ModAttachments.ALLY_COMPONENT);
        AABB box = player.getBoundingBox().inflate(CULL_RANGE);
        return mc.level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isInvisible()
                && !e.isSpectator() && !allies.isAlly(e.getUUID()) && e.distanceToSqr(player) <= CULL_RANGE * CULL_RANGE);
    }

    private static boolean sees(Minecraft mc, Vec3 eye, LivingEntity e) {
        for (Vec3 p : new Vec3[]{e.getEyePosition(), e.getBoundingBox().getCenter(), e.position().add(0, 0.2, 0)}) {
            if (mc.level.clip(new ClipContext(eye, p, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        boolean cull = CullAbility.isActive(player);
        boolean weak = WeaknessInvestigationAbility.isActive(player);
        boolean war = RedPriestClient.warTarget >= 0;
        if (!cull && !weak && !war && RedPriestClient.WEAK_HITS.isEmpty()) return;

        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = mc.level.getGameTime() + partial;
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        Vector3f left = new Vector3f(camera.getLeftVector()), up = new Vector3f(camera.getUpVector());
        Vector3f camRel = new Vector3f();

        List<LivingEntity> marked = cull ? enemies(mc, player) : List.of();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (int pass = 0; pass < 4; pass++) {
            boolean xray = pass >= 2;
            boolean additive = pass % 2 == 1;
            RenderType type = xray ? (additive ? RedPriestRenderTypes.ADD_XRAY : RedPriestRenderTypes.BLEND_XRAY)
                    : (additive ? StormFx.ADD : StormFx.BLEND);
            VertexConsumer c = buffers.getBuffer(type);
            VertexConsumer blend = additive ? null : c, add = additive ? c : null;

            if (cull) {
                for (LivingEntity e : marked) {
                    boolean shown = xray ? RedPriestClient.rememberedBehindWall(e) : RedPriestClient.VISIBLE.getOrDefault(e.getId(), false);
                    if (!shown) continue;
                    drawCull(blend, add, m, e, cam, left, up, partial, time, xray);
                }
            }
            if (!xray) {
                if (weak || !RedPriestClient.WEAK_HITS.isEmpty()) drawWeakSpots(mc, blend, add, m, cam, left, up, partial, time);
                if (weak) drawBlockWeakPoint(mc, player, add, m, cam, time);
            } else if (war) {
                drawWarTarget(mc, add, m, cam, left, up, partial, time);
            }
            buffers.endBatch(type);
        }
        poseStack.popPose();
    }

    private static Vector3f rel(Vec3 p, Vec3 cam) {
        return new Vector3f((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z));
    }

    private static void drawCull(VertexConsumer blend, VertexConsumer add, Matrix4f m, LivingEntity e, Vec3 cam,
                                 Vector3f left, Vector3f up, float partial, float time, boolean xray) {
        Vector3f center = rel(e.getPosition(partial).add(0, e.getBbHeight() * 0.55, 0), cam);
        float size = Math.max(e.getBbWidth(), e.getBbHeight() * 0.5f);
        long start = RedPriestClient.cullStart(e.getId());
        float open = CullTiming.openness(time, start);
        float close = CullTiming.closeness(time, start);
        boolean perfect = CullTiming.perfect(close);
        float ghost = xray ? 0.55f : 1f;

        float small = CullTiming.SMALL_RING * size + 0.12f;
        float big = small + CullTiming.BIG_RING * size * open;
        int segs = 48;

        WarFx.disc(blend, m, center, left, up, small, WarFx.argb(WarFx.CRIMSON, 0.07f * ghost), WarFx.argb(WarFx.CRIMSON, 0.16f * ghost), segs);
        WarFx.softRing(blend, m, center, left, up, small, 0.05f, WarFx.BLOOD, 0.75f * ghost, segs);
        WarFx.softRing(add, m, center, left, up, small, 0.035f, WarFx.CRIMSON, (perfect ? 0.95f : 0.55f) * ghost, segs);

        float[] rgb = perfect ? WarFx.EMBER_PALE : WarFx.lerp(WarFx.STEEL, WarFx.EMBER, close);
        float alpha = (0.28f + 0.5f * close) * ghost;
        WarFx.softRing(blend, m, center, left, up, big, 0.045f + 0.03f * close, WarFx.BLOOD, alpha * 0.5f, segs);
        WarFx.softRing(add, m, center, left, up, big, 0.03f + 0.04f * close, rgb, alpha, segs);
        if (perfect) {
            float pulse = 0.5f + 0.5f * Mth.sin(time * 1.6f);
            WarFx.softRing(add, m, center, left, up, small * (1.18f + 0.06f * pulse), 0.09f, WarFx.EMBER_PALE, 0.55f * ghost, segs);
        }

        for (RedPriestClient.Flash flash : RedPriestClient.CULL_HITS) {
            if (flash.entityId() != e.getId()) continue;
            float k = Mth.clamp((time - flash.start()) / 10f, 0, 1);
            boolean wasPerfect = CullTiming.perfect(flash.a());
            float[] col = wasPerfect ? WarFx.EMBER_PALE : WarFx.lerp(WarFx.STEEL, WarFx.EMBER, flash.a());
            WarFx.softRing(add, m, center, left, up, small * (1 + 2.2f * k), 0.12f * (1 - k) + 0.02f, col, (1 - k) * (wasPerfect ? 1f : 0.5f), segs);
        }
    }

    private static void drawWeakSpots(Minecraft mc, VertexConsumer blend, VertexConsumer add, Matrix4f m, Vec3 cam,
                                      Vector3f left, Vector3f up, float partial, float time) {
        for (var entry : RedPriestClient.WEAK_SPOTS.entrySet()) {
            if (!(mc.level.getEntity(entry.getKey()) instanceof LivingEntity e) || !e.isAlive()) continue;
            RedPriestClient.Spot spot = entry.getValue();
            float yaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
            Vec3 normal = WeakSpots.outward(yaw, spot.angle());
            Vec3 world = WeakSpots.position(e, e.getPosition(partial), yaw, spot.height(), spot.angle());
            Vec3 toCam = cam.subtract(world).normalize();
            float facing = (float) normal.dot(toCam);
            float vis = WarFx.smooth(-0.35f, 0.15f, facing);
            if (vis <= 0.02f) continue;
            Vector3f c = rel(world.add(normal.scale(0.04)).add(toCam.scale(0.12)), cam);
            float scale = Mth.clamp(e.getBbHeight() / 1.8f, 0.7f, 2.2f);
            float pulse = 0.8f + 0.2f * Mth.sin(time * 0.35f + entry.getKey());

            WarFx.disc(blend, m, c, left, up, 0.16f * scale, WarFx.argb(WarFx.BLOOD, 0.35f * vis), WarFx.argb(WarFx.BLOOD, 0f), 16);
            WarFx.disc(add, m, c, left, up, 0.07f * scale * pulse, WarFx.argb(WarFx.GLASS_EDGE, 0.95f * vis), WarFx.argb(WarFx.CRIMSON, 0.4f * vis), 12);
            WarFx.softRing(add, m, c, left, up, 0.15f * scale, 0.03f * scale, WarFx.CRIMSON, 0.8f * vis, 24);
            float spin = time * 0.02f + entry.getKey();
            for (int k = 0; k < 4; k++) {
                float a = spin + k * Mth.HALF_PI + WarFx.hash(entry.getKey() * 3.1f + k) * 0.4f;
                float len = (0.2f + 0.08f * WarFx.hash(entry.getKey() + k * 7.3f)) * scale;
                Vector3f dir = new Vector3f(left).mul(Mth.cos(a)).add(new Vector3f(up).mul(Mth.sin(a)));
                Vector3f from = new Vector3f(c).add(new Vector3f(dir).mul(0.1f * scale));
                Vector3f to = new Vector3f(c).add(new Vector3f(dir).mul(len));
                Vector3f side = new Vector3f(left).mul(-Mth.sin(a)).add(new Vector3f(up).mul(Mth.cos(a))).mul(0.008f * scale);
                WarFx.line(add, m, from, to, side, WarFx.argb(WarFx.CRIMSON, 0.85f * vis), WarFx.argb(WarFx.CRIMSON, 0f));
            }
        }

        for (RedPriestClient.Flash flash : RedPriestClient.WEAK_HITS) {
            if (!(mc.level.getEntity(flash.entityId()) instanceof LivingEntity e)) continue;
            float yaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
            Vec3 world = WeakSpots.position(e, e.getPosition(partial), yaw, flash.a(), flash.b());
            Vector3f c = rel(world.add(cam.subtract(world).normalize().scale(0.15)), cam);
            float k = Mth.clamp((time - flash.start()) / 12f, 0, 1);
            WarFx.softRing(add, m, c, left, up, 0.15f + 0.7f * k, 0.1f * (1 - k) + 0.02f, WarFx.GLASS_EDGE, 1 - k, 24);
            for (int s = 0; s < 7; s++) {
                float a = s * Mth.TWO_PI / 7 + WarFx.hash(flash.start() + s) * 0.6f;
                Vector3f dir = new Vector3f(left).mul(Mth.cos(a)).add(new Vector3f(up).mul(Mth.sin(a)));
                Vector3f from = new Vector3f(c).add(new Vector3f(dir).mul(0.1f + 0.4f * k));
                Vector3f to = new Vector3f(c).add(new Vector3f(dir).mul(0.25f + 0.8f * k));
                Vector3f side = new Vector3f(left).mul(-Mth.sin(a)).add(new Vector3f(up).mul(Mth.cos(a))).mul(0.015f);
                WarFx.line(add, m, from, to, side, WarFx.argb(WarFx.GLASS_EDGE, (1 - k)), WarFx.argb(WarFx.CRIMSON, 0f));
            }
        }
    }

    private static void drawBlockWeakPoint(Minecraft mc, LocalPlayer player, VertexConsumer add, Matrix4f m, Vec3 cam, float time) {
        if (add == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        if (mc.level.getBlockState(pos).isAir()) return;
        Direction face = hit.getDirection();
        Vector3f n = new Vector3f(face.getStepX(), face.getStepY(), face.getStepZ());
        Vector3f u = face.getAxis() == Direction.Axis.Y ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f v = new Vector3f(n).cross(u);
        float seed = pos.getX() * 0.37f + pos.getY() * 1.13f + pos.getZ() * 0.71f + face.ordinal();
        float fu = (WarFx.hash(seed) - 0.5f) * 0.5f, fv = (WarFx.hash(seed + 3.7f) - 0.5f) * 0.5f;
        Vec3 faceCenter = Vec3.atCenterOf(pos).add(face.getStepX() * 0.503, face.getStepY() * 0.503, face.getStepZ() * 0.503);
        Vector3f c = WarFx.point(rel(faceCenter, cam), u, v, fu, fv);
        float pulse = 0.6f + 0.25f * Mth.sin(time * 0.3f);
        for (int k = 0; k < 5; k++) {
            float a = WarFx.hash(seed + k * 1.9f) * Mth.TWO_PI;
            float len = 0.08f + 0.14f * WarFx.hash(seed + k * 4.1f);
            Vector3f dir = WarFx.point(new Vector3f(), u, v, Mth.cos(a), Mth.sin(a));
            Vector3f mid = new Vector3f(c).add(new Vector3f(dir).mul(len * 0.55f))
                    .add(WarFx.point(new Vector3f(), u, v, -Mth.sin(a) * 0.02f, Mth.cos(a) * 0.02f));
            Vector3f end = new Vector3f(c).add(new Vector3f(dir).mul(len));
            Vector3f side = WarFx.point(new Vector3f(), u, v, -Mth.sin(a), Mth.cos(a)).mul(0.006f);
            WarFx.line(add, m, c, mid, side, WarFx.argb(WarFx.CRIMSON, 0.7f * pulse), WarFx.argb(WarFx.CRIMSON, 0.5f * pulse));
            WarFx.line(add, m, mid, end, side, WarFx.argb(WarFx.CRIMSON, 0.5f * pulse), WarFx.argb(WarFx.CRIMSON, 0f));
        }
        WarFx.disc(add, m, c, u, v, 0.035f, WarFx.argb(WarFx.EMBER_PALE, 0.8f * pulse), WarFx.argb(WarFx.CRIMSON, 0.1f), 10);
    }

    private static void drawWarTarget(Minecraft mc, VertexConsumer add, Matrix4f m, Vec3 cam, Vector3f left, Vector3f up,
                                      float partial, float time) {
        if (add == null) return;
        Entity e = mc.level.getEntity(RedPriestClient.warTarget);
        if (!(e instanceof LivingEntity living) || !RedPriestClient.isWarTarget(e)) return;
        Vector3f c = rel(living.getPosition(partial).add(0, living.getBbHeight() + 0.55, 0), cam);
        float r = 0.32f;
        float spin = time * 0.05f;
        for (int k = 0; k < 4; k++) {
            float a0 = spin + k * Mth.HALF_PI + 0.25f, a1 = a0 + Mth.HALF_PI - 0.5f;
            List<Vector3f> arc = new ArrayList<>();
            for (int i = 0; i <= 6; i++) {
                float a = Mth.lerp(i / 6f, a0, a1);
                arc.add(WarFx.point(c, left, up, Mth.cos(a) * r, Mth.sin(a) * r));
            }
            for (int i = 0; i < arc.size() - 1; i++) {
                Vector3f p0 = arc.get(i), p1 = arc.get(i + 1);
                Vector3f out = new Vector3f(p0).sub(c).normalize(0.025f);
                WarFx.line(add, m, p0, p1, out, WarFx.argb(WarFx.CRIMSON, 0.9f), WarFx.argb(WarFx.CRIMSON, 0.9f));
            }
            float a = a0 - 0.25f;
            Vector3f tickIn = WarFx.point(c, left, up, Mth.cos(a) * r * 0.55f, Mth.sin(a) * r * 0.55f);
            Vector3f tickOut = WarFx.point(c, left, up, Mth.cos(a) * r * 1.3f, Mth.sin(a) * r * 1.3f);
            Vector3f side = new Vector3f(left).mul(-Mth.sin(a)).add(new Vector3f(up).mul(Mth.cos(a))).mul(0.02f);
            WarFx.line(add, m, tickIn, tickOut, side, WarFx.argb(WarFx.EMBER_PALE, 0.95f), WarFx.argb(WarFx.CRIMSON, 0.6f));
        }
        WarFx.disc(add, m, c, left, up, 0.06f, WarFx.argb(WarFx.EMBER_PALE, 0.9f), WarFx.argb(WarFx.CRIMSON, 0.2f), 10);
    }
}
