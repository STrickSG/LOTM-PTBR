package de.jakob.lotm.util.mixin;

import de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway.CycleOfFateEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({HopperBlockEntity.class})
public abstract class HopperCycleMixin {
   @Inject(
      method = {"suckInItems(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/entity/Hopper;)Z"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void lotm$stopCycleSuction(Level level, Hopper hopper, CallbackInfoReturnable<Boolean> cir) {
      if (CycleOfFateEntity.inside(level, new Vec3(hopper.getLevelX(), hopper.getLevelY(), hopper.getLevelZ()))) {
         cir.setReturnValue(false);
      }
   }
}
