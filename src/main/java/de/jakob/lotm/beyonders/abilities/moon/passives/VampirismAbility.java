package de.jakob.lotm.beyonders.abilities.moon.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class VampirismAbility extends PassiveAbility {
   public VampirismAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 7));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         MoonPassiveEvents.tickVampirismAbility(level, entity);
      }
   }
}
