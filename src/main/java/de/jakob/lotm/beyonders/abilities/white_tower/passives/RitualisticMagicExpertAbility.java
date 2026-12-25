package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class RitualisticMagicExpertAbility extends PassiveAbility {
   public static final String ID = "ritualistic_magic_expert_ability";
   public static final float FAILURE_FACTOR = 0.5F;
   public static final float BACKLASH_FACTOR = 0.7F;

   public RitualisticMagicExpertAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 8));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   public static float failureChance(LivingEntity entity, float base) {
      return WhiteTowerUtil.has(entity, "ritualistic_magic_expert_ability") ? base * 0.5F : base;
   }

   public static float backlashFactor(LivingEntity entity) {
      return WhiteTowerUtil.has(entity, "ritualistic_magic_expert_ability") ? 0.7F : 1.0F;
   }
}
