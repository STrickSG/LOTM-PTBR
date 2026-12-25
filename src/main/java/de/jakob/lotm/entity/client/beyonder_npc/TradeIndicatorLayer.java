package de.jakob.lotm.entity.client.beyonder_npc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class TradeIndicatorLayer extends RenderLayer<BeyonderNPCEntity, PlayerModel<BeyonderNPCEntity>> {
    private static TradeIndicatorModel<Entity> model;
    private static final ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/npc/trade_indicator.png");
    private static final double SHOW_DISTANCE = 7.0;
    private static final double FADE = 2.0;

    public TradeIndicatorLayer(RenderLayerParent<BeyonderNPCEntity, PlayerModel<BeyonderNPCEntity>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       BeyonderNPCEntity entity, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!entity.hasTrades() || entity.isInvisible()) {
            return;
        }

        Player viewer = Minecraft.getInstance().player;
        if (viewer == null) return;
        double distance = viewer.distanceTo(entity);
        if (distance >= SHOW_DISTANCE) return;
        float alpha = (float) Mth.clamp((SHOW_DISTANCE - distance) / FADE, 0.0, 1.0);

        if (model == null) {
            model = new TradeIndicatorModel<>(
                    Minecraft.getInstance().getEntityModels().bakeLayer(TradeIndicatorModel.LAYER_LOCATION)
            );
        }

        ModelPart head = getParentModel().head;
        float bob = Mth.sin(ageInTicks * 0.08f) * 0.025f;

        poseStack.pushPose();
        poseStack.translate(head.x / 16f, head.y / 16f, head.z / 16f);
        poseStack.mulPose(Axis.YP.rotation(head.yRot));
        poseStack.translate(0.46f, -0.3f + bob, 0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(-30f + Mth.sin(ageInTicks * 0.05f) * 20f));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(ageInTicks * 0.07f) * 4f));
        poseStack.scale(0.6f, 0.6f, 0.6f);

        // Get the vertex consumer with your texture
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityTranslucent(texture));

        model.renderToBuffer(poseStack, vertexConsumer, packedLight,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color((int) (alpha * 255f), 255, 255, 255));

        poseStack.popPose();
    }

}
