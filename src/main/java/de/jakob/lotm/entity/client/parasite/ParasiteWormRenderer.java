package de.jakob.lotm.entity.client.parasite;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.entity.custom.ParasiteWormEntity;
import net.minecraft.client.model.SilverfishModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ParasiteWormRenderer extends EntityRenderer<ParasiteWormEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/silverfish.png");
    private static final int TINT = 0xC8A9B4FF;

    private final SilverfishModel<ParasiteWormEntity> model;

    public ParasiteWormRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SilverfishModel<>(context.bakeLayer(ModelLayers.SILVERFISH));
        this.shadowRadius = 0f;
    }

    @Override
    public void render(ParasiteWormEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(180f + yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.scale(0.55f, 0.55f, 0.55f);
        poseStack.scale(-1f, -1f, 1f);
        poseStack.translate(0, -1.501, 0);

        model.setupAnim(entity, 0, 0, entity.tickCount + partialTick, 0, 0);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, TINT);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(ParasiteWormEntity entity) {
        return TEXTURE;
    }
}
