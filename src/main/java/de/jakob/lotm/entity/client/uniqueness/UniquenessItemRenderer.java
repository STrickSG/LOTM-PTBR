package de.jakob.lotm.entity.client.uniqueness;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.item.custom.UniquenessItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class UniquenessItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static UniquenessItemRenderer instance;

    public static UniquenessItemRenderer instance() {
        if (instance == null) {
            instance = new UniquenessItemRenderer();
        }
        return instance;
    }

    private UniquenessItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        if (!(stack.getItem() instanceof UniquenessItem item)) return;
        float time = UniquenessRelicRenderer.time(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        if (context == ItemDisplayContext.GUI) {
            poseStack.translate(0, Mth.sin(time * 0.08F) * 0.03F, 0);
        }
        UniquenessRelicRenderer.View view = switch (context) {
            case GUI -> UniquenessRelicRenderer.View.GUI;
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> UniquenessRelicRenderer.View.VIEW;
            default -> UniquenessRelicRenderer.View.WORLD;
        };
        UniquenessRelicRenderer.render(item.getPathway(), poseStack, buffer, packedLight, time, 1.0F, 0, view);
        poseStack.popPose();
    }
}
