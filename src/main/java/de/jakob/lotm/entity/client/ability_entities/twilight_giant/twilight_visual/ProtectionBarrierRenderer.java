package de.jakob.lotm.entity.client.ability_entities.twilight_giant.twilight_visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.ProtectionBarrierEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import de.jakob.lotm.rendering.twilight.DawnFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class ProtectionBarrierRenderer extends EntityRenderer<ProtectionBarrierEntity> {
    private static final ResourceLocation SHELL = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/protection_barrier_shell.png");
    private static final ResourceLocation RUNES = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/protection_barrier_runes.png");
    private static final ResourceLocation OUTLINE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/protection_barrier_runes_outline.png");
    private static final int LAT = 20;
    private static final int LON = 64;
    private static final float[][] X = new float[LAT + 1][LON + 1];
    private static final float[][] Y = new float[LAT + 1][LON + 1];
    private static final float[][] Z = new float[LAT + 1][LON + 1];

    static {
        for (int i = 0; i <= LAT; i++) {
            double th = i / (double) LAT * Math.PI / 2;
            for (int j = 0; j <= LON; j++) {
                double ph = -j / (double) LON * Math.PI * 2;
                X[i][j] = (float) (Math.sin(th) * Math.cos(ph));
                Y[i][j] = (float) Math.cos(th);
                Z[i][j] = (float) (Math.sin(th) * Math.sin(ph));
            }
        }
    }

    public ProtectionBarrierRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(ProtectionBarrierEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(ProtectionBarrierEntity entity) {
        return SHELL;
    }

    @Override
    public void render(ProtectionBarrierEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (entity.isRemoved() || entity.closeAt() >= 0) return;
        if (entity.walls()) {
            renderWalls(entity, partialTick, poseStack, buffers);
            return;
        }
        float age = entity.tickCount + partialTick;
        float grow = Mth.clamp(age / ProtectionBarrierEntity.GROW_TICKS, 0f, 1f);
        float ease = 1f - (1f - grow) * (1f - grow) * (1f - grow);
        int closeAt = entity.closeAt();
        float out = 1f;
        if (closeAt >= 0) {
            float since = age - closeAt;
            out = Mth.clamp(1f - since / ProtectionBarrierEntity.FADE_TICKS, 0f, 1f);
        }
        float radius = entity.radius();
        float scale = Math.max(ease * out, 0.0001f) * radius;
        float runeFade = Mth.clamp((grow - 0.5f) / 0.5f, 0f, 1f) * out;

        float lift = radius * (1f - ease);
        float groundY = (float) ProtectionBarrierEntity.DOME_SINK;
        float rel = groundY - lift;
        float seam = scale * scale - rel * rel;
        if (seam > 1f) {
            float seamR = Mth.sqrt(seam);
            float a = ease * out;
            float breathe = 0.85f + 0.15f * Mth.sin(age * 0.08f);
            poseStack.pushPose();
            Matrix4f m = poseStack.last().pose();
            StormFx.twoPass(buffers, (blend, add) -> {
                DawnFx.groundRing(blend, m, groundY + 0.06f, seamR, 1.1f, DawnFx.DAWN, 0.24f * a * breathe, 128);
                DawnFx.groundRing(add, m, groundY + 0.08f, seamR, 0.22f, DawnFx.DAWN_PALE, 0.35f * a, 128);
                DawnFx.curtain(blend, m, seamR - 0.05f, groundY, 1.6f, DawnFx.DAWN_PALE, 0.12f * a * breathe, 128);
            });
            poseStack.popPose();
        }

        poseStack.pushPose();
        poseStack.translate(0f, lift, 0f);
        poseStack.scale(scale, scale, scale);
        PoseStack.Pose pose = poseStack.last();

        dome(buffers.getBuffer(RenderType.entityTranslucentEmissive(SHELL)), pose, 0, age, ease, runeFade);
        glowDome(buffers.getBuffer(RenderType.eyes(SHELL)), pose, age, ease, out);
        if (runeFade > 0.01f) {
            dome(buffers.getBuffer(RenderType.entityTranslucentEmissive(OUTLINE)), pose, 2, age, ease, runeFade);
            dome(buffers.getBuffer(RenderType.eyes(RUNES)), pose, 1, age, ease, runeFade);
        }
        poseStack.popPose();
    }

    private static void dome(VertexConsumer consumer, PoseStack.Pose pose, int mode, float age, float ease, float fade) {
        for (int i = 0; i < LAT; i++) {
            for (int j = 0; j < LON; j++) {
                vert(consumer, pose, i, j, 1, mode, age, ease, fade);
                vert(consumer, pose, i + 1, j, 1, mode, age, ease, fade);
                vert(consumer, pose, i + 1, j + 1, 1, mode, age, ease, fade);
                vert(consumer, pose, i, j + 1, 1, mode, age, ease, fade);
                vert(consumer, pose, i, j + 1, -1, mode, age, ease, fade);
                vert(consumer, pose, i + 1, j + 1, -1, mode, age, ease, fade);
                vert(consumer, pose, i + 1, j, -1, mode, age, ease, fade);
                vert(consumer, pose, i, j, -1, mode, age, ease, fade);
            }
        }
    }

    private void renderWalls(ProtectionBarrierEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        float age = entity.tickCount + partialTick;
        float rise = StormFx.smooth(0f, 10f, age);
        float strength = Mth.clamp(entity.strength(), 0f, 1f);
        float flicker = strength < 0.5f ? 0.8f + 0.2f * Mth.sin(age * 1.7f) * Mth.sin(age * 0.43f) : 1f;
        float alpha = rise * (0.35f + 0.65f * strength) * flicker;
        if (alpha <= 0.01f) return;
        poseStack.pushPose();
        Entity owner = entity.owner();
        if (owner != null) {   // stick to the caster's interpolated position (the visual itself trails a tick behind)
            poseStack.translate(Mth.lerp(partialTick, owner.xOld, owner.getX()) - Mth.lerp(partialTick, entity.xOld, entity.getX()),
                    Mth.lerp(partialTick, owner.yOld, owner.getY()) - Mth.lerp(partialTick, entity.yOld, entity.getY()),
                    Mth.lerp(partialTick, owner.zOld, owner.getZ()) - Mth.lerp(partialTick, entity.zOld, entity.getZ()));
        }
        float yaw = entity.facing() * Mth.DEG_TO_RAD;
        float fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        float rx = -fz, rz = fx;
        float hw = (float) ProtectionBarrierEntity.WALL_HALF_WIDTH;
        float back = (float) ProtectionBarrierEntity.WALL_BACK, front = (float) ProtectionBarrierEntity.WALL_FRONT;
        float height = (float) ProtectionBarrierEntity.WALL_HEIGHT * rise;
        Matrix4f m = poseStack.last().pose();
        Vector3f cam = StormFx.camera(Mth.lerp(partialTick, entity.xOld, entity.getX()), Mth.lerp(partialTick, entity.yOld, entity.getY()),
                Mth.lerp(partialTick, entity.zOld, entity.getZ()));
        StormFx.twoPass(buffers, (blend, add) -> {
            for (int side = -1; side <= 1; side += 2) {
                float sx = rx * hw * side, sz = rz * hw * side;
                float x0 = sx - fx * back, z0 = sz - fz * back, x1 = sx + fx * front, z1 = sz + fz * front;
                DawnFx.wall(blend, add, m, x0, z0, x1, z1, 0.02f, height, age, alpha, DawnFx.DAWN, side * 3.1f);
                DawnFx.streak(add, m, x1, 0f, z1, cam, height + 0.6f, 0.18f, DawnFx.DAWN_PALE, 0.55f * alpha);
                StormFx.glowSprite(blend, m, x1, height, z1, cam, 0.55f, DawnFx.DAWN, 0.35f * alpha);
            }
        });
        poseStack.popPose();
    }

    private static void glowDome(VertexConsumer consumer, PoseStack.Pose pose, float age, float ease, float out) {
        for (int i = 0; i < LAT; i++) {
            for (int j = 0; j < LON; j++) {
                glowVert(consumer, pose, i, j, 1, age, ease, out);
                glowVert(consumer, pose, i + 1, j, 1, age, ease, out);
                glowVert(consumer, pose, i + 1, j + 1, 1, age, ease, out);
                glowVert(consumer, pose, i, j + 1, 1, age, ease, out);
                glowVert(consumer, pose, i, j + 1, -1, age, ease, out);
                glowVert(consumer, pose, i + 1, j + 1, -1, age, ease, out);
                glowVert(consumer, pose, i + 1, j, -1, age, ease, out);
                glowVert(consumer, pose, i, j, -1, age, ease, out);
            }
        }
    }

    private static void glowVert(VertexConsumer consumer, PoseStack.Pose pose, int i, int j, int side, float age, float ease, float out) {
        float bandY = (age * 0.0045f) % 1.3f - 0.15f;
        float band = (float) Math.exp(-(Y[i][j] - bandY) * (Y[i][j] - bandY) / 0.006f);
        float pulse = 0.5f + 0.1f * Mth.sin(age * 0.15f + j * 0.45f + i * 0.35f) + 0.3f * band;
        int color = (int) (255 * Mth.clamp(pulse * ease * out, 0f, 1f));
        consumer.addVertex(pose, X[i][j] * 1.003f, Y[i][j] * 1.003f, Z[i][j] * 1.003f)
                .setColor(color, color, color, 255)
                .setUv(j * 4f / LON, i * 3f / LAT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, X[i][j] * side, Y[i][j] * side, Z[i][j] * side);
    }

    private static void vert(VertexConsumer consumer, PoseStack.Pose pose, int i, int j, int side, int mode, float age, float ease, float fade) {
        float lift = mode == 1 ? 1.006f : mode == 2 ? 1.0045f : 1f;
        float x = X[i][j] * lift;
        float y = Y[i][j] * lift;
        float z = Z[i][j] * lift;
        float u;
        float v;
        int r;
        int g;
        int b;
        int a;
        if (mode == 2) {
            u = j / (float) LON;
            v = i * 1.5f / LAT - age * 0.012f;
            r = 255;
            g = 255;
            b = 255;
            a = (int) (255 * fade);
        } else if (mode == 1) {
            u = j / (float) LON;
            v = i * 1.5f / LAT - age * 0.012f;
            float wave = 0.55f + 0.45f * Mth.sin(age * 0.28f - i * 0.55f);
            float spark = 0.18f * Mth.sin(age * 0.55f + j * 1.7f + i * 0.9f);
            float tone = Mth.clamp((0.75f + 0.25f * wave + spark) * fade, 0f, 1f);
            float hue = 0.5f + 0.5f * Mth.sin(age * 0.12f - i * 0.4f);
            r = (int) (255 * tone);
            g = (int) (255 * tone * (0.42f + 0.33f * hue));
            b = (int) (255 * tone * 0.12f);
            a = 255;
        } else {
            u = j * 4f / LON;
            v = i * 3f / LAT;
            float shimmer = 1.08f + 0.07f * Mth.sin(age * 0.15f + j * 0.45f + i * 0.35f);
            r = (int) (255 * Mth.clamp(Mth.lerp(ease, 1.0f, 0.97f) * shimmer, 0f, 1f));
            g = (int) (255 * Mth.clamp(Mth.lerp(ease, 1.0f, 0.98f) * shimmer, 0f, 1f));
            b = (int) (255 * Mth.clamp(Mth.lerp(ease, 1.0f, 1.00f) * shimmer, 0f, 1f));
            a = (int) (255 * Mth.lerp(ease, 0.9f, 0.62f));
        }
        consumer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, X[i][j] * side, Y[i][j] * side, Z[i][j] * side);
    }
}
