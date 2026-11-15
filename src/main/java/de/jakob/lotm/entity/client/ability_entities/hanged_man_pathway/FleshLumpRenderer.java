package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.FleshLumpEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public class FleshLumpRenderer<T extends FleshLumpEntity> extends EntityRenderer<T> {

    private static final ResourceLocation TEXTURE = HangedManRenderLayers.texture("flesh_lump");
    private static final ResourceLocation GLOW = HangedManRenderLayers.texture("flesh_lump_glow");

    private final FleshLumpModel<T> model;

    public FleshLumpRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new FleshLumpModel<>(context.bakeLayer(FleshLumpModel.LAYER_LOCATION));
        shadowRadius = 0.15f;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float age = entity.tickCount + partialTick;
        float s = entity.renderScale();
        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() * 0.5, 0);
        poseStack.scale(s, s, s);
        poseStack.scale(-1, -1, 1);
        poseStack.translate(0, -1.25, 0);
        model.setupAnim(entity, 0, 0, age, 0, 0);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        int c = (int) (255 * (0.6f + 0.4f * Mth.sin(age * 0.8f)));
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, c, c, c));
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }
}
