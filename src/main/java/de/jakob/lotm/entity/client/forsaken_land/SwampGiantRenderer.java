package de.jakob.lotm.entity.client.forsaken_land;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.forsaken_land.SwampGiantEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SwampGiantRenderer extends MobRenderer<SwampGiantEntity, SwampGiantModel<SwampGiantEntity>> {

    private static final ResourceLocation TEXTURE = ShadowLurkerRenderer.texture("swamp_giant");
    private static final ResourceLocation GLOW = ShadowLurkerRenderer.texture("swamp_giant_glow");
    private static final float SCALE = 1.4f;

    public SwampGiantRenderer(EntityRendererProvider.Context context) {
        super(context, new SwampGiantModel<>(context.bakeLayer(SwampGiantModel.LAYER_LOCATION)), 1.4f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW));
    }

    @Override
    protected void scale(SwampGiantEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(SwampGiantEntity entity) {
        return TEXTURE;
    }
}
