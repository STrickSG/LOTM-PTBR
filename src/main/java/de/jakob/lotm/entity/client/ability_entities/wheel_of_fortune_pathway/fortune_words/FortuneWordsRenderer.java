package de.jakob.lotm.entity.client.ability_entities.wheel_of_fortune_pathway.fortune_words;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.client.ability_entities.wheel_of_fortune_pathway.misfortune_words.MisfortuneWordsModel;
import de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway.FortuneWordsEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class FortuneWordsRenderer extends EntityRenderer<FortuneWordsEntity> {
    private final MisfortuneWordsModel<FortuneWordsEntity> model;
    private static final float ROTATION_SPEED = 2.0F;

    public FortuneWordsRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new MisfortuneWordsModel<>(context.bakeLayer(MisfortuneWordsModel.LAYER_LOCATION));
    }

    @Override
    public void render(FortuneWordsEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(3, -3, 3);
        poseStack.translate(0, -1.5, 0);
        float rotationDegrees = ((entity.tickCount - 10) + partialTicks) * ROTATION_SPEED;
        poseStack.mulPose(Axis.YP.rotationDegrees(rotationDegrees));
        VertexConsumer vertexConsumer = buffer.getBuffer(this.model.renderType(this.getTextureLocation(entity)));
        this.model.renderToBuffer(poseStack, vertexConsumer, 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFC0F6FC);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull FortuneWordsEntity entity) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/misfortune_words/misfortune_words.png");
    }
}
