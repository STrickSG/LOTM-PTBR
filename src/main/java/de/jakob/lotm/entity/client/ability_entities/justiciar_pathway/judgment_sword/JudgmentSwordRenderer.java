package de.jakob.lotm.entity.client.ability_entities.justiciar_pathway.judgment_sword;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.client.ability_entities.vfx.VfxGeo;
import de.jakob.lotm.entity.client.ability_entities.vfx.VfxRenderTypes;
import de.jakob.lotm.entity.custom.ability_entities.justiciar_pathway.JudgmentSwordEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.Random;

public class JudgmentSwordRenderer extends EntityRenderer<JudgmentSwordEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            LOTMCraft.MOD_ID, "textures/entity/judgment_sword/judgment_sword_v2.png");
    private static final ResourceLocation GLOW_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            LOTMCraft.MOD_ID, "textures/entity/judgment_sword/judgment_sword_v2_glow.png");

    private static final float TIP_Y = -1.0F;
    private static final float GUARD_Y = 5.7F;
    private static final float POMMEL_Y = 7.7F;
    private static final float CENTER_Y = (TIP_Y + POMMEL_Y) / 2;

    private static final float SEAL_RADIUS = 3.4F;

    private final JudgmentSwordModel<JudgmentSwordEntity> model;

    public JudgmentSwordRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new JudgmentSwordModel<>(context.bakeLayer(JudgmentSwordModel.LAYER_LOCATION));
    }

    @Override
    public boolean shouldRender(JudgmentSwordEntity entity, Frustum frustum, double x, double y, double z) {
        return entity.distanceToSqr(x, y, z) < 160 * 160;
    }

    @Override
    public void render(JudgmentSwordEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = entity.getAge(partialTicks);
        float impact = entity.getImpactAge(partialTicks);
        boolean landed = impact >= 0;
        boolean hovering = !landed && age < JudgmentSwordEntity.HOVER_TICKS;
        boolean falling = !landed && !hovering;

        float appear = easeOutBack(Mth.clamp(age / 7.0F, 0, 1));
        float fadeOut = landed ? 1 - Mth.clamp((impact - (JudgmentSwordEntity.LINGER_TICKS - 14)) / 14.0F, 0, 1) : 1;
        float pulse = 0.85F + 0.15F * Mth.sin(age * 0.6F);

        double entityY = Mth.lerp(partialTicks, entity.yOld, entity.getY());
        double groundAbs = entity.getGroundY();
        float groundY = Double.isNaN(groundAbs) ? (float) -JudgmentSwordEntity.HOVER_HEIGHT : (float) (groundAbs - entityY) + 0.06F;

        float yaw = new Random(entity.getId()).nextInt(360);

        poseStack.pushPose();
        poseStack.translate(0, CENTER_Y, 0);
        poseStack.scale(appear, appear, appear);
        poseStack.translate(0, -CENTER_Y, 0);

        renderSword(poseStack, buffer, yaw, 0, 0xFFFFFF, fadeOut);
        if (falling) {
            for (int i = 1; i <= 3; i++) {
                renderSword(poseStack, buffer, yaw, i * 2.6F, 0xFFE2A6, 0.38F / i);
            }
        }

        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        Vector3f look = camera.getLookVector();

        VertexConsumer glow = buffer.getBuffer(VfxRenderTypes.GLOW);
        PoseStack.Pose pose = poseStack.last();

        float bladeGlow = (landed ? 0.6F : 1.0F) * pulse * fadeOut;
        VfxGeo.beam(glow, pose, 0, TIP_Y, 0, 0, POMMEL_Y, 0, 0.35F, 1.1F,
                VfxGeo.argb(0.22F * bladeGlow, 1.0F, 0.84F, 0.5F), VfxGeo.argb(0.32F * bladeGlow, 1.0F, 0.84F, 0.5F), look);
        VfxGeo.beam(glow, pose, 0, TIP_Y, 0, 0, GUARD_Y, 0, 0.12F, 0.4F,
                VfxGeo.argb(0.45F * bladeGlow, 1.0F, 0.97F, 0.88F), VfxGeo.argb(0.35F * bladeGlow, 1.0F, 0.97F, 0.88F), look);
        float flare = (hovering ? 1.0F : 0.6F) * fadeOut;
        VfxGeo.star(glow, pose, 0, GUARD_Y, 0, 2.8F * pulse, 0.14F, age * 0.05F,
                VfxGeo.argb(0.75F * flare, 1.0F, 0.93F, 0.75F), left, up, look);
        VfxGeo.glow(glow, pose, 0, GUARD_Y, 0, 1.6F, VfxGeo.argb(0.35F * flare, 1.0F, 0.85F, 0.55F), left, up);

        if (age < 9) {
            float f = 1 - age / 9.0F;
            VfxGeo.glow(glow, pose, 0, CENTER_Y, 0, 7.0F * (0.4F + 0.6F * (1 - f)), VfxGeo.argb(0.7F * f, 1.0F, 0.95F, 0.8F), left, up);
            VfxGeo.star(glow, pose, 0, CENTER_Y, 0, 9.0F * (1 - f * f) + 1, 0.3F, 0.4F,
                    VfxGeo.argb(0.9F * f, 1.0F, 0.98F, 0.9F), left, up, look);
        }
        poseStack.popPose();

        pose = poseStack.last();

        if (hovering) {
            float h = Mth.clamp(age / JudgmentSwordEntity.HOVER_TICKS, 0, 1);
            float flicker = 0.75F + 0.25F * Mth.sin(age * 2.3F);
            float w = 0.05F + 0.12F * h * h;
            VfxGeo.beam(glow, pose, 0, TIP_Y, 0, 0, groundY, 0, w, w * 1.6F,
                    VfxGeo.argb(0.75F * flicker, 1.0F, 0.95F, 0.8F), VfxGeo.argb((0.25F + 0.6F * h) * flicker, 1.0F, 0.85F, 0.5F), look);
        }

        if (falling) {
            VfxGeo.beam(glow, pose, 0, POMMEL_Y - 1, 0, 0, POMMEL_Y + 14, 0, 0.9F, 0.05F,
                    VfxGeo.argb(0.5F, 1.0F, 0.92F, 0.7F), VfxGeo.argb(0, 1.0F, 0.92F, 0.7F), look);
        }

        float sealIn = Mth.clamp(age / 8.0F, 0, 1);
        float sealIntensity;
        float sealScale = 1;
        if (!landed) {
            sealIntensity = 0.45F + 0.55F * Mth.clamp(age / (JudgmentSwordEntity.HOVER_TICKS + 4.0F), 0, 1);
        } else {
            float burn = 1 + 0.8F * Mth.clamp(1 - impact / 6.0F, 0, 1);
            sealIntensity = burn * (1 - Mth.clamp(impact / JudgmentSwordEntity.LINGER_TICKS, 0, 1));
            sealScale = 1 + 0.3F * easeOut(Mth.clamp(impact / 10.0F, 0, 1));
        }
        renderSeal(glow, pose, groundY, age, sealIn, sealIntensity * pulse, SEAL_RADIUS * sealScale);

        if (landed) {
            if (impact < 7) {
                float f = 1 - impact / 7.0F;
                VfxGeo.glow(glow, pose, 0, 1.0F, 0, 9.0F * (1.2F - f * 0.6F), VfxGeo.argb(0.9F * f, 1.0F, 0.96F, 0.85F), left, up);
                VfxGeo.star(glow, pose, 0, 1.0F, 0, 14.0F, 0.45F, 0.2F, VfxGeo.argb(f, 1.0F, 0.98F, 0.9F), left, up, look);
            }
            if (impact < 16) {
                float f = 1 - impact / 16.0F;
                float w = 2.2F * f * (0.7F + 0.3F * Mth.sin(impact * 1.7F));
                VfxGeo.beam(glow, pose, 0, groundY, 0, 0, groundY + 48, 0, w, w * 0.4F,
                        VfxGeo.argb(0.75F * f, 1.0F, 0.9F, 0.6F), VfxGeo.argb(0, 1.0F, 0.9F, 0.6F), look);
                VfxGeo.beam(glow, pose, 0, groundY, 0, 0, groundY + 40, 0, w * 0.35F, w * 0.1F,
                        VfxGeo.argb(0.9F * f, 1.0F, 1.0F, 0.95F), VfxGeo.argb(0, 1.0F, 1.0F, 0.95F), look);
            }
            shockwave(glow, pose, groundY + 0.05F, impact, 16, 12.0F, 0.9F, 1.0F, 0.9F, 0.6F);
            shockwave(glow, pose, groundY + 0.08F, impact - 3, 14, 7.0F, 0.5F, 1.0F, 0.97F, 0.85F);
        }
    }

    private void renderSword(PoseStack poseStack, MultiBufferSource buffer, float yaw, float yOffset, int rgb, float alpha) {
        if (alpha <= 0.01F) return;
        poseStack.pushPose();
        poseStack.translate(0, yOffset, 0);
        poseStack.scale(2, -2, 2);
        poseStack.translate(0, -1, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        this.model.renderToBuffer(poseStack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                VfxGeo.withAlpha(rgb, alpha));
        int g = (int) (255 * Mth.clamp(alpha, 0, 1));
        this.model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 0xFF000000 | (g << 16) | (g << 8) | g);
        poseStack.popPose();
    }

    private static void renderSeal(VertexConsumer c, PoseStack.Pose p, float y, float age, float drawIn,
                                   float intensity, float radius) {
        if (intensity <= 0.01F || drawIn <= 0) return;
        int gold = VfxGeo.argb(Math.min(1, 0.85F * intensity), 1.0F, 0.82F, 0.45F);
        int white = VfxGeo.argb(Math.min(1, 0.9F * intensity), 1.0F, 0.96F, 0.85F);
        int faint = VfxGeo.argb(Math.min(1, 0.4F * intensity), 1.0F, 0.85F, 0.55F);
        float spin = age * 0.03F;
        float sweep = Mth.TWO_PI * drawIn;

        VfxGeo.flatArc(c, p, 0, y, 0, radius, 0.16F, spin, sweep, white, 64);
        VfxGeo.flatArc(c, p, 0, y, 0, radius * 0.8F, 0.09F, -spin * 1.5F, sweep, gold, 56);
        VfxGeo.flatArc(c, p, 0, y, 0, radius * 0.34F, 0.1F, spin * 2, sweep, gold, 32);

        float inner = radius * 0.8F;
        for (int sq = 0; sq < 2; sq++) {
            float base = (sq == 0 ? -spin : spin * 0.7F) + sq * Mth.PI / 4;
            for (int k = 0; k < 4; k++) {
                float a0 = base + k * Mth.HALF_PI;
                float a1 = a0 + Mth.HALF_PI;
                float x0 = Mth.cos(a0) * inner, z0 = Mth.sin(a0) * inner;
                float x1 = Mth.cos(a1) * inner, z1 = Mth.sin(a1) * inner;
                float lx = Mth.lerp(drawIn, x0, x1), lz = Mth.lerp(drawIn, z0, z1);
                VfxGeo.flatLine(c, p, y, x0, z0, lx, lz, 0.07F, gold);
            }
        }

        for (int k = 0; k < 8; k++) {
            float a = spin * 2 + k * Mth.TWO_PI / 8;
            float ca = Mth.cos(a), sa = Mth.sin(a);
            float r1 = radius * 0.34F, r2 = Mth.lerp(drawIn, r1, radius * 0.62F);
            VfxGeo.flatLine(c, p, y, ca * r1, sa * r1, ca * r2, sa * r2, 0.05F, faint);
        }
        int ticks = 28;
        for (int k = 0; k < (int) (ticks * drawIn); k++) {
            float a = -spin * 1.5F + k * Mth.TWO_PI / ticks;
            float ca = Mth.cos(a), sa = Mth.sin(a);
            float len = (k % 4 == 0) ? 0.14F : 0.06F;
            float r = radius * 0.9F;
            VfxGeo.flatLine(c, p, y, ca * (r - len), sa * (r - len), ca * (r + len), sa * (r + len), 0.06F, gold);
        }

        VfxGeo.flatDisc(c, p, 0, y, 0, radius * 1.15F, VfxGeo.argb(0.22F * intensity * drawIn, 1.0F, 0.85F, 0.55F), 0, 32);
    }

    private static void shockwave(VertexConsumer c, PoseStack.Pose p, float y, float t, float duration,
                                  float maxRadius, float width, float r, float g, float b) {
        if (t < 0 || t > duration) return;
        float f = t / duration;
        float radius = 0.8F + maxRadius * easeOut(f);
        float alpha = (1 - f) * (1 - f);
        VfxGeo.flatRing(c, p, 0, y, 0, radius, width * (1 - 0.6F * f) + 0.1F, VfxGeo.argb(alpha, r, g, b), 72);
    }

    private static float easeOut(float t) {
        float u = 1 - t;
        return 1 - u * u * u;
    }

    private static float easeOutBack(float t) {
        float c1 = 1.70158F;
        float c3 = c1 + 1;
        float u = t - 1;
        return 1 + c3 * u * u * u + c1 * u * u;
    }

    @Override
    protected int getBlockLightLevel(JudgmentSwordEntity entity, BlockPos blockpos) {
        return 15;
    }

    @Override
    public ResourceLocation getTextureLocation(JudgmentSwordEntity entity) {
        return TEXTURE;
    }
}
