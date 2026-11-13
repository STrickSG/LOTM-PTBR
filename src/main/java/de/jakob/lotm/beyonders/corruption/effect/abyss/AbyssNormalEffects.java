package de.jakob.lotm.beyonders.corruption.effect.abyss;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;

public class AbyssNormalEffects implements CorruptionEffectProvider {
    @Override public String getPathway() { return "abyss"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public float corruptionGainBonus(ServerPlayer player, CorruptionTier tier) { return 0.25f; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
}
