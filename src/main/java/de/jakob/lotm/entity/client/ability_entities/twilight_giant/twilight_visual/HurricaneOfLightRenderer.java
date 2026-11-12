package de.jakob.lotm.entity.client.ability_entities.twilight_giant.twilight_visual;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.HurricaneOfLightEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

public class HurricaneOfLightRenderer extends EntityRenderer<HurricaneOfLightEntity> {
    public HurricaneOfLightRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HurricaneOfLightEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
    }

    @Override
    public boolean shouldRender(HurricaneOfLightEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(HurricaneOfLightEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
