package de.jakob.lotm.entity.client.mother;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.entity.custom.mother.GolemBoulderEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class GolemBoulderRenderer extends EntityRenderer<GolemBoulderEntity> {
    private final BlockRenderDispatcher blocks;

    public GolemBoulderRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
        this.shadowRadius = 0.45f;
    }

    @Override
    public void render(@NotNull GolemBoulderEntity entity, float yaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffer, int light) {
        BlockState state = entity.getBlock();
        if (state.getRenderShape() == RenderShape.INVISIBLE) return;
        float age = entity.tickCount + partialTicks;
        float scale = 0.9f * entity.getScale();
        float spin = 0.7f + (entity.getId() % 7) * 0.1f;
        poseStack.pushPose();
        poseStack.translate(0, 0.5 * scale, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getId() * 47f));
        poseStack.mulPose(Axis.XP.rotationDegrees(age * 17f * spin));
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * 11f * spin));
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-0.5, -0.5, -0.5);
        blocks.renderSingleBlock(state, poseStack, buffer, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, yaw, partialTicks, poseStack, buffer, light);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull GolemBoulderEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
