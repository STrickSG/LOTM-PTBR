package de.jakob.lotm.beyonders.corruption.effect.abyss;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

// Sheet: you gain sanity 25% slower.
public class AbyssMinorEffects implements CorruptionEffectProvider {

    private static final float GAIN_MULTIPLIER = 0.75f;

    @Override public String getPathway() { return "abyss"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
    public static float sanityGainMultiplier(LivingEntity entity) {
        return CorruptionEffects.has(entity, "abyss") ? GAIN_MULTIPLIER : 1f;
    }
}
