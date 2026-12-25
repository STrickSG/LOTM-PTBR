package de.jakob.lotm.beyonders.abilities.moon.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class NightmareResistanceAbility extends PassiveAbility {
   public NightmareResistanceAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 5));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
      if (!level.isClientSide) {
         MoonPassiveEvents.tickNightmareResistanceAbility(level, entity);
      }
   }
}
