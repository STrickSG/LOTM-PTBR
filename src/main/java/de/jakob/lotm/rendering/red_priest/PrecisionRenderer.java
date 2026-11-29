package de.jakob.lotm.rendering.red_priest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.PrecisionAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.WeaponizingAbility;
import de.jakob.lotm.beyonders.abilities.red_priest.weaponize.Payload;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.AbilityWheelClientData;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.WindChargeItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class PrecisionRenderer {

    private record Shot(double speed, double gravity, double drag, float pitchOffset, float readiness) {
    }

    private record Path(List<Vec3> points, @Nullable HitResult hit) {
    }

    private static final int MAX_STEPS = 160;

    private PrecisionRenderer() {
    }

    @Nullable
    private static Shot itemShot(LocalPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.isEmpty()) continue;
            boolean using = player.isUsingItem() && player.getUsedItemHand() == hand;
            if (stack.getItem() instanceof BowItem) {
                float power = using ? BowItem.getPowerForTime(player.getTicksUsingItem()) : 1f;
                return new Shot(3.0 * Math.max(0.1f, power), 0.05, 0.99, 0, using ? 0.4f + 0.6f * power : 0.35f);
            }
            if (stack.getItem() instanceof CrossbowItem) {
                boolean charged = CrossbowItem.isCharged(stack);
                var projectiles = stack.get(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES);
                if (charged && projectiles != null && projectiles.contains(Items.FIREWORK_ROCKET)) return new Shot(1.6, 0, 1.0, 0, 1f);
                return new Shot(3.15, 0.05, 0.99, 0, charged ? 1f : 0.35f);
            }
            if (stack.getItem() instanceof TridentItem) return new Shot(2.5, 0.05, 0.99, 0, using ? 1f : 0.35f);
            if (stack.getItem() instanceof SnowballItem || stack.getItem() instanceof EggItem || stack.getItem() instanceof EnderpearlItem) {
                return new Shot(1.5, 0.03, 0.99, 0, 0.7f);
            }
            if (stack.getItem() instanceof WindChargeItem) return new Shot(1.5, 0, 1.0, 0, 0.7f);
            if (stack.getItem() instanceof ThrowablePotionItem) return new Shot(0.5, 0.05, 0.99, -20f, 0.7f);
            if (stack.getItem() instanceof ExperienceBottleItem) return new Shot(0.7, 0.07, 0.99, -20f, 0.7f);
        }
        return null;
    }

    @Nullable
    private static Shot abilityShot(LocalPlayer player) {
        List<String> wheel = AbilityWheelClientData.getAbilityWheelAbilities();
        int selected = AbilityWheelClientData.getSelectedAbility();
        if (selected < 0 || selected >= wheel.size()) return null;
        String[] parts = wheel.get(selected).split(":");
        Ability ability = LOTMCraft.abilityHandler.getById(parts[0]);
        if (ability == null) return null;
        int sub = parts.length > 1 ? parse(parts[1]) : ability instanceof SelectableAbility s ? s.getSelectedAbilityIndex(player.getUUID()) : 0;

        if (ability instanceof WeaponizingAbility && (sub == WeaponizingAbility.CANNONBALL || sub == WeaponizingAbility.AUGMENTED)) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.isEmpty()) return null;
            float charge = ClientHandler.remoteHold() ? Mth.clamp(ClientHandler.holdCharge() / WeaponizingAbility.FULL_CHARGE, 0.12f, 1f) : 0.5f;
            double gravity = sub == WeaponizingAbility.AUGMENTED ? 0.02 : Payload.of(offhand).gravity();
            return new Shot(WeaponizingAbility.launchSpeed(sub, charge), gravity, 0.99, 0, ClientHandler.remoteHold() ? 1f : 0.35f);
        }
        boolean straight = switch (parts[0]) {
            case "compression_ability" -> true;
            case "pyrokinesis_ability" -> sub == 3;
            case "flame_mastery_ability", "flame_authority_ability" -> sub == 0;
            default -> false;
        };
        return straight ? new Shot(3, 0, 1.0, 0, 0.6f) : null;
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Path simulate(LocalPlayer player, Shot shot, float partial) {
        float pitch = player.getViewXRot(partial) + shot.pitchOffset();
        float yaw = player.getViewYRot(partial);
        Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
        Vec3 look = player.getViewVector(partial);
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 pos = player.getEyePosition(partial).add(look.scale(0.4)).add(right.scale(0.22)).add(0, -0.18, 0);
        Vec3 velocity = dir.scale(shot.speed());

        List<Vec3> points = new ArrayList<>();
        points.add(pos);
        for (int step = 0; step < MAX_STEPS; step++) {
            Vec3 next = pos.add(velocity);
            BlockHitResult block = player.level().clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 end = block.getType() == HitResult.Type.MISS ? next : block.getLocation();
            EntityHitResult entity = ProjectileUtil.getEntityHitResult(player.level(), player, pos, end,
                    new net.minecraft.world.phys.AABB(pos, end).inflate(0.3), e -> e instanceof LivingEntity && e != player && !e.isSpectator() && e.isPickable());
            if (entity != null) {
                points.add(entity.getLocation());
                return new Path(points, entity);
            }
            points.add(end);
            if (block.getType() != HitResult.Type.MISS) return new Path(points, block);
            pos = next;
            velocity = velocity.scale(shot.drag()).subtract(0, shot.gravity(), 0);
            if (pos.y < player.level().getMinBuildHeight() - 8) break;
        }
        return new Path(points, null);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (!PrecisionAbility.isActive(player)) return;

        Shot shot = itemShot(player);
        if (shot == null) shot = abilityShot(player);
        if (shot == null) return;

        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Path path = simulate(player, shot, partial);
        if (path.points().size() < 2) return;

        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        Vector3f camRel = new Vector3f();
        float time = mc.level.getGameTime() + partial;
        PoseStack poseStack = event.getPoseStack();
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (int pass = 0; pass < 2; pass++) {
            RenderType type = pass == 0 ? StormFx.BLEND : StormFx.ADD;
            VertexConsumer c = buffers.getBuffer(type);
            drawPath(c, m, cam, camRel, path, shot.readiness(), time, pass == 0);
            drawImpact(c, m, cam, path, shot.readiness(), time, pass == 0);
            buffers.endBatch(type);
        }
    }

    private static void drawPath(VertexConsumer c, Matrix4f m, Vec3 cam, Vector3f camRel, Path path, float readiness,
                                 float time, boolean blend) {
        List<Vec3> pts = path.points();
        double travelled = 0;
        for (int i = 0; i < pts.size() - 1; i++) {
            Vec3 a = pts.get(i), b = pts.get(i + 1);
            double len = a.distanceTo(b);
            if (len < 1.0e-4) continue;
            float fadeIn0 = (float) Mth.clamp(travelled / 1.5, 0, 1), fadeIn1 = (float) Mth.clamp((travelled + len) / 1.5, 0, 1);
            Vector3f pa = new Vector3f((float) (a.x - cam.x), (float) (a.y - cam.y), (float) (a.z - cam.z));
            Vector3f pb = new Vector3f((float) (b.x - cam.x), (float) (b.y - cam.y), (float) (b.z - cam.z));
            if (blend) {
                WarFx.facingLine(c, m, pa, pb, camRel, 0.07f, WarFx.argb(WarFx.BLOOD, 0.35f * readiness * fadeIn0),
                        WarFx.argb(WarFx.BLOOD, 0.35f * readiness * fadeIn1));
            } else {
                float d0 = (float) (travelled - time * 0.35), d1 = (float) (travelled + len - time * 0.35);
                float bead0 = 0.55f + 0.45f * Mth.sin(d0 * 2.4f), bead1 = 0.55f + 0.45f * Mth.sin(d1 * 2.4f);
                WarFx.facingLine(c, m, pa, pb, camRel, 0.028f, WarFx.argb(WarFx.CRIMSON, 0.85f * readiness * fadeIn0 * bead0),
                        WarFx.argb(WarFx.CRIMSON, 0.85f * readiness * fadeIn1 * bead1));
            }
            travelled += len;
        }
    }

    private static void drawImpact(VertexConsumer c, Matrix4f m, Vec3 cam, Path path, float readiness, float time, boolean blend) {
        HitResult hit = path.hit();
        if (hit == null) return;
        Vec3 at = hit.getLocation();
        Vector3f u, v;
        if (hit instanceof BlockHitResult block) {
            Direction face = block.getDirection();
            Vector3f n = new Vector3f(face.getStepX(), face.getStepY(), face.getStepZ());
            u = face.getAxis() == Direction.Axis.Y ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            v = new Vector3f(n).cross(u);
            at = at.add(face.getStepX() * 0.02, face.getStepY() * 0.02, face.getStepZ() * 0.02);
        } else {
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            u = new Vector3f(camera.getLeftVector());
            v = new Vector3f(camera.getUpVector());
        }
        Vector3f center = new Vector3f((float) (at.x - cam.x), (float) (at.y - cam.y), (float) (at.z - cam.z));
        boolean onEntity = hit instanceof EntityHitResult;
        float pulse = 0.75f + 0.25f * Mth.sin(time * 0.4f);
        float[] rgb = onEntity ? WarFx.EMBER_PALE : WarFx.CRIMSON;
        if (blend) {
            WarFx.disc(c, m, center, u, v, 0.35f, WarFx.argb(WarFx.BLOOD, 0.3f * readiness), WarFx.argb(WarFx.BLOOD, 0f), 20);
        } else {
            WarFx.softRing(c, m, center, u, v, 0.28f * pulse + 0.05f, 0.06f, rgb, 0.9f * readiness, 28);
            WarFx.disc(c, m, center, u, v, 0.05f, WarFx.argb(rgb, 0.95f * readiness), WarFx.argb(rgb, 0.2f * readiness), 10);
        }
    }
}
