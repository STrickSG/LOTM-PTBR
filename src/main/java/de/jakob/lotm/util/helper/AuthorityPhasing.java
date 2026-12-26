package de.jakob.lotm.util.helper;

import de.jakob.lotm.util.mixin.LivingEntityJumpAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class AuthorityPhasing {
   public static final double SINK_SPEED = 0.12;
   public static final double RISE_SPEED = 0.2;
   private static final double REACH = 0.7;
   private static final double WALK_FACTOR = 2.158;
   private static final double MAX_STEP = 0.45;

   private AuthorityPhasing() {
   }

   public static void phaseTravel(Player player, Vec3 input) {
      Level level = player.level();
      player.fallDistance = 0.0F;
      double vertical = 0.0;
      if (player.isShiftKeyDown() && player.getY() > level.getMinBuildHeight() + 3) {
         vertical = -0.12;
      } else if (((LivingEntityJumpAccessor)player).lotm$isJumping()) {
         vertical = 0.2;
      }

      Vec3 look = player.getLookAngle();
      Vec3 flatLeft = new Vec3(look.z, 0.0, -look.x).normalize();
      Vec3 wish = look.scale(input.z).add(flatLeft.scale(input.x)).add(0.0, vertical, 0.0);
      if (wish.lengthSqr() > 1.0) {
         wish = wish.normalize();
      }

      double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED) * 2.158;
      Vec3 motion = wish.scale(speed);
      Vec3 velocity = player.getDeltaMovement().lerp(motion, 0.45);
      if (velocity.lengthSqr() < 1.0E-5) {
         velocity = Vec3.ZERO;
      }

      Vec3 moved = step(player, velocity);
      player.setDeltaMovement(moved);
      player.setOnGround(false);
      player.calculateEntityAnimation(false);
   }

   private static Vec3 step(Player player, Vec3 velocity) {
      int steps = Math.max(1, Mth.ceil(velocity.length() / 0.45));
      Vec3 step = velocity.scale(1.0 / steps);
      Vec3 total = Vec3.ZERO;
      double floor = player.level().getMinBuildHeight() + 1;

      for (int i = 0; i < steps; i++) {
         Vec3 applied = Vec3.ZERO;

         for (Vec3 axis : new Vec3[]{new Vec3(step.x, 0.0, 0.0), new Vec3(0.0, 0.0, step.z), new Vec3(0.0, step.y, 0.0)}) {
            if (axis.lengthSqr() != 0.0) {
               Vec3 next = player.position().add(axis);
               if (!(next.y < floor)) {
                  player.setPos(next.x, next.y, next.z);
                  applied = applied.add(axis);
               }
            }
         }

         total = total.add(applied);
         if (applied.lengthSqr() == 0.0) {
            break;
         }
      }

      return total;
   }

   public static boolean blockedAheadOrAbove(LivingEntity entity) {
      Level level = entity.level();
      Vec3 facing = facing(entity);
      return facing == null
            || !isSolid(level, entity.getX() + facing.x, entity.getY() + 0.1, entity.getZ() + facing.z)
               && !isSolid(level, entity.getX() + facing.x, entity.getY() + entity.getBbHeight() * 0.8, entity.getZ() + facing.z)
         ? entity.getDeltaMovement().y > 0.02 && isSolid(level, entity.getX(), entity.getY() + entity.getBbHeight() + 0.1, entity.getZ())
         : true;
   }

   public static boolean insideSolid(LivingEntity entity) {
      Level level = entity.level();
      return isSolid(level, entity.getX(), entity.getY() + 0.1, entity.getZ())
         || isSolid(level, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ());
   }

   private static Vec3 facing(LivingEntity entity) {
      Vec3 motion = entity.getDeltaMovement();
      Vec3 flat = new Vec3(motion.x, 0.0, motion.z);
      if (flat.lengthSqr() < 1.0E-6) {
         if (!entity.horizontalCollision) {
            return null;
         }

         Vec3 look = entity.getLookAngle();
         flat = new Vec3(look.x, 0.0, look.z);
      }

      return flat.lengthSqr() < 1.0E-6 ? null : flat.normalize().scale(0.7);
   }

   private static boolean isSolid(Level level, double x, double y, double z) {
      BlockPos pos = BlockPos.containing(x, y, z);
      BlockState state = level.getBlockState(pos);
      return !state.getCollisionShape(level, pos).isEmpty();
   }
}
