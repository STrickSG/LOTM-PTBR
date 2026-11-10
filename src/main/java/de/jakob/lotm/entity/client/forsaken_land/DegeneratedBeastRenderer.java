package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.entity.custom.forsaken_land.DegeneratedBeastEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class DegeneratedBeastRenderer extends MobRenderer<DegeneratedBeastEntity, DegeneratedBeastModel<DegeneratedBeastEntity>> {

    private static final ResourceLocation TEXTURE = ShadowLurkerRenderer.texture("degenerated_beast");
    private static final ResourceLocation GLOW = ShadowLurkerRenderer.texture("degenerated_beast_glow");

    public DegeneratedBeastRenderer(EntityRendererProvider.Context context) {
        super(context, new DegeneratedBeastModel<>(context.bakeLayer(DegeneratedBeastModel.LAYER_LOCATION)), 0.5f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(DegeneratedBeastEntity entity) {
        return TEXTURE;
    }
}
