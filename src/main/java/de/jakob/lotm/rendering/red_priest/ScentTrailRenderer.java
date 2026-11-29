package de.jakob.lotm.rendering.red_priest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.red_priest.HeightenedSensesAbility;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class ScentTrailRenderer {

    private record Sample(double x, double y, double z, long time) {
    }

    private static final double MIN_STEP = 0.35;
    private static final int MAX_SAMPLES = 160;
    private static final int MAX_TRAILS = 96;
    private static final Map<Integer, Deque<Sample>> TRAILS = new HashMap<>();

    private ScentTrailRenderer() {
    }

    private static int sequence(LocalPlayer player) {
        return ClientBeyonderCache.getSequence(player.getUUID());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !HeightenedSensesAbility.isActive(player)) {
            TRAILS.clear();
            return;
        }
        long now = mc.level.getGameTime();
        int seq = sequence(player);
        int life = HeightenedSensesAbility.trailTicks(seq);
        double range = HeightenedSensesAbility.trailRange(seq);

        AABB box = player.getBoundingBox().inflate(range);
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isSpectator())) {
            if (TRAILS.size() >= MAX_TRAILS && !TRAILS.containsKey(e.getId())) continue;
            Deque<Sample> trail = TRAILS.computeIfAbsent(e.getId(), k -> new ArrayDeque<>());
            Sample last = trail.peekLast();
            double y = e.onGround() ? e.getY() : e.getY() + 0.1;
            if (last == null || Math.abs(last.x - e.getX()) + Math.abs(last.z - e.getZ()) + Math.abs(last.y - y) > MIN_STEP) {
                trail.addLast(new Sample(e.getX(), y, e.getZ(), now));
                if (trail.size() > MAX_SAMPLES) trail.removeFirst();
            }
        }
        Iterator<Deque<Sample>> it = TRAILS.values().iterator();
        while (it.hasNext()) {
            Deque<Sample> trail = it.next();
            while (!trail.isEmpty() && now - trail.peekFirst().time > life) trail.removeFirst();
            if (trail.isEmpty()) it.remove();
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || TRAILS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        float now = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float life = HeightenedSensesAbility.trailTicks(sequence(player));
        Vec3 cam = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (int pass = 0; pass < 2; pass++) {
            RenderType type = pass == 0 ? StormFx.BLEND : StormFx.ADD;
            VertexConsumer c = buffers.getBuffer(type);
            for (Map.Entry<Integer, Deque<Sample>> entry : TRAILS.entrySet()) {
                Deque<Sample> trail = entry.getValue();
                if (trail.size() < 2) continue;
                float wobble = entry.getKey() * 1.7f;
                Sample prev = null;
                int index = 0;
                for (Sample s : trail) {
                    if (prev != null) {
                        float age0 = Mth.clamp((now - prev.time) / life, 0, 1), age1 = Mth.clamp((now - s.time) / life, 0, 1);
                        float a0 = (float) Math.pow(1 - age0, 1.6), a1 = (float) Math.pow(1 - age1, 1.6);
                        segment(c, m, cam, prev, s, pass == 0, a0, a1, wobble + index * 0.4f, now);
                    }
                    prev = s;
                    index++;
                }
            }
            buffers.endBatch(type);
        }
    }

    private static void segment(VertexConsumer c, Matrix4f m, Vec3 cam, Sample a, Sample b, boolean blend,
                                float alphaA, float alphaB, float seed, float now) {
        Vector3f pa = new Vector3f((float) (a.x - cam.x), (float) (a.y - cam.y + 0.04), (float) (a.z - cam.z));
        Vector3f pb = new Vector3f((float) (b.x - cam.x), (float) (b.y - cam.y + 0.04), (float) (b.z - cam.z));
        Vector3f dir = new Vector3f(pb).sub(pa);
        if (dir.lengthSquared() < 1.0e-6f || dir.lengthSquared() > 36) return;
        Vector3f side = new Vector3f(dir).cross(0, 1, 0);
        if (side.lengthSquared() < 1.0e-6f) side.set(1, 0, 0);
        float breathe = 0.85f + 0.15f * Mth.sin(now * 0.12f + seed);
        if (blend) {
            side.normalize(0.17f * breathe);
            WarFx.line(c, m, pa, pb, side, WarFx.argb(WarFx.BLOOD, 0.42f * alphaA), WarFx.argb(WarFx.BLOOD, 0.42f * alphaB));
        } else {
            side.normalize(0.06f);
            WarFx.line(c, m, pa, pb, side, WarFx.argb(WarFx.CRIMSON, 0.7f * alphaA * breathe), WarFx.argb(WarFx.CRIMSON, 0.7f * alphaB * breathe));
        }
    }
}
