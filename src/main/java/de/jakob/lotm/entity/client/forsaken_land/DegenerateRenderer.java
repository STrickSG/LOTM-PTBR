package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.entity.custom.forsaken_land.DegenerateEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class DegenerateRenderer extends MobRenderer<DegenerateEntity, DegenerateModel<DegenerateEntity>> {

    private static final ResourceLocation TEXTURE = ShadowLurkerRenderer.texture("degenerate");
    private static final ResourceLocation GLOW = ShadowLurkerRenderer.texture("degenerate_glow");

    public DegenerateRenderer(EntityRendererProvider.Context context) {
        super(context, new DegenerateModel<>(context.bakeLayer(DegenerateModel.LAYER_LOCATION)), 0.6f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(DegenerateEntity entity) {
        return TEXTURE;
    }
}
