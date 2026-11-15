package de.jakob.lotm.entity.client.fire_raven;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.FireRavenEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class FireRavenRenderer extends MobRenderer<FireRavenEntity, FireRavenModel<FireRavenEntity>> {
    private static ResourceLocation texture(FireRavenEntity entity, boolean glow) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID,
                "textures/entity/fire_raven/fire_raven_" + entity.variantName() + (glow ? "_glow" : "") + ".png");
    }

    public FireRavenRenderer(EntityRendererProvider.Context context) {
        super(context, new FireRavenModel<>(context.bakeLayer(FireRavenModel.LAYER_LOCATION)), 0f);
        addLayer(new EmberLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(FireRavenEntity entity) {
        return texture(entity, false);
    }

    @Override
    protected void scale(FireRavenEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.35F, 1.35F, 1.35F);
    }

    @Override
    protected int getBlockLightLevel(FireRavenEntity entity, BlockPos pos) {
        return 15;
    }

    private static class EmberLayer extends RenderLayer<FireRavenEntity, FireRavenModel<FireRavenEntity>> {
        EmberLayer(RenderLayerParent<FireRavenEntity, FireRavenModel<FireRavenEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, FireRavenEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float flicker = 0.8F + 0.2F * Mth.sin(ageInTicks * 0.9F + entity.getId()) * Mth.sin(ageInTicks * 0.37F);
            int color = ((int) (255 * flicker) << 24) | 0xFFFFFF;
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(texture(entity, true))), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, color);
        }
    }
}
