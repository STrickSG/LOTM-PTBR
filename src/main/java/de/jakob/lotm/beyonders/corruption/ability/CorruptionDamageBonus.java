package de.jakob.lotm.beyonders.corruption.ability;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.world.entity.LivingEntity;

import java.util.Locale;

public final class CorruptionDamageBonus {

    private CorruptionDamageBonus() {}
    private static int points(LivingEntity entity) {
        int total = 0;
        for (CorruptionTier tier : CorruptionManager.get(entity).getPermanent().values()) total += tier.level();
        return total;
    }
    public static boolean isCorrupted(LivingEntity entity) { return points(entity) > 0; }
    public static float multiplier(LivingEntity entity) {
        return 1f + Math.min(1f, points(entity) / 9f);
    }
    public static String describe(LivingEntity entity) {
        CorruptionComponent component = CorruptionManager.get(entity);
        CorruptionTier highest = CorruptionTier.NONE;
        for (CorruptionTier tier : component.getPermanent().values()) if (tier.isAbove(highest)) highest = tier;
        if (highest == CorruptionTier.NONE && component.getMeterValue() <= 0f) return null;
        String name = highest.name().charAt(0) + highest.name().substring(1).toLowerCase(Locale.ROOT);
        return "Corruption: " + (highest == CorruptionTier.NONE ? "None" : name) + " (" + Math.round(component.getMeterValue()) + "%)";
    }
}