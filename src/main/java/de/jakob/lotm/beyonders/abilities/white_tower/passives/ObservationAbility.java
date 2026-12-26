package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class ObservationAbility extends PassiveAbility {
   public static final String ID = "observation_ability";
   public static final double BASE_RANGE = 16.0;
   public static final double RANGE_PER_SEQUENCE = 6.0;
   public static final int BASE_MEMORY = 2400;
   public static final int MEMORY_PER_SEQUENCE = 1200;

   public ObservationAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 8));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   private static int steps(int sequence) {
      return Math.max(0, 8 - Math.max(0, sequence));
   }

   public static double range(int sequence) {
      return 16.0 + 6.0 * steps(sequence);
   }

   public static int memory(int sequence) {
      return 2400 + 1200 * steps(sequence);
   }
}
