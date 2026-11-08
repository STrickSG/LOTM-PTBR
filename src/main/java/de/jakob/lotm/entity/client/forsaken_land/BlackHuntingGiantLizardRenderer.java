package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.entity.custom.forsaken_land.BlackHuntingGiantLizardEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BlackHuntingGiantLizardRenderer extends MobRenderer<BlackHuntingGiantLizardEntity, BlackHuntingGiantLizardModel<BlackHuntingGiantLizardEntity>> {

    private static final ResourceLocation TEXTURE = ShadowLurkerRenderer.texture("black_hunting_giant_lizard");
    private static final ResourceLocation GLOW = ShadowLurkerRenderer.texture("black_hunting_giant_lizard_glow");

    public BlackHuntingGiantLizardRenderer(EntityRendererProvider.Context context) {
        super(context, new BlackHuntingGiantLizardModel<>(context.bakeLayer(BlackHuntingGiantLizardModel.LAYER_LOCATION)), 0.9f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(BlackHuntingGiantLizardEntity entity) {
        return TEXTURE;
    }
}
