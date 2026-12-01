package de.jakob.lotm.entity.client.ability_entities.abyss_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodCloneEntity;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.BloodCloneModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws the prepared blood model (BloodCloneModel) with the blood texture.
 * The player's skin is not used. The closer the explosion, the stronger the shaking, swelling and pulsation.
 */
public class BloodCloneRenderer extends EntityRenderer<BloodCloneEntity> {
    private static final ResourceLocation BLOOD_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/blood_clone.png");

    private final BloodCloneModel model;

    public BloodCloneRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new BloodCloneModel(context.bakeLayer(BloodCloneModel.LAYER));
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(BloodCloneEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // after the body explodes it is gone (the entity lives a little longer for the prolonged splash)
        if (entity.tickCount >= BloodCloneEntity.LIFETIME) {
            return;
        }

        float age = entity.tickCount + partialTick;
        float progress = Mth.clamp(age / BloodCloneEntity.LIFETIME, 0.0F, 1.0F);

        poseStack.pushPose();

        // Whole-body tremor: the amplitude grows toward the moment of the explosion
        float amp = 0.01F + 0.06F * progress * progress;
        poseStack.translate(
                Mth.sin(age * 9.1F) * amp,
                Mth.sin(age * 13.3F) * amp * 0.4F,
                Mth.cos(age * 11.7F) * amp);
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(age * 17.0F) * amp * 80.0F));

        // Standard humanoid model transform
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        float swell = 0.9375F * (1.0F + 0.2F * progress * progress);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.scale(swell, swell, swell);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        model.setupAnim(age, Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), progress);

        // The blood "glows" from within - it never goes fully dark in dark places
        int light = LightTexture.pack(
                Math.max(LightTexture.block(packedLight), 8),
                Math.max(LightTexture.sky(packedLight), 8));

        // Brightness pulsation like a heartbeat
        float pulse = 0.82F + 0.18F * Mth.sin(age * (0.9F + 2.2F * progress));
        int c = (int) (pulse * 255.0F);
        int color = (0xF2 << 24) | (c << 16) | (c << 8) | c;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(BLOOD_TEXTURE));
        model.render(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, color);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodCloneEntity entity) {
        return BLOOD_TEXTURE;
    }
}
