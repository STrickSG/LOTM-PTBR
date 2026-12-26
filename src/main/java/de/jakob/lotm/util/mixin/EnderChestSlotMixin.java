package de.jakob.lotm.util.mixin;

import de.jakob.lotm.addons.beyonderLawOfConvergence.CharacteristicTracker;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Slot.class})
public class EnderChestSlotMixin {
   @Shadow
   @Final
   public Container container;

   @Inject(
      method = {"mayPlace"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void lotm$enderChest(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
      if (this.container instanceof PlayerEnderChestContainer && CharacteristicTracker.blockedFromEnderChest(stack)) {
         cir.setReturnValue(false);
      }
   }
}
