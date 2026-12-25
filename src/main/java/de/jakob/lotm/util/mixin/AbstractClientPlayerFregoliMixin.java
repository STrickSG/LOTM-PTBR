package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.corruption.effect.fool.FoolCorruptionClient;
import de.jakob.lotm.rendering.error.ErrorClientState;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerFregoliMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void lotm$fregoliSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        PlayerSkin borrowed = ErrorClientState.fakeOutfitSkin(player.getUUID(), player.level().getGameTime());
        if (borrowed != null) {
            cir.setReturnValue(borrowed);
            return;
        }
        PlayerSkin swapped = FoolCorruptionClient.swappedSkin(player);
        if (swapped != null) cir.setReturnValue(swapped);
    }
}