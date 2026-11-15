package de.jakob.lotm.entity.client.ability_entities.hanged_man_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.RisenShadowEntity;
import de.jakob.lotm.rendering.hanged_man.TintedBufferSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class RisenShadowRenderer extends EntityRenderer<RisenShadowEntity> {

    private static boolean rendering;

    public RisenShadowRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0f;
    }

    @Override
    public void render(RisenShadowEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        LivingEntity host = entity.host();
        if (host == null || rendering) return;
        EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(host);
        float rise = entity.riseProgress(partialTick);
        float eased = 1 - (1 - rise) * (1 - rise);
        float sway = Mth.sin((entity.tickCount + partialTick) * 0.15f) * 3f;
        poseStack.pushPose();
        poseStack.scale(1.08f, 1.08f * eased, 1.08f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(sway));
        float hurt = entity.hurtTime > 0 ? 0.35f : 0f;
        float tone = 0.07f + hurt;
        rendering = true;
        try {
            renderer.render(host, Mth.lerp(partialTick, host.yRotO, host.getYRot()), partialTick, poseStack,
                    new TintedBufferSource(buffer, tone, tone * 0.5f, tone * 1.5f + 0.02f, light), light);
        } finally {
            rendering = false;
        }
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(RisenShadowEntity entity) {
        return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    }
}
