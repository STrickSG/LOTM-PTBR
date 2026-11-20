package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowHoundEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class ShadowHoundRenderer extends MobRenderer<ShadowHoundEntity, ShadowHoundModel<ShadowHoundEntity>> {

    private static final ResourceLocation TEXTURE = HangedManRenderLayers.texture("shadow_hound");
    private static final ResourceLocation GLOW = HangedManRenderLayers.texture("shadow_hound_glow");

    public ShadowHoundRenderer(EntityRendererProvider.Context context) {
        super(context, new ShadowHoundModel<>(context.bakeLayer(ShadowHoundModel.LAYER_LOCATION)), 0.5f);
        addLayer(new HangedManRenderLayers.Haze<>(this, TEXTURE, 1.07f, 0.9f, 0x58100820));
        addLayer(new HangedManRenderLayers.Glow<>(this, GLOW, e -> 0xFFFFFF, 0.15f));
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowHoundEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(ShadowHoundEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.15f, 1.15f, 1.15f);
    }
}
