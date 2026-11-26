package de.jakob.lotm.entity.client.severed_limb;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.entity.custom.SeveredLimbEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public class SeveredLimbEntityRenderer extends EntityRenderer<SeveredLimbEntity> {
    private final PlayerModel<AbstractClientPlayer> wide;
    private final PlayerModel<AbstractClientPlayer> slim;

    public SeveredLimbEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.wide = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
        this.slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.shadowRadius = 0.15f;
    }

    private PlayerSkin skin(SeveredLimbEntity entity) {
        UUID owner = entity.owner().orElse(null);
        if (owner == null) return DefaultPlayerSkin.get(entity.getUUID());
        Player player = entity.level().getPlayerByUUID(owner);
        if (player instanceof AbstractClientPlayer clientPlayer) return clientPlayer.getSkin();
        return DefaultPlayerSkin.get(owner);
    }

    public static void drawPart(PlayerModel<AbstractClientPlayer> model, boolean thin, int part, PoseStack pose, VertexConsumer consumer, int light) {
        ModelPart limb;
        ModelPart layer;
        float centerX = 0f;
        float centerY;
        switch (part) {
            case 0 -> {
                limb = model.leftArm;
                layer = model.leftSleeve;
                centerX = thin ? 0.5f : 1f;
                centerY = 4f;
            }
            case 1 -> {
                limb = model.rightArm;
                layer = model.rightSleeve;
                centerX = thin ? -0.5f : -1f;
                centerY = 4f;
            }
            case 2 -> {
                limb = model.leftLeg;
                layer = model.leftPants;
                centerY = 6f;
            }
            case 4 -> {
                limb = model.head;
                layer = model.hat;
                centerY = -4f;
            }
            case 5 -> {
                limb = model.body;
                layer = model.jacket;
                centerY = 6f;
            }
            default -> {
                limb = model.rightLeg;
                layer = model.rightPants;
                centerY = 6f;
            }
        }
        pose.pushPose();
        pose.translate(-centerX / 16f, -centerY / 16f, 0);
        render(limb, pose, consumer, light);
        render(layer, pose, consumer, light);
        pose.popPose();
    }

    @Override
    public void render(SeveredLimbEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        PlayerSkin skin = skin(entity);
        boolean thin = skin.model() == PlayerSkin.Model.SLIM;
        pose.pushPose();
        pose.translate(0, entity.part() >= 4 ? 0.25 : 0.15, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180f - entity.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(90f + Mth.lerp(partialTick, entity.tumbleO, entity.tumble)));
        pose.scale(-1f, -1f, 1f);
        drawPart(thin ? slim : wide, thin, entity.part(), pose, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private static void render(ModelPart part, PoseStack pose, VertexConsumer consumer, int light) {
        boolean visible = part.visible;
        boolean skip = part.skipDraw;
        float x = part.x, y = part.y, z = part.z, xRot = part.xRot, yRot = part.yRot, zRot = part.zRot;
        part.visible = true;
        part.skipDraw = false;
        part.setPos(0, 0, 0);
        part.setRotation(0, 0, 0);
        part.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
        part.visible = visible;
        part.skipDraw = skip;
        part.setPos(x, y, z);
        part.setRotation(xRot, yRot, zRot);
    }

    @Override
    public ResourceLocation getTextureLocation(SeveredLimbEntity entity) {
        return skin(entity).texture();
    }
}
