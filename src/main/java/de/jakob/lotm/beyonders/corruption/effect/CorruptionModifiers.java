package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.beyonders.abilities.white_tower.StabilizationArtAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.function.ToDoubleBiFunction;

public final class CorruptionModifiers {
    private CorruptionModifiers() {}
    public static float corruptionGainMultiplier(LivingEntity entity) {return (1f + sum(entity, CorruptionEffectProvider::corruptionGainBonus)) * StabilizationArtAbility.factor(entity);}
    public static float sanityDamageMultiplier(LivingEntity entity) {return 1f + sum(entity, CorruptionEffectProvider::sanityDamageBonus);}
    private interface Bonus { float of(CorruptionEffectProvider provider, ServerPlayer player, CorruptionTier tier); }
    private static float sum(LivingEntity entity, Bonus bonus) {
        if (!(entity instanceof ServerPlayer player)) return 0f;
        float total = 0f;
        for (Map.Entry<String, CorruptionTier> entry : CorruptionManager.get(player).getPermanent().entrySet()) {
            for (CorruptionEffectProvider provider : CorruptionProviders.all(entry.getKey())) {
                if (entry.getValue().level() >= provider.minimumTier().level()) total += bonus.of(provider, player, entry.getValue());
            }
        }
        return total;
    }
}