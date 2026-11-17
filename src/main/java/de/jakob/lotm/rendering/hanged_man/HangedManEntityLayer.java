package de.jakob.lotm.rendering.hanged_man;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HangedManComponent;
import de.jakob.lotm.attachments.ModAttachments;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class HangedManEntityLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {

    private static final ResourceLocation FLESH = tex("devour_flesh");
    private static final ResourceLocation FLESH_GLOW = tex("devour_flesh_glow");
    private static final ResourceLocation SWIRL = tex("soul_swirl");
    private static final ResourceLocation SHADOW = tex("degenerate_shadow");
    private static final ResourceLocation SHADOW_GLOW = tex("degenerate_shadow_glow");
    private static final ResourceLocation MUTATED_FLESH = tex("mutation_flesh");
    private static final ResourceLocation MUTATED_EYES = tex("mutation_eyes");
    private static final ResourceLocation MUTATED_EYES_GLOW = tex("mutation_eyes_glow");
    private static final ResourceLocation MUTATED_GILLS = tex("mutation_gills");

    public HangedManEntityLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/" + name + ".png");
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float netHeadYaw, float headPitch) {
        if (!entity.hasData(ModAttachments.HANGED_MAN_COMPONENT)) return;
        HangedManComponent data = entity.getData(ModAttachments.HANGED_MAN_COMPONENT);

        if (data.isReleasedSoul()) {
            int rgb = data.getSoulColor();
            float pulse = 0.55f + 0.25f * Mth.sin(age * 0.15f);
            int color = FastColor.ARGB32.color(255, (int) (FastColor.ARGB32.red(rgb) * pulse), (int) (FastColor.ARGB32.green(rgb) * pulse),
                    (int) (FastColor.ARGB32.blue(rgb) * pulse));
            float scroll = age * 0.01f;
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.energySwirl(SWIRL, scroll % 1f, (scroll * 0.7f) % 1f)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucent(SWIRL)), light, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.color(150, 8, 4, 16));
        }

        if (data.isDegenerate()) renderDegenerate(poseStack, buffer, light, age);
        int mutation = data.getMutation(entity.level().getGameTime());
        if (mutation > 0) renderMutation(poseStack, buffer, light, age, mutation);

        if (data.getDevouredBy() >= 0) {
            float progress = DevourRenderer.progress(data, entity.level().getGameTime(), partialTick);
            float throb = 1.02f + 0.03f * Mth.sin(age * 0.9f) + 0.04f * progress;
            poseStack.pushPose();
            poseStack.translate(0, 0.75, 0);
            poseStack.scale(throb, throb, throb);
            poseStack.translate(0, -0.75, 0);
            int alpha = (int) (Mth.clamp(0.2f + progress * 0.95f, 0f, 1f) * 255);
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucent(FLESH)), light, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.color(alpha, 255, 255, 255));
            int glow = (int) ((0.4f + 0.6f * FleshBodyLayer.heartbeat(age * 1.6f)) * 255 * Math.min(1f, progress * 2f));
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(FLESH_GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.color(255, glow, glow, glow));
            poseStack.popPose();
        }
    }

    private void renderDegenerate(PoseStack poseStack, MultiBufferSource buffer, int light, float age) {
        poseStack.pushPose();
        float sway = Mth.sin(age * 0.07f);
        poseStack.translate(sway * 0.02f, -0.06f + Mth.sin(age * 0.11f) * 0.015f, 0.16f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(sway * 2.5f));
        poseStack.scale(1.07f, 1.09f, 1.07f);
        getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucent(SHADOW)), light, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(215, 255, 255, 255));
        int glow = (int) (110 + 80 * Mth.sin(age * 0.09f));
        getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(SHADOW_GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, glow, glow, glow));
        poseStack.popPose();
    }

    private void renderMutation(PoseStack poseStack, MultiBufferSource buffer, int light, float age, int mutation) {
        poseStack.pushPose();
        float scale = switch (mutation) {
            case 3 -> 1.07f + 0.03f * Mth.sin(age * 0.18f);
            case 1 -> 1.006f;
            default -> 1.015f;
        };
        poseStack.translate(0, 0.75, 0);
        poseStack.scale(scale, scale, scale);
        poseStack.translate(0, -0.75, 0);
        switch (mutation) {
            case 1 -> overlay(poseStack, buffer, light, MUTATED_FLESH, 190, 150, 160, 120);
            case 2 -> {
                overlay(poseStack, buffer, light, MUTATED_EYES, 255, 255, 255, 255);
                boolean blink = (int) (age / 9f) % 7 == 0;
                int glow = blink ? 40 : 200;
                getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(MUTATED_EYES_GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        FastColor.ARGB32.color(255, glow, glow, glow));
            }
            case 3 -> overlay(poseStack, buffer, light, MUTATED_FLESH, 200, 235, 150, 160);
            case 4 -> overlay(poseStack, buffer, light, MUTATED_FLESH, 215, 150, 60, 60);
            case 5 -> {
                int flap = (int) (170 + 60 * Mth.sin(age * 0.5f));
                overlay(poseStack, buffer, light, MUTATED_GILLS, flap, 255, 255, 255);
            }
            default -> {
            }
        }
        poseStack.popPose();
    }

    private void overlay(PoseStack poseStack, MultiBufferSource buffer, int light, ResourceLocation texture, int alpha, int red, int green, int blue) {
        getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucent(texture)), light, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(alpha, red, green, blue));
    }
}
