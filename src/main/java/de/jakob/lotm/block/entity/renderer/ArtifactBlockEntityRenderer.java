package de.jakob.lotm.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.block.entity.ArtifactBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.jetbrains.annotations.NotNull;

public class ArtifactBlockEntityRenderer implements BlockEntityRenderer<ArtifactBlockEntity> {
    public ArtifactBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(@NotNull ArtifactBlockEntity entity, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int light, int overlay) {
        if (entity.artifact().isEmpty()) return;
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(entity.bondedState(), poseStack, buffer, light, overlay);
    }
}
