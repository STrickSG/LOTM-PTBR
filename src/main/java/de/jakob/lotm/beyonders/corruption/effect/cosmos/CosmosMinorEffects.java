package de.jakob.lotm.beyonders.corruption.effect.cosmos;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;

//  Cosmos and every corruption gained after it are hidden from you until Sequence 2.
public class CosmosMinorEffects implements CorruptionEffectProvider {
    @Override public String getPathway() { return CosmosVeil.PATHWAY; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void reset(ServerPlayer player) {
        CosmosVeil.forget(player);
    }
}