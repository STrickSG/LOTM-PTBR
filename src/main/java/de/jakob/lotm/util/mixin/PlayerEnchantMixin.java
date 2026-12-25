package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.paragon.passives.AppraisalPassiveAbility;
import de.jakob.lotm.beyonders.acting.ActingHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerEnchantMixin {
    @Shadow
    protected int enchantmentSeed;

    @Inject(method = "onEnchantmentPerformed", at = @At("HEAD"))
    private void lotm$enchantActing(ItemStack stack, int levels, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide()) ActingHandler.onActingEvent(self, "enchant_item");
    }

    @Inject(method = "onEnchantmentPerformed", at = @At("HEAD"), cancellable = true)
    private void lotm$freeEnchanting(ItemStack stack, int levels, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.level().isClientSide() || !AppraisalPassiveAbility.freeEnchanting(self)) return;
        this.enchantmentSeed = self.getRandom().nextInt();
        ci.cancel();
    }
}
