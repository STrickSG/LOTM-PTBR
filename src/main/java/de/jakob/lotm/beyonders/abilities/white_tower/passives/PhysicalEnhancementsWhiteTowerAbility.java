package de.jakob.lotm.beyonders.abilities.white_tower.passives;

import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PhysicalEnhancementsWhiteTowerAbility extends PhysicalEnhancementsAbility {
   public PhysicalEnhancementsWhiteTowerAbility(String id) {
      super(id);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 7));
   }

   @Override
   public List<PhysicalEnhancementsAbility.PhysicalEnhancement> getEnhancements() {
      return List.of();
   }

   @Override
   protected List<PhysicalEnhancementsAbility.PhysicalEnhancement> getEnhancementsForSequence(int sequenceLevel) {
      return switch (sequenceLevel) {
         case 0 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 7),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 40),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.ATTACK_SPEED, 5),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 3),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 1 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 6),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 30),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.ATTACK_SPEED, 4),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 2 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 5),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 23),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.ATTACK_SPEED, 4),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 3 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 4),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 15),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.ATTACK_SPEED, 3),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 1),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 4 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 3),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 12),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.ATTACK_SPEED, 3),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.REGENERATION, 1),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 5 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 6),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.ATTACK_SPEED, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.NIGHT_VISION, 1)
         );
         case 6 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 4),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.ATTACK_SPEED, 2)
         );
         case 7 -> List.of(
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.SPEED, 1),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.HEALTH, 2),
            new PhysicalEnhancementsAbility.PhysicalEnhancement(PhysicalEnhancementsAbility.EnhancementType.ATTACK_SPEED, 2)
         );
         default -> List.of();
      };
   }
}
