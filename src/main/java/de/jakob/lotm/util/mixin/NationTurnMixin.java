package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.black_emperor.client.NationModels;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({Entity.class})
public abstract class NationTurnMixin {
   @ModifyVariable(
      method = {"turn"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private double lotm$distortYaw(double yaw) {
      return (Object) this instanceof LocalPlayer player && NationModels.inside()
         ? yaw * (0.4 + player.getRandom().nextDouble() * 1.1) + (player.getRandom().nextDouble() - 0.5) * 2.5
         : yaw;
   }

   @ModifyVariable(
      method = {"turn"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 1
   )
   private double lotm$distortPitch(double pitch) {
      return (Object) this instanceof LocalPlayer player && NationModels.inside()
         ? pitch * (0.3 + player.getRandom().nextDouble() * 1.2) + (player.getRandom().nextDouble() - 0.5) * 1.5
         : pitch;
   }
}
