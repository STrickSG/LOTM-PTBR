package de.jakob.lotm.beyonders.acting.method.trouble;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class TroubleAI {
   private TroubleAI() {
   }

   static void tick(ServerLevel level, LivingEntity s, Trouble t) {
      if (!t.active()) {
         return;
      }
      if (t.following != null) {
         if (level.getPlayerByUUID(t.following) instanceof ServerPlayer p && p.distanceTo(s) < 48.0F) {
            if (p.distanceTo(s) > 3.0F) {
               TroubleManager.moveTo(s, p.blockPosition());
            }
         } else {
            t.following = null;
         }
      }

      if (t.type == Trouble.Type.STRANDED && s.distanceToSqr(Vec3.atCenterOf(t.answerPos)) < 256.0) {
         if (t.following != null && t.credit == null) {
            t.touch(t.following, "escort", level.getGameTime());
         }

         TroubleManager.resolve(level, s, t, true);
         return;
      }
      if (t.info.hasUUID("dreamcure") && level.isDay() && !s.isSleeping()) {
         t.touch(t.info.getUUID("dreamcure"), "dream", level.getGameTime());
         TroubleManager.resolve(level, s, t, true);
         return;
      }
      boolean selfSolve = t.info.getBoolean("self_solve");
      if (t.cluePos != null && !t.info.getBoolean("clueReached")) {
         moveToward(level, s, t.cluePos);
         if (s.distanceToSqr(Vec3.atCenterOf(t.cluePos)) < 9.0) {
            t.info.putBoolean("clueReached", true);
            if (t.type == Trouble.Type.THREATENED) {
               t.info.putBoolean("warned", true);
               t.selfResolve = true;
            } else if (t.type != Trouble.Type.LOST && t.type != Trouble.Type.STRANDED) {
               TroubleManager.resolve(level, s, t, true);
               return;
            }
         }
         return;
      }
      if (t.info.getBoolean("clueReached") || selfSolve) {
         switch (t.type) {
            case LOST:
            case STRANDED:
               moveToward(level, s, t.answerPos);
               if (t.type == Trouble.Type.LOST && s.distanceToSqr(Vec3.atCenterOf(t.answerPos)) < 9.0) {
                  TroubleManager.resolve(level, s, t, true);
               }
               break;
            case THREATENED:
               t.info.putBoolean("warned", true);
               t.selfResolve = true;
               break;
            default:
               if (selfSolve) {
                  long since = t.info.getLong("self_solve_at");
                  if (since == 0L) {
                     t.info.putLong("self_solve_at", level.getGameTime());
                  } else if (level.getGameTime() - since > 400L) {
                     TroubleManager.resolve(level, s, t, true);
                  }
               }
         }
      }
   }

   static void moveToward(ServerLevel level, LivingEntity s, BlockPos target) {
      Vec3 to = Vec3.atCenterOf(target).subtract(s.position());
      if (to.length() <= 20.0) {
         TroubleManager.moveTo(s, target);
         return;
      }
      Vec3 step = s.position().add(to.normalize().scale(16.0));
      int x = (int)Math.floor(step.x);
      int z = (int)Math.floor(step.z);
      int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
      TroubleManager.moveTo(s, new BlockPos(x, y, z));
   }
}
