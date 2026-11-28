package de.jakob.lotm.rendering.mother;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.mother.AnimalTransformationAbility;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PolarBearModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.PolarBear;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class BearFormRenderer {
    private static final ResourceLocation PELT = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/mother/grizzly_bear.png");
    private static final float SCALE = 2.5f;

    private static PolarBearModel<PolarBear> model;
    private static PolarBear dummy;

    private BearFormRenderer() {
    }

    public static void render(PoseStack poseStack, MultiBufferSource buffer, int light, LivingEntity entity, float partialTick) {
        if (model == null) model = new PolarBearModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.POLAR_BEAR));
        if (dummy == null || dummy.level() != entity.level()) dummy = EntityType.POLAR_BEAR.create(entity.level());
        if (dummy == null) return;

        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot) - bodyYaw;
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        float walk = entity.walkAnimation.position(partialTick);
        float walkSpeed = Math.min(1f, entity.walkAnimation.speed(partialTick));
        float age = entity.tickCount + partialTick;
        float swipe = entity.getAttackAnim(partialTick);
        float rear = Mth.sin(swipe * Mth.PI);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180f - bodyYaw));
        poseStack.scale(-SCALE, -SCALE, SCALE);
        poseStack.translate(0, -1.501, 0);
        if (rear > 0) {
            poseStack.translate(0, 1.45, 0.55);
            poseStack.mulPose(Axis.XP.rotationDegrees(-34f * rear));
            poseStack.translate(0, -1.45, -0.55);
        }

        model.attackTime = swipe;
        model.young = false;
        model.prepareMobModel(dummy, walk, walkSpeed, partialTick);
        model.setupAnim(dummy, walk, walkSpeed, age, Mth.clamp(headYaw, -40f, 40f), pitch * 0.5f);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(PELT)), light,
                LivingEntityRenderer.getOverlayCoords(entity, 0f), -1);
        poseStack.popPose();
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player != null && AnimalTransformationAbility.isBear(player)) event.setCanceled(true);
    }
}
