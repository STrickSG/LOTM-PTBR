package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowRavenEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class ShadowRavenRenderer extends MobRenderer<ShadowRavenEntity, ShadowRavenModel<ShadowRavenEntity>> {

    private static final ResourceLocation TEXTURE = HangedManRenderLayers.texture("shadow_raven");
    private static final ResourceLocation GLOW = HangedManRenderLayers.texture("shadow_raven_glow");

    public ShadowRavenRenderer(EntityRendererProvider.Context context) {
        super(context, new ShadowRavenModel<>(context.bakeLayer(ShadowRavenModel.LAYER_LOCATION)), 0f);
        addLayer(new HangedManRenderLayers.Haze<>(this, TEXTURE, 1.08f, 1.0f, 0x50100820));
        addLayer(new HangedManRenderLayers.Glow<>(this, GLOW, e -> 0xFFFFFF, 0.3f));
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowRavenEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(ShadowRavenEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.1f, 1.1f, 1.1f);
    }
}
