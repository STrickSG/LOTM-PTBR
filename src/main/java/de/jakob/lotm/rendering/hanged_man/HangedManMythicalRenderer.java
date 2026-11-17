package de.jakob.lotm.rendering.hanged_man;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public final class HangedManMythicalRenderer {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/mythical_creatures/hanged_man.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/mythical_creatures/hanged_man_glow.png");
    private static HangedManMythicalModel<LivingEntity> model;

    private HangedManMythicalRenderer() {
    }

    public static void render(PoseStack poseStack, MultiBufferSource buffers, int light, LivingEntity entity, float partialTick) {
        if (model == null) {
            model = new HangedManMythicalModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(HangedManMythicalModel.LAYER_LOCATION));
        }
        poseStack.pushPose();
        poseStack.translate(0.0, entity.getBbHeight() / 2.0 + 0.25, 0.0);
        float yaw = Mth.lerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        poseStack.scale(-2F, -2F, 2F);
        float age = entity.tickCount + partialTick;
        model.setupAnim(entity, entity.walkAnimation.position(partialTick), entity.walkAnimation.speed(partialTick), age, 0, 0);
        model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        int glow = (int) ((0.55f + 0.45f * FleshBodyLayer.heartbeat(age)) * 255);
        model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.color(255, glow, glow, glow));
        de.jakob.lotm.rendering.MythicalAura.shell(model, poseStack, buffers, entity, partialTick);
        poseStack.popPose();
    }
}
