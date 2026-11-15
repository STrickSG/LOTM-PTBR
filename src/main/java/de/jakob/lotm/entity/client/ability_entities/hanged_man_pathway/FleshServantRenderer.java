package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshServantEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class FleshServantRenderer extends MobRenderer<FleshServantEntity, FleshServantModel<FleshServantEntity>> {

    private static final ResourceLocation TEXTURE = HangedManRenderLayers.texture("flesh_servant");
    private static final ResourceLocation GLOW = HangedManRenderLayers.texture("flesh_servant_glow");

    public FleshServantRenderer(EntityRendererProvider.Context context) {
        super(context, new FleshServantModel<>(context.bakeLayer(FleshServantModel.LAYER_LOCATION)), 0.9f);
        addLayer(new HangedManRenderLayers.Glow<>(this, GLOW, e -> 0xFFFFFF, 0.25f));
    }

    @Override
    public ResourceLocation getTextureLocation(FleshServantEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(FleshServantEntity entity, PoseStack poseStack, float partialTick) {
        float swell = entity.getSwell(partialTick);
        float wobble = swell > 0 ? 1f + Mth.sin(swell * 100f) * 0.02f * swell : 1f;
        float s = 1.25f * (1f + swell * 0.18f) * wobble;
        poseStack.scale(s, 1.25f * (1f + swell * 0.08f), s);
    }

    @Override
    protected float getWhiteOverlayProgress(FleshServantEntity entity, float partialTick) {
        float swell = entity.getSwell(partialTick);
        return (int) (swell * 10f) % 2 == 0 ? 0f : Mth.clamp(swell, 0.5f, 1f);
    }
}
