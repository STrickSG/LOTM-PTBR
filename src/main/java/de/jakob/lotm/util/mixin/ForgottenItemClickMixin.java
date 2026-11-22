package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.permanentWounds.ForgottenItems;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class ForgottenItemClickMixin {
    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @Inject(method = "clicked(IILnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;)V", at = @At("HEAD"), cancellable = true)
    private void lotm$uncoverForgotten(int slotId, int button, ClickType clickType, Player player, CallbackInfo ci) {
        if (slotId < 0 || slotId >= slots.size()) return;
        Slot slot = slots.get(slotId);
        if (!ForgottenItems.isForgotten(slot.getItem())) return;
        ForgottenItems.uncover(slot.getItem());
        slot.setChanged();
        ci.cancel();
    }
}
