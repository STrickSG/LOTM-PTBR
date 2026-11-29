package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.server.level.ServerPlayer;

public interface CorruptionEffectProvider {

    String getPathway();
    default CorruptionTier minimumTier() {
        return CorruptionTier.MINOR;
    }
    void tick(ServerPlayer player, CorruptionTier tier);
    default void tickFast(ServerPlayer player, CorruptionTier tier) { }
    default float sanityCapReduction(ServerPlayer player, CorruptionTier tier) {
        return 0f;
    }
    default float corruptionGainBonus(ServerPlayer player, CorruptionTier tier) {
        return 0f;
    }
    default float sanityDamageBonus(ServerPlayer player, CorruptionTier tier) {
        return 0f;
    }
    default void reset(ServerPlayer player) {}
}