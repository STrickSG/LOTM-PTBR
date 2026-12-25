package de.jakob.lotm.combat;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public class SequenceGap {
   public static boolean canCounter(LivingEntity defender, @Nullable Entity attacker) {
      return attacker instanceof LivingEntity living ? sequence(defender) - sequence(living) <= 1 : true;
   }

   private static int sequence(LivingEntity entity) {
      int sequence = BeyonderData.getSequence(entity);
      return sequence < 0 ? LOTMCraft.NON_BEYONDER_SEQ : sequence;
   }
}
