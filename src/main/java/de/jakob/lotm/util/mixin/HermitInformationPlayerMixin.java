package de.jakob.lotm.util.mixin;

import de.jakob.lotm.beyonders.abilities.hermit.high.InformatizationAbility;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Player.class})
public abstract class HermitInformationPlayerMixin {
   @Inject(
      method = {"tick"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;tick()V"
      )}
   )
   private void lotm$informationNoClip(CallbackInfo ci) {
      Player self = (Player) (Object) this;
      if (InformatizationAbility.flagged(self)) {
         self.noPhysics = true;
         self.fallDistance = 0.0F;
      }
   }

   @Inject(
      method = {"travel"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void lotm$informationMove(Vec3 input, CallbackInfo ci) {
      Player self = (Player) (Object) this;
      if (self.level().isClientSide && self.isControlledByLocalInstance() && InformatizationAbility.flagged(self)) {
         Vec3 look = self.getLookAngle();
         Vec3 left = new Vec3(look.z, 0.0, -look.x).normalize();
         double vertical = (((LivingEntityJumpAccessor)self).lotm$isJumping() ? 1 : 0) - (self.isShiftKeyDown() ? 1 : 0);
         Vec3 wish = look.scale(input.z).add(left.scale(input.x)).add(0.0, vertical, 0.0);
         if (wish.lengthSqr() > 1.0) {
            wish = wish.normalize();
         }

         boolean inside = !self.level().noCollision(self, self.getBoundingBox().deflate(0.05));
         double speed = self.getAttributeValue(Attributes.MOVEMENT_SPEED) * (inside ? 1.6 : 3.2);
         Vec3 velocity = self.getDeltaMovement().lerp(wish.scale(speed), 0.35);
         if (velocity.lengthSqr() < 1.0E-5) {
            velocity = Vec3.ZERO;
         }

         AABB next = self.getBoundingBox().move(velocity);
         if (blocked(self.level(), next)) {
            velocity = Vec3.ZERO;
         }

         self.setPos(self.position().add(velocity));
         self.setDeltaMovement(velocity);
         self.setOnGround(false);
         self.fallDistance = 0.0F;
         ci.cancel();
      }
   }

   private static boolean blocked(Level level, AABB box) {
      int x0 = (int)Math.floor(box.minX);
      int x1 = (int)Math.floor(box.maxX);
      int y0 = (int)Math.floor(box.minY);
      int y1 = (int)Math.floor(box.maxY);
      int z0 = (int)Math.floor(box.minZ);
      int z1 = (int)Math.floor(box.maxZ);
      if (y0 < level.getMinBuildHeight()) {
         return true;
      } else {
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
               for (int z = z0; z <= z1; z++) {
                  pos.set(x, y, z);
                  BlockState state = level.getBlockState(pos);
                  if (!state.isAir() && state.getDestroySpeed(level, pos) < 0.0F) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }
}
