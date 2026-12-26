package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionUtil;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntity.class})
public abstract class DefinitionHitboxMixin {
   @Inject(
      method = {"getDimensions"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void lotmcraft$defineHitbox(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
      LivingEntity self = (LivingEntity) (Object) this;
      float scale = DefinitionUtil.hitboxScale(self);
      if (scale != 1.0F) {
         EntityDimensions dims = (EntityDimensions)cir.getReturnValue();
         cir.setReturnValue(dims.scale(scale, scale).withEyeHeight(dims.eyeHeight()));
      }
   }
}
