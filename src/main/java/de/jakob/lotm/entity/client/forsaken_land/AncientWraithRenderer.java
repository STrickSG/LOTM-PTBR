package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.entity.custom.forsaken_land.AncientWraithEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class AncientWraithRenderer extends MobRenderer<AncientWraithEntity, AncientWraithModel<AncientWraithEntity>> {

    private static final ResourceLocation TEXTURE = ShadowLurkerRenderer.texture("ancient_wraith");
    private static final ResourceLocation GLOW = ShadowLurkerRenderer.texture("ancient_wraith_glow");

    public AncientWraithRenderer(EntityRendererProvider.Context context) {
        super(context, new AncientWraithModel<>(context.bakeLayer(AncientWraithModel.LAYER_LOCATION)), 0.0f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW));
    }

    @Override
    protected @Nullable RenderType getRenderType(AncientWraithEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        if (!bodyVisible && !translucent) return glowing ? RenderType.outline(TEXTURE) : null;
        return RenderType.entityTranslucent(TEXTURE);
    }

    @Override
    public ResourceLocation getTextureLocation(AncientWraithEntity entity) {
        return TEXTURE;
    }
}
