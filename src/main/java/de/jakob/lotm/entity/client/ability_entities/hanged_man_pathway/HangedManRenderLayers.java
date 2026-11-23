package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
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

import java.util.function.ToIntFunction;

public final class HangedManRenderLayers {

    private HangedManRenderLayers() {
    }

    public static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hanged_man/" + name + ".png");
    }

    public static class Glow<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final ResourceLocation glow;
        private final ToIntFunction<T> tint;
        private final float pulseSpeed;

        public Glow(RenderLayerParent<T, M> parent, ResourceLocation glow, ToIntFunction<T> tint, float pulseSpeed) {
            super(parent);
            this.glow = glow;
            this.tint = tint;
            this.pulseSpeed = pulseSpeed;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float pulse = 0.72f + 0.28f * Mth.sin(ageInTicks * pulseSpeed + entity.getId() * 0.37f);
            int rgb = tint.applyAsInt(entity);
            int color = FastColor.ARGB32.color(255,
                    (int) (FastColor.ARGB32.red(rgb) * pulse), (int) (FastColor.ARGB32.green(rgb) * pulse), (int) (FastColor.ARGB32.blue(rgb) * pulse));
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(glow)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        }
    }

    public static class Haze<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final ResourceLocation texture;
        private final float grow;
        private final float pivot;
        private final int argb;

        public Haze(RenderLayerParent<T, M> parent, ResourceLocation texture, float grow, float pivot, int argb) {
            super(parent);
            this.texture = texture;
            this.grow = grow;
            this.pivot = pivot;
            this.argb = argb;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float breathe = 1f + 0.015f * Mth.sin(ageInTicks * 0.2f + entity.getId());
            poseStack.pushPose();
            poseStack.translate(0, pivot, 0);
            poseStack.scale(grow * breathe, grow * breathe, grow * breathe);
            poseStack.translate(0, -pivot, 0);
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucent(texture)), packedLight, OverlayTexture.NO_OVERLAY, argb);
            poseStack.popPose();
        }
    }
}
