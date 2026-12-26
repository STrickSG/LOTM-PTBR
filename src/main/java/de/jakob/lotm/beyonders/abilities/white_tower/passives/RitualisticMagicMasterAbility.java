package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.util.BeyonderData;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class RitualisticMagicMasterAbility extends PassiveAbility {
   public static final String ID = "ritualistic_magic_master_ability";
   public static final float ECHO_CHANCE = 0.25F;
   public static final float LEEWAY_KNOWLEDGE = 30.0F;
   public static final int ECHO_DELAY = 40;

   public RitualisticMagicMasterAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 7));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }

   public static int leeway(LivingEntity entity) {
      if (!WhiteTowerUtil.has(entity, "ritualistic_magic_master_ability")) {
         return 0;
      } else {
         for (Entry<String, Float> entry : WhiteTowerUtil.codex(entity).getKnowledge().entrySet()) {
            if (entry.getValue() >= 30.0F && BeyonderData.implementedPathways.contains(entry.getKey())) {
               return 1;
            }
         }

         return 0;
      }
   }

   public static boolean echoes(LivingEntity entity) {
      return WhiteTowerUtil.has(entity, "ritualistic_magic_master_ability") && entity.getRandom().nextFloat() < 0.25F;
   }
}
