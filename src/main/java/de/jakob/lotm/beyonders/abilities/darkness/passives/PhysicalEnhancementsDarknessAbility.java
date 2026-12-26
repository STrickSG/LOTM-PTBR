package de.jakob.lotm.beyonders.abilities.darkness.passives;

import de.jakob.lotm.beyonders.abilities.core.PhysicalEnhancementsAbility;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PhysicalEnhancementsDarknessAbility extends PhysicalEnhancementsAbility {

    private static final Map<UUID, Integer> LAST_DARKNESS = EntityCleanup.track(new ConcurrentHashMap<>());

    public PhysicalEnhancementsDarknessAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "darkness", 9
        ));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        boolean changed = false;
        if (!level.isClientSide() && entity.tickCount % 10 == 0) {
            Integer darkness = NocturnalityAbility.darkness(entity);
            changed = !darkness.equals(LAST_DARKNESS.put(entity.getUUID(), darkness));
            if (changed) refresh(entity);
        }

        super.tick(level, entity);

        if (changed && regenerationLevel(entity) <= 0) {
            MobEffectInstance regen = entity.getEffect(MobEffects.REGENERATION);
            if (regen != null && !regen.isVisible() && !regen.showIcon() && !regen.isAmbient() && regen.getDuration() <= 300) {
                entity.removeEffect(MobEffects.REGENERATION);
            }
        }
    }

    @Override
    public List<PhysicalEnhancement> getEnhancements() {
        return List.of();
    }


    @Override
    protected List<PhysicalEnhancement> getEnhancementsForSequence(int sequenceLevel, LivingEntity entity) {

        int speedModifier = 0;

        int player = NocturnalityAbility.darkness(entity);
        if (player > 0) {
            speedModifier = player + 1;
        }

        List<PhysicalEnhancement> enhancements = switch (sequenceLevel) {
            case 9 -> List.of(
                    new PhysicalEnhancement(EnhancementType.SPEED, speedModifier),
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1)
            );

            case 8 -> List.of(
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 1 + speedModifier),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 5)
            );
            case 7 -> List.of(
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 2 + speedModifier),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 6)
            );

            case 6 -> List.of(
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 2 + speedModifier),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 7)
            );

            case 5 -> List.of(
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 2 + speedModifier),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 9)
            );

            case 4 -> List.of(
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 4 + speedModifier),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 16),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 1)
            );

            case 3 -> List.of(
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 4 + speedModifier),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 17),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 1)
            );

            case 2 -> List.of(
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 5 + speedModifier),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 25),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 2)
            );

            case 1 -> List.of(
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 5 + speedModifier),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 32),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 2)
            );

            case 0 -> List.of(
                    new PhysicalEnhancement(EnhancementType.NIGHT_VISION, 1),
                    new PhysicalEnhancement(EnhancementType.SPEED, 6 + speedModifier),
                    new PhysicalEnhancement(EnhancementType.HEALTH, 45),
                    new PhysicalEnhancement(EnhancementType.REGENERATION, 3)
            );

            default -> List.of();
        };
        if (player >= 0) return enhancements;
        return enhancements.stream()
                .map(enhancement -> enhancement.getType() == EnhancementType.NIGHT_VISION || enhancement.getType() == EnhancementType.HEALTH ? enhancement
                        : new PhysicalEnhancement(enhancement.getType(), player == -1 ? enhancement.getLevel() / 2 : 0))
                .filter(enhancement -> enhancement.getLevel() > 0)
                .toList();
    }
}
