package de.jakob.lotm.beyonders.abilities.paragon.passives;

import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PhysicalEnhancementsParagonAbility extends PhysicalEnhancementsAbility {

    public PhysicalEnhancementsParagonAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 8));
    }

    @Override
    public List<PhysicalEnhancement> getEnhancements() {
        return List.of();
    }

    @Override
    protected List<PhysicalEnhancement> getEnhancementsForSequence(int sequenceLevel) {
        return switch (sequenceLevel) {
            case 8 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, 1),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 4)
            );
            case 7 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, 1),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 6)
            );
            case 6 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, 2),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 8)
            );
            case 5 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, 2),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 10)
            );
            case 4 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, 3),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 16),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 1)
            );
            case 3 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, 3),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 18),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 1)
            );
            case 2 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, 4),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 25),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 2)
            );
            case 1 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, 4),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 32),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 2)
            );
            case 0 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, 5),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 44),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 3)
            );
            default -> List.of();
        };
    }
}
