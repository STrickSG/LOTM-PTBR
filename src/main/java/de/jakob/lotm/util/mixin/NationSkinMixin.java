package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.black_emperor.client.NationModels;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({AbstractClientPlayer.class})
public abstract class NationSkinMixin {
   @Inject(
      method = {"getSkin"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void lotm$nationSkin(CallbackInfoReturnable<PlayerSkin> cir) {
      PlayerSkin skin = NationModels.shownSkin((AbstractClientPlayer) (Object) this);
      if (skin != null) {
         cir.setReturnValue(skin);
      }
   }
}
