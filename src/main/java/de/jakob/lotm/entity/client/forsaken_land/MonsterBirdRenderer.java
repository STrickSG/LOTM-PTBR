package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.entity.custom.forsaken_land.MonsterBirdEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MonsterBirdRenderer extends MobRenderer<MonsterBirdEntity, MonsterBirdModel<MonsterBirdEntity>> {

    private static final ResourceLocation TEXTURE = ShadowLurkerRenderer.texture("monster_bird");
    private static final ResourceLocation GLOW = ShadowLurkerRenderer.texture("monster_bird_glow");

    public MonsterBirdRenderer(EntityRendererProvider.Context context) {
        super(context, new MonsterBirdModel<>(context.bakeLayer(MonsterBirdModel.LAYER_LOCATION)), 0.3f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(MonsterBirdEntity entity) {
        return TEXTURE;
    }
}
