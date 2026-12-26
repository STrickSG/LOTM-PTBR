package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class EnhancedMemoryAbility extends PassiveAbility {
   public static final String ID = "enhanced_memory_ability";

   public EnhancedMemoryAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 9));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }
}
