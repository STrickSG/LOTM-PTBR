package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.entity.custom.forsaken_land.StormRemnantEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class StormRemnantRenderer extends MobRenderer<StormRemnantEntity, StormRemnantModel<StormRemnantEntity>> {

    private static final ResourceLocation TEXTURE = ShadowLurkerRenderer.texture("storm_remnant");
    private static final ResourceLocation GLOW = ShadowLurkerRenderer.texture("storm_remnant_glow");

    public StormRemnantRenderer(EntityRendererProvider.Context context) {
        super(context, new StormRemnantModel<>(context.bakeLayer(StormRemnantModel.LAYER_LOCATION)), 0.4f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW));
    }

    @Override
    protected @Nullable RenderType getRenderType(StormRemnantEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        if (!bodyVisible && !translucent) return glowing ? RenderType.outline(TEXTURE) : null;
        return RenderType.entityTranslucent(TEXTURE);
    }

    @Override
    protected int getBlockLightLevel(StormRemnantEntity entity, BlockPos pos) {
        return Math.max(10, super.getBlockLightLevel(entity, pos));
    }

    @Override
    public ResourceLocation getTextureLocation(StormRemnantEntity entity) {
        return TEXTURE;
    }
}
