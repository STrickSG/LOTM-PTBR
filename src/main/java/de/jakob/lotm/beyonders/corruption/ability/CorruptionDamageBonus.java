package de.jakob.lotm.beyonders.corruption.ability;

import net.minecraft.network.chat.Component;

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
    public static net.minecraft.network.chat.MutableComponent describe(LivingEntity entity) {
        CorruptionComponent component = CorruptionManager.get(entity);
        CorruptionTier highest = CorruptionTier.NONE;
        for (CorruptionTier tier : component.getPermanent().values()) if (tier.isAbove(highest)) highest = tier;
        if (highest == CorruptionTier.NONE && component.getMeterValue() <= 0f) return null;
        String name = highest.name().charAt(0) + highest.name().substring(1).toLowerCase(Locale.ROOT);
        return Component.translatableWithFallback("lotmcraft.msg.corruption_damage_bonus.describe", "Corruption: %s (%s%%)", net.minecraft.network.chat.Component.translatableWithFallback("lotmcraft.corruption.tier." + highest.name().toLowerCase(Locale.ROOT), name), String.valueOf(Math.round(component.getMeterValue())));
    }
}