package de.jakob.lotm.beyonders.corruption.effect.hanged_man;

import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.server.level.ServerPlayer;

// Persecution delusions: allies stop looking like allies. Purely client-side.
public class MinorHangedManCorruptionEffects implements CorruptionEffectProvider {
    @Override public String getPathway() { return "hanged_man"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
}