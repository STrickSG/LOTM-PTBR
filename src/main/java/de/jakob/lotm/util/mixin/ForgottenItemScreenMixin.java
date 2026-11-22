package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.permanentWounds.ForgottenItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class ForgottenItemScreenMixin {
    @Shadow
    protected Slot hoveredSlot;

    @Inject(method = "renderSlot(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;)V", at = @At("HEAD"), cancellable = true)
    private void lotm$hideForgottenSlot(GuiGraphics graphics, Slot slot, CallbackInfo ci) {
        if (ForgottenItems.isForgotten(slot.getItem())) ci.cancel();
    }

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/GuiGraphics;II)V", at = @At("HEAD"), cancellable = true)
    private void lotm$hideForgottenTooltip(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (hoveredSlot != null && ForgottenItems.isForgotten(hoveredSlot.getItem())) ci.cancel();
    }
}
