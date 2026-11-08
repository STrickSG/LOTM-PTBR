package de.jakob.lotm.entity.client.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.forsaken_land.ShadowLurkerEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class ShadowLurkerRenderer extends MobRenderer<ShadowLurkerEntity, ShadowLurkerModel<ShadowLurkerEntity>> {

    private static final ResourceLocation TEXTURE = texture("shadow_lurker");
    private static final ResourceLocation GLOW = texture("shadow_lurker_glow");

    public ShadowLurkerRenderer(EntityRendererProvider.Context context) {
        super(context, new ShadowLurkerModel<>(context.bakeLayer(ShadowLurkerModel.LAYER_LOCATION)), 0.0f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW));
    }

    @Override
    protected @Nullable RenderType getRenderType(ShadowLurkerEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        if (!bodyVisible && !translucent) return glowing ? RenderType.outline(TEXTURE) : null;
        return RenderType.entityTranslucent(TEXTURE);
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowLurkerEntity entity) {
        return TEXTURE;
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/forsaken_land/" + name + ".png");
    }
}
