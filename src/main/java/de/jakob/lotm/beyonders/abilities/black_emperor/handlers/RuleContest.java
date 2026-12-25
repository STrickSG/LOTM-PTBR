package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.LivingEntity;

public final class RuleContest {
   public static final float SAME_SEQUENCE_CHANCE = 0.4F;

   private RuleContest() {
   }

   public static boolean overcomes(LivingEntity player, int targetSequence) {
      return overcomes(player, targetSequence, 0.4F);
   }

   public static boolean overcomes(LivingEntity player, int targetSequence, float sameSequenceChance) {
      int playerSequence = BeyonderData.getSequence(player);
      if (targetSequence < playerSequence) {
         return false;
      } else {
         return targetSequence == playerSequence ? player.level().random.nextDouble() < sameSequenceChance : true;
      }
   }

   public static int sequenceOf(LivingEntity entity) {
      return entity == null ? 9 : BeyonderData.getSequence(entity);
   }
}
