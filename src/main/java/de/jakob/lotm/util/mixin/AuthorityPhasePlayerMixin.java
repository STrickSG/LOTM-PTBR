package de.jakob.lotm.util.mixin;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.helper.AuthorityPhasing;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Player.class})
public abstract class AuthorityPhasePlayerMixin {
   @Unique
   private boolean lotm$authorityPhased = false;

   @Inject(
      method = {"tick"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;tick()V"
      )}
   )
   private void lotm$authorityPhase(CallbackInfo ci) {
      Player self = (Player) (Object) this;
      int phase = self.hasData(ModAttachments.AUTHORITY_PHASE.get()) ? (Integer)self.getData(ModAttachments.AUTHORITY_PHASE.get()) : 0;
      boolean sinking = phase != 0 && self.isShiftKeyDown() && self.getY() > self.level().getMinBuildHeight() + 3;
      boolean givingWay = phase != 0 && (sinking || AuthorityPhasing.blockedAheadOrAbove(self) || AuthorityPhasing.insideSolid(self));
      if (!givingWay) {
         if (this.lotm$authorityPhased) {
            self.noPhysics = false;
            self.resetFallDistance();
            this.lotm$authorityPhased = false;
         }
      } else {
         self.noPhysics = true;
         self.resetFallDistance();
         this.lotm$authorityPhased = true;
      }
   }

   @Inject(
      method = {"travel"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void lotm$authorityPhaseTravel(Vec3 travelVector, CallbackInfo ci) {
      Player self = (Player) (Object) this;
      if (!this.lotm$authorityPhased) {
         return;
      }
      if (self.level().isClientSide && self.isControlledByLocalInstance()) {
         AuthorityPhasing.phaseTravel(self, travelVector);
         ci.cancel();
      }
   }
}
