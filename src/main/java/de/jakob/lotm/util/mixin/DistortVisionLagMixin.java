package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DistortVisionLag;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerGamePacketListenerImpl.class})
public class DistortVisionLagMixin {
   @Inject(
      method = {"handleMovePlayer"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void lotm$holdMove(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
      if (DistortVisionLag.replaying()) return;
      ServerPlayer player = ((ServerGamePacketListenerImpl) (Object) this).player;
      if (!player.server.isSameThread()) return;
      if (DistortVisionLag.delay(player, packet)) {
         ci.cancel();
      }
   }
}
