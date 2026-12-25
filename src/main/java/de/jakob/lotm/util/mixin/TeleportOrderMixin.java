package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.TeleportOrder;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.RelativeMovement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ServerPlayer.class})
public class TeleportOrderMixin {
   @Inject(
      method = {"teleportTo(DDD)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void lotm$orderStep(double x, double y, double z, CallbackInfo ci) {
      if (this.lotm$blocked(x, y, z)) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void lotm$orderLevelStep(ServerLevel level, double x, double y, double z, float yaw, float pitch, CallbackInfo ci) {
      ServerPlayer player = (ServerPlayer) (Object) this;
      if (level == player.level() && this.lotm$blocked(x, y, z)) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void lotm$orderRelativeStep(
      ServerLevel level, double x, double y, double z, Set<RelativeMovement> relative, float yaw, float pitch, CallbackInfoReturnable<Boolean> cir
   ) {
      ServerPlayer player = (ServerPlayer) (Object) this;
      if (level != player.level() || relative == null) {
         return;
      }
      if (relative.contains(RelativeMovement.X) || relative.contains(RelativeMovement.Y) || relative.contains(RelativeMovement.Z)) {
         return;
      }
      if (this.lotm$blocked(x, y, z)) {
         cir.setReturnValue(false);
      }
   }

   @Unique
   private boolean lotm$blocked(double x, double y, double z) {
      if (TeleportOrder.diverting()) {
         return false;
      }
      ServerPlayer player = (ServerPlayer) (Object) this;
      if (player.connection == null) {
         return false;
      }
      return !TeleportOrder.order(player, x, y, z);
   }
}
