package de.jakob.lotm.rendering.hanged_man;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.hanged_man.DevouringAbility;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class DevourRenderer {

    private static final ResourceLocation TENDRIL = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/flesh_tendril.png");
    private static final ResourceLocation TENDRIL_GLOW = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/flesh_tendril_glow.png");
    private static final int TENDRILS = 7;
    private static final int SEGMENTS = 18;

    private DevourRenderer() {
    }

    public static float progress(HangedManComponent data, long gameTime, float partial) {
        return Mth.clamp((gameTime - data.getDevourStart() + partial) / DevouringAbility.DURATION, 0f, 1f);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long gameTime = mc.level.getGameTime();
        Camera camera = event.getCamera();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean drew = false;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity devourer) || !devourer.hasData(ModAttachments.HANGED_MAN_COMPONENT)) continue;
            HangedManComponent data = devourer.getData(ModAttachments.HANGED_MAN_COMPONENT);
            if (data.getDevouring() < 0) continue;
            Entity prey = mc.level.getEntity(data.getDevouring());
            if (!(prey instanceof LivingEntity target)) continue;
            float time = gameTime + partial;
            float progress = progress(data, gameTime, partial);
            float age = (gameTime - data.getDevourStart()) + partial;
            draw(event.getPoseStack(), buffers.getBuffer(RenderType.entityTranslucent(TENDRIL)), false, camera, devourer, target, time, progress, age, partial);
            draw(event.getPoseStack(), buffers.getBuffer(RenderType.eyes(TENDRIL_GLOW)), true, camera, devourer, target, time, progress, age, partial);
            drew = true;
        }
        if (drew) {
            buffers.endBatch(RenderType.entityTranslucent(TENDRIL));
            buffers.endBatch(RenderType.eyes(TENDRIL_GLOW));
        }
    }

    private static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, float t) {
        float u = 1 - t;
        return a.scale(u * u).add(b.scale(2 * u * t)).add(c.scale(t * t));
    }

    private static void draw(PoseStack poseStack, VertexConsumer consumer, boolean glowPass, Camera camera, LivingEntity devourer, LivingEntity target,
                             float time, float progress, float age, float partial) {
        Vec3 cam = camera.getPosition();
        Vec3 dPos = devourer.getPosition(partial);
        Vec3 tPos = target.getPosition(partial);
        float yaw = Mth.rotLerp(partial, devourer.yBodyRotO, devourer.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 right = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
        Vec3 chest = dPos.add(0, devourer.getBbHeight() * 0.62, 0).add(forward.scale(devourer.getBbWidth() * 0.35));
        float reach = Mth.clamp(age / 8f, 0f, 1f);
        int light = LevelRenderer.getLightColor(devourer.level(), BlockPos.containing(chest.lerp(tPos, 0.5)));

        poseStack.pushPose();
        Matrix4f m = poseStack.last().pose();
        PoseStack.Pose pose = poseStack.last();
        float targetH = target.getBbHeight();
        float targetW = target.getBbWidth();
        for (int k = 0; k < TENDRILS; k++) {
            float seed = k * 1.618f;
            double ang = k / (double) TENDRILS * Math.PI * 2;
            Vec3 start = chest.add(right.scale(Math.cos(ang) * 0.22)).add(0, Math.sin(ang) * 0.24, 0);
            double ta = seed * 2.4 + time * 0.03;
            Vec3 end = tPos.add(Math.cos(ta) * targetW * 0.45, targetH * (0.15 + 0.7 * ((seed * 0.37f) % 1f)), Math.sin(ta) * targetW * 0.45);
            end = start.lerp(end, reach);
            Vec3 mid = start.lerp(end, 0.5).add(0, 0.35 * (1 - progress) + 0.15 * Mth.sin(time * 0.2f + seed), 0)
                    .add(right.scale(Mth.sin(time * 0.15f + seed * 3) * 0.35 * (1 - progress * 0.6f)));
            Vec3 prev = null;
            Vec3 prevSide = null;
            float prevWidth = 0;
            float prevV = 0;
            for (int i = 0; i <= SEGMENTS; i++) {
                float s = i / (float) SEGMENTS;
                Vec3 p = bezier(start, mid, end, s);
                Vec3 wriggle = right.scale(Mth.sin(s * 9f - time * 0.35f + seed) * 0.05f * (1 - s * 0.5f));
                p = p.add(wriggle).add(0, Mth.cos(s * 7f + time * 0.3f + seed) * 0.04f, 0);
                Vec3 tangent = bezier(start, mid, end, Math.min(1f, s + 0.02f)).subtract(bezier(start, mid, end, Math.max(0f, s - 0.02f)));
                Vec3 toCam = cam.subtract(p);
                Vec3 side = tangent.cross(toCam);
                if (side.lengthSqr() < 1.0E-6) side = right;
                side = side.normalize();
                float bulge = (float) Math.pow(Math.max(0, Mth.sin(s * 12f + time * 0.45f + seed)), 3);
                float width = (0.12f - 0.06f * s) * (1f + 0.55f * bulge * progress) * (0.85f + 0.15f * reach);
                float v = s * 3f - time * 0.04f;
                if (prev != null) {
                    if (glowPass) {
                        quad(consumer, m, pose, prev.subtract(cam), p.subtract(cam), prevSide, side, prevWidth, width, prevV, v, LightTexture.FULL_BRIGHT,
                                (int) (120 + 135 * bulge));
                    } else {
                        quad(consumer, m, pose, prev.subtract(cam), p.subtract(cam), prevSide, side, prevWidth, width, prevV, v, light, 255);
                    }
                }
                prev = p;
                prevSide = side;
                prevWidth = width;
                prevV = v;
            }
        }
        poseStack.popPose();
    }

    private static void quad(VertexConsumer consumer, Matrix4f m, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 sideA, Vec3 sideB,
                             float wa, float wb, float va, float vb, int light, int brightness) {
        Vec3 a0 = a.add(sideA.scale(wa)), a1 = a.subtract(sideA.scale(wa));
        Vec3 b0 = b.add(sideB.scale(wb)), b1 = b.subtract(sideB.scale(wb));
        vertex(consumer, m, pose, a0, 0, va, light, brightness);
        vertex(consumer, m, pose, a1, 1, va, light, brightness);
        vertex(consumer, m, pose, b1, 1, vb, light, brightness);
        vertex(consumer, m, pose, b0, 0, vb, light, brightness);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f m, PoseStack.Pose pose, Vec3 p, float u, float v, int light, int brightness) {
        consumer.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(brightness, brightness, brightness, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
