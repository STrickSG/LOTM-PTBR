package de.jakob.lotm.entity.client.forsaken_land;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.entity.custom.forsaken_land.DeepSeaNagaEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public class DeepSeaNagaRenderer extends MobRenderer<DeepSeaNagaEntity, DeepSeaNagaModel<DeepSeaNagaEntity>> {

    private static final ResourceLocation TEXTURE = ShadowLurkerRenderer.texture("deep_sea_naga");
    private static final ResourceLocation GLOW = ShadowLurkerRenderer.texture("deep_sea_naga_glow");

    public DeepSeaNagaRenderer(EntityRendererProvider.Context context) {
        super(context, new DeepSeaNagaModel<>(context.bakeLayer(DeepSeaNagaModel.LAYER_LOCATION)), 0.5f);
        this.addLayer(new ForsakenGlowLayer<>(this, GLOW));
    }

    @Override
    protected void setupRotations(DeepSeaNagaEntity entity, PoseStack poseStack, float bob, float yBodyRot,
                                  float partialTick, float scale) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, scale);
        if (entity.isInWater()) {
            float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0f - pitch));
            poseStack.translate(0.0f, -1.0f, 0.3f);
        }
    }

    @Override
    protected @Nullable RenderType getRenderType(DeepSeaNagaEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        if (!bodyVisible && !translucent) return glowing ? RenderType.outline(TEXTURE) : null;
        return RenderType.entityTranslucent(TEXTURE);
    }

    @Override
    public ResourceLocation getTextureLocation(DeepSeaNagaEntity entity) {
        return TEXTURE;
    }
}
