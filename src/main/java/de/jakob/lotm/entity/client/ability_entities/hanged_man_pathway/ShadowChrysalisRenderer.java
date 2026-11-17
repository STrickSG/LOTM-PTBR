package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.ShadowChrysalisEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public class ShadowChrysalisRenderer extends EntityRenderer<ShadowChrysalisEntity> {

    private static final ResourceLocation TEXTURE = HangedManRenderLayers.texture("shadow_chrysalis");
    private static final ResourceLocation GLOW = HangedManRenderLayers.texture("shadow_chrysalis_glow");

    private final ShadowChrysalisModel<ShadowChrysalisEntity> model;

    public ShadowChrysalisRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new ShadowChrysalisModel<>(context.bakeLayer(ShadowChrysalisModel.LAYER_LOCATION));
        shadowRadius = 0.7f;
    }

    @Override
    public void render(ShadowChrysalisEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float age = entity.tickCount + partialTick;
        float form = Mth.clamp(age / 10f, 0f, 1f);
        float eased = 1 - (1 - form) * (1 - form) * (1 - form);
        float scale = entity.getScale();
        poseStack.pushPose();
        poseStack.scale(scale * (0.6f + 0.4f * eased), scale * eased, scale * (0.6f + 0.4f * eased));
        poseStack.scale(-1, -1, 1);
        poseStack.translate(0, -1.501, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getId() * 37 % 360));
        model.setupAnim(entity, 0, 0, age, 0, 0);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        float struggle = entity.getStruggle(partialTick);
        float pulse = 0.55f + 0.45f * Mth.sin(age * (0.15f + struggle * 0.5f));
        int c = (int) (255 * Mth.clamp(pulse + struggle * 0.3f, 0, 1));
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, c, c, c));
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowChrysalisEntity entity) {
        return TEXTURE;
    }
}
