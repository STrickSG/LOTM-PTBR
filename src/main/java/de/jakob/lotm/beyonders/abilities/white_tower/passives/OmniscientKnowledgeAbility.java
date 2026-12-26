package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class OmniscientKnowledgeAbility extends PassiveAbility {
   public static final String ID = "omniscient_knowledge_ability";

   public OmniscientKnowledgeAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 0));
   }

   @Override
   public void tick(Level level, LivingEntity entity) {
   }
}
