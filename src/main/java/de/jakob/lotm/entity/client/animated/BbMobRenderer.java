package de.jakob.lotm.entity.client.animated;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.animated.BbAnimatedMonster;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BbMobRenderer<T extends BbAnimatedMonster> extends MobRenderer<T, BbAnimatedModel<T>> {

    private final ResourceLocation texture;
    private final float scale;

    public BbMobRenderer(EntityRendererProvider.Context context, String modelId, float shadow, float scale) {
        super(context, new BbAnimatedModel<>(context.bakeLayer(BbModelData.layerLocation(modelId)),
                BbModelData.get(modelId)), shadow * scale);
        this.texture = BbModelData.get(modelId).texture;
        this.scale = scale;
    }

    public static <T extends BbAnimatedMonster> EntityRendererProvider<T> of(String modelId, float shadow) {
        return ctx -> new BbMobRenderer<>(ctx, modelId, shadow, 1f);
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        if (scale != 1f) poseStack.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
