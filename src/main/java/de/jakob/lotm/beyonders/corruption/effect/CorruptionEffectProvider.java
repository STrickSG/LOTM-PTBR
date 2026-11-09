package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.server.level.ServerPlayer;

public interface CorruptionEffectProvider {

    String getPathway();

    void tick(ServerPlayer player, CorruptionTier tier);

    default float sanityCapReduction(ServerPlayer player, CorruptionTier tier) {
        return 0f;
    }
}