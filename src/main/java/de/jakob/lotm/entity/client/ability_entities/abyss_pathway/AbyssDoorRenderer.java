package de.jakob.lotm.entity.client.ability_entities.abyss_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.entity.client.ability_entities.door_pathway.travelers_door.TravelersDoorModel;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.AbyssGateEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class AbyssDoorRenderer extends EntityRenderer<AbyssGateEntity> {

    private final TravelersDoorModel<AbyssGateEntity> model;
    private static final float SCALE_FACTOR = 2.5f;
    private static final float OUTLINE_SCALE = 1.02f;

    public AbyssDoorRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new TravelersDoorModel<>(
                context.bakeLayer(TravelersDoorModel.LAYER_LOCATION)
        );
    }
    @Override
    public void render(AbyssGateEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {

        poseStack.pushPose();
        poseStack.translate(0.0D, 1.5D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0f));
        poseStack.scale(SCALE_FACTOR, SCALE_FACTOR, SCALE_FACTOR);
        poseStack.pushPose();
        poseStack.scale(OUTLINE_SCALE, OUTLINE_SCALE, OUTLINE_SCALE);
        RenderType outlineRenderType = RenderType.eyes(this.getTextureLocation(entity));
        VertexConsumer outlineConsumer = buffer.getBuffer(outlineRenderType);
        int outlineColor = 0xFFFFFFFF;
        this.model.renderToBuffer(poseStack, outlineConsumer, 15,OverlayTexture.NO_OVERLAY, outlineColor);
        poseStack.popPose();
        RenderType renderType = RenderType.entityTranslucent(this.getTextureLocation(entity));
        VertexConsumer vertexConsumer = buffer.getBuffer(renderType);
        int color = 0xFFFFFFFF;
        this.model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, color);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    protected int getBlockLightLevel(AbyssGateEntity entity, BlockPos blockPos) {
        return 15;
    }
    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull AbyssGateEntity entity) {
        int frame = (entity.tickCount / 3) % 7;
        return ResourceLocation.fromNamespaceAndPath("lotm", "textures/entity/travelers_door/travelers_door_" + frame + ".png");
    }
}