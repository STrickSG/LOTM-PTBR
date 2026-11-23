package de.jakob.lotm.rendering.hanged_man;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.network.packets.toClient.HangedManSensePayload;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class HangedManSenseOverlay {

    private static final ResourceLocation RING = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/misc/hm_sense_ring.png");
    private static final ResourceLocation HALO = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/misc/hm_sense_halo.png");

    private record Mark(int kind, int sequence, long expires) {
    }

    private static final Map<Integer, Mark> MARKS = new HashMap<>();
    private static final Map<Integer, Float> NOISE = new HashMap<>();

    private HangedManSenseOverlay() {
    }

    public static void receive(List<HangedManSensePayload.Mark> marks, int duration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long expires = mc.level.getGameTime() + duration;
        for (HangedManSensePayload.Mark mark : marks) {
            MARKS.put(mark.entityId(), new Mark(mark.kind(), mark.sequence(), expires));
        }
    }

    private static int hearingRange(LocalPlayer player) {
        if (!"hanged_man".equals(ClientBeyonderCache.getPathway(player.getUUID()))) return 0;
        int seq = ClientBeyonderCache.getSequence(player.getUUID());
        if (seq > 8) return 0;
        boolean active = LOTMCraft.abilityHandler.getById("listening_ability") instanceof ToggleAbility toggle && toggle.isActiveForEntity(player);
        if (active) return 40;
        return seq == 8 ? 16 : 0;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        long now = mc.level.getGameTime();
        MARKS.values().removeIf(mark -> mark.expires() < now);
        int range = hearingRange(player);
        if (MARKS.isEmpty() && range == 0) {
            NOISE.clear();
            return;
        }

        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = now + partial;
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer rings = buffers.getBuffer(HangedManRenderTypes.sense(RING));

        if (range > 0) {
            AABB area = player.getBoundingBox().inflate(range);
            for (LivingEntity entity : mc.level.getEntitiesOfClass(LivingEntity.class, area, e -> e != player && e.isAlive())) {
                float noise = noiseLevel(entity);
                float smooth = Mth.lerp(0.15f, NOISE.getOrDefault(entity.getId(), 0f), noise);
                NOISE.put(entity.getId(), smooth);
                if (smooth < 0.05f) continue;
                double dist = entity.distanceTo(player);
                float fade = (float) Mth.clamp(1 - dist / range, 0.15, 1) * smooth;
                if (player.hasLineOfSight(entity)) fade *= 0.35f;
                int rgb = entity instanceof Player ? 0xC9B4FF : entity instanceof Enemy ? 0xFF5A5A : 0x9AA6B8;
                Vec3 pos = entity.getPosition(partial).add(0, entity.getBbHeight() * 0.5, 0);
                for (int k = 0; k < 3; k++) {
                    float phase = ((time * 0.045f + k / 3f + entity.getId() * 0.13f) % 1f);
                    float size = (0.4f + phase * 1.6f) * Math.max(0.8f, entity.getBbHeight() * 0.6f);
                    float alpha = fade * (1 - phase) * 0.9f;
                    billboard(poseStack, rings, camera, pos.subtract(cam), size, rgb, alpha, 0);
                }
            }
            NOISE.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        }

        if (!MARKS.isEmpty()) {
            int ownSeq = ClientBeyonderCache.getSequence(player.getUUID());
            for (Map.Entry<Integer, Mark> entry : MARKS.entrySet()) {
                Entity entity = mc.level.getEntity(entry.getKey());
                if (entity == null || entry.getValue().kind() == HangedManSensePayload.KIND_PRESENCE) continue;
                Mark mark = entry.getValue();
                float remaining = Mth.clamp((mark.expires() - time) / 20f, 0f, 1f);
                Vec3 pos = entity.getPosition(partial).add(0, entity.getBbHeight() * 0.55, 0).subtract(cam);
                int diff = ownSeq - mark.sequence();
                float strength = Mth.clamp(1.2f + diff * 0.35f, 0.6f, 3.2f);
                billboard(poseStack, rings, camera, pos, entity.getBbHeight() * 0.9f * strength, auraColor(diff), 0.8f * remaining, time * 2f);
            }
            buffers.endBatch(HangedManRenderTypes.sense(RING));
            VertexConsumer halos = buffers.getBuffer(HangedManRenderTypes.sense(HALO));
            for (Map.Entry<Integer, Mark> entry : MARKS.entrySet()) {
                Entity entity = mc.level.getEntity(entry.getKey());
                if (entity == null) continue;
                Mark mark = entry.getValue();
                float remaining = Mth.clamp((mark.expires() - time) / 20f, 0f, 1f);
                Vec3 pos = entity.getPosition(partial).add(0, entity.getBbHeight() * 0.55, 0).subtract(cam);
                if (mark.kind() == HangedManSensePayload.KIND_PRESENCE) {
                    float pulse = 0.5f + 0.5f * Mth.sin(time * 0.25f + entry.getKey());
                    billboard(poseStack, halos, camera, pos, 0.9f + pulse * 0.3f, 0x8A1020, 0.55f * remaining, 0);
                    continue;
                }
                int diff = ownSeq - mark.sequence();
                float strength = Mth.clamp(1.2f + diff * 0.35f, 0.6f, 3.2f);
                float pulse = 0.85f + 0.15f * Mth.sin(time * 0.18f + entry.getKey());
                billboard(poseStack, halos, camera, pos, entity.getBbHeight() * 1.3f * strength * pulse, auraColor(diff), 0.75f * remaining, 0);
            }
        }
        buffers.endBatch(HangedManRenderTypes.sense(RING));
        buffers.endBatch(HangedManRenderTypes.sense(HALO));
    }

    private static int auraColor(int diff) {
        return diff >= 2 ? 0xFF3A2A : diff == 1 ? 0xFF9A3A : diff == 0 ? 0xB98CFF : 0x7FB8FF;
    }

    private static float noiseLevel(LivingEntity entity) {
        Vec3 motion = entity.getDeltaMovement();
        float moving = (float) Mth.clamp(Math.sqrt(motion.x * motion.x + motion.z * motion.z) * 8, 0, 1);
        float hurt = entity.hurtTime > 0 ? 1f : 0f;
        float swinging = entity.swinging ? 0.8f : 0f;
        float voice = entity.tickCount % 80 < 6 && !(entity instanceof Player) ? 0.35f : 0f;
        return Math.max(Math.max(moving, hurt), Math.max(swinging, voice));
    }

    private static void billboard(PoseStack poseStack, VertexConsumer consumer, Camera camera, Vec3 rel, float size, int rgb, float alpha, float roll) {
        if (alpha <= 0.01f) return;
        poseStack.pushPose();
        poseStack.translate(rel.x, rel.y, rel.z);
        poseStack.mulPose(camera.rotation());
        if (roll != 0) poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        Matrix4f m = poseStack.last().pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = (int) (Mth.clamp(alpha, 0, 1) * 255);
        float h = size / 2;
        consumer.addVertex(m, -h, -h, 0).setUv(0, 1).setColor(r, g, b, a);
        consumer.addVertex(m, h, -h, 0).setUv(1, 1).setColor(r, g, b, a);
        consumer.addVertex(m, h, h, 0).setUv(1, 0).setColor(r, g, b, a);
        consumer.addVertex(m, -h, h, 0).setUv(0, 0).setColor(r, g, b, a);
        poseStack.popPose();
    }
}
