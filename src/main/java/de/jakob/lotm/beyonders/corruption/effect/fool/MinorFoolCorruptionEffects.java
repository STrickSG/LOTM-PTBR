package de.jakob.lotm.beyonders.corruption.effect.fool;

import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.server.level.ServerPlayer;

public class MinorFoolCorruptionEffects implements CorruptionEffectProvider {
    @Override public String getPathway() { return "fool"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
}