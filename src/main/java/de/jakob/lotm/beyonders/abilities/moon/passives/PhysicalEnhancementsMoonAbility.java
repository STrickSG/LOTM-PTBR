package de.jakob.lotm.beyonders.abilities.moon.passives;

import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PhysicalEnhancementsMoonAbility extends PhysicalEnhancementsAbility {
   public PhysicalEnhancementsMoonAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("moon", 8));
   }

   @Override
   public List<PhysicalEnhancementsAbility.PhysicalEnhancement> getEnhancements() {
      return List.of();
   }

   @Override
   protected List<PhysicalEnhancementsAbility.PhysicalEnhancement> getEnhancementsForSequence(int sequenceLevel) {
      return switch (sequenceLevel) {
         case 0 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 5),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 45),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 6),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 1 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 4),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 36),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 5),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 2 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 4),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 30),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 5),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 3 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 3),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 22),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 4),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 4 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 3),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 18),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 4),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 5 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 10),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 3),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 6 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 8),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 7 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 7),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 8 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 1),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 5),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 1)
         );
         default -> List.of();
      };
   }
}
