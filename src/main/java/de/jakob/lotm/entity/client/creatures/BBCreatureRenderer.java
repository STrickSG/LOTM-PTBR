package de.jakob.lotm.entity.client.creatures;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.rendering.bbmodel.BBModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.InventoryMenu;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class BBCreatureRenderer<T extends Mob> extends EntityRenderer<T> {
    private static final float BLEND_SPEED = 0.15f;
    private final String modelName;
    private final float yawOffset;
    private final Map<Integer, float[]> states = new HashMap<>();
    private BBModel model;
    private String moveClip;

    public BBCreatureRenderer(EntityRendererProvider.Context context, String modelName, float yawOffset, float shadow) {
        super(context);
        this.modelName = modelName;
        this.yawOffset = yawOffset;
        this.shadowRadius = shadow;
    }

    private BBModel model() {
        if (model == null) {
            model = BBModel.get("creature_models", modelName);
            Set<String> names = model.animationNames();
            for (String name : names) {
                if (!name.equals("idle") && !name.equals("attack") && !name.equals("death") && !name.equals("fly")) {
                    moveClip = name;
                    break;
                }
            }
        }
        return model;
    }

    @Override
    public void render(@NotNull T entity, float entityYaw, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffers, int light) {
        BBModel model = model();
        float age = entity.tickCount + partialTick;
        if (states.size() > 512) states.clear();
        float[] state = states.computeIfAbsent(entity.getId(), key -> new float[]{0f, 0f, -10000f});

        boolean moving = entity.walkAnimation.speed(partialTick) > 0.01f || entity.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4;
        boolean flying = model.hasAnimation("fly") && !entity.onGround() && !entity.isInWater();
        state[0] = Mth.lerp(BLEND_SPEED, state[0], moving ? 1f : 0f);
        state[1] = Mth.lerp(BLEND_SPEED, state[1], flying ? 1f : 0f);

        float attackLength = model.length("attack") * 20f;
        if (entity.swinging && age - state[2] > attackLength) state[2] = age;
        float attackProgress = age - state[2];
        float attack = attackProgress < 0f || attackProgress > attackLength ? 0f
                : Mth.clamp(Math.min(attackProgress / 3f, (attackLength - attackProgress) / 3f), 0f, 1f);

        model.resetPose();
        float seconds = age / 20f;
        if (entity.deathTime > 0 && model.hasAnimation("death")) {
            model.apply("death", (entity.deathTime + partialTick) / 20f, 1f);
        }
        else {
            float fly = state[1];
            float move = moveClip == null ? 0f : state[0];
            model.apply("idle", seconds, (1f - move) * (1f - fly) * (1f - attack));
            if (moveClip != null) model.apply(moveClip, seconds, move * (1f - fly) * (1f - attack));
            if (model.hasAnimation("fly")) model.apply("fly", seconds, fly * (1f - attack));
            if (attack > 0f) model.apply("attack", attackProgress / 20f, attack);
        }

        poseStack.pushPose();
        if (model.animationNames().isEmpty()) poseStack.translate(0.0, Mth.sin(age * 0.1f) * 0.05f, 0.0);
        float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(180f - yaw + yawOffset));
        int overlay = OverlayTexture.pack(OverlayTexture.u(0f), OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
        if (!entity.isInvisible()) model.render(poseStack, buffers, light, overlay, 0xFFFFFFFF);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull T entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
