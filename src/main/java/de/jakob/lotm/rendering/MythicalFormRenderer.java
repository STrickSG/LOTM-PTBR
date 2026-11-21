package de.jakob.lotm.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class MythicalFormRenderer {

    private MythicalFormRenderer() {
    }

    public static ResourceLocation texture(String key) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/mythical_creatures/" + key + ".png");
    }

    public static ResourceLocation glow(String key) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/mythical_creatures/" + key + "_glow.png");
    }

    public static void render(EntityModel<Entity> model, String key, boolean translucent, float scale, float lift,
                              PoseStack poseStack, MultiBufferSource buffers, int packedLight, LivingEntity entity, float partialTick) {
        poseStack.pushPose();
        poseStack.translate(0.0, 1.5 * scale + lift, 0.0);
        float yaw = Mth.lerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        poseStack.scale(-scale, -scale, scale);

        float age = entity.tickCount + partialTick;
        model.setupAnim(entity, entity.walkAnimation.position(partialTick), entity.walkAnimation.speed(partialTick), age, 0, 0);

        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        ResourceLocation tex = texture(key);
        RenderType base = translucent ? RenderType.entityTranslucent(tex) : RenderType.entityCutoutNoCull(tex);
        model.renderToBuffer(poseStack, buffers.getBuffer(base), packedLight, overlay, -1);

        glowPass(model, key, poseStack, buffers, overlay, age);

        MythicalAura.shell(model, poseStack, buffers, entity, partialTick);
        poseStack.popPose();
    }

    public static void glowPass(EntityModel<?> model, String key, PoseStack poseStack, MultiBufferSource buffers, int overlay, float age) {
        int g = (int) ((0.78F + 0.22F * Mth.sin(age * 0.12F)) * 255);
        model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.eyes(glow(key))), LightTexture.FULL_BRIGHT, overlay,
                FastColor.ARGB32.color(255, g, g, g));
    }
}
