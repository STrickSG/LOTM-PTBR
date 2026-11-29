package de.jakob.lotm.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.block.custom.SealingCaseBlock;
import de.jakob.lotm.block.entity.SealingCaseBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public class SealingCaseBlockEntityRenderer implements BlockEntityRenderer<SealingCaseBlockEntity> {
    public static final ModelResourceLocation LID = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "block/sealing_case_lid"));
    private static final float HINGE_X = 11.2f / 16f;
    private static final float HINGE_Y = 6.1f / 16f;
    private static final float HINGE_Z = 8f / 16f;
    private static final float OPEN_ANGLE = 50f;

    public SealingCaseBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(LID);
    }

    @Override
    public void render(@NotNull SealingCaseBlockEntity entity, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int light, int overlay) {
        BlockState state = entity.getBlockState();
        if (!(state.getBlock() instanceof SealingCaseBlock)) return;
        BakedModel lid = Minecraft.getInstance().getModelManager().getModel(LID);
        float yRot = (state.getValue(SealingCaseBlock.FACING).toYRot() + 180f) % 360f;
        float open = entity.openness(partialTick);
        open = 1f - (1f - open) * (1f - open);
        poseStack.pushPose();
        poseStack.translate(0.5f, 0f, 0.5f);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yRot));
        poseStack.translate(-0.5f, 0f, -0.5f);
        poseStack.translate(HINGE_X, HINGE_Y, HINGE_Z);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-OPEN_ANGLE * open));
        poseStack.translate(-HINGE_X, -HINGE_Y, -HINGE_Z);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(poseStack.last(), buffer.getBuffer(Sheets.cutoutBlockSheet()), state, lid,
                1f, 1f, 1f, light, overlay, ModelData.EMPTY, Sheets.cutoutBlockSheet());
        poseStack.popPose();
    }
}
