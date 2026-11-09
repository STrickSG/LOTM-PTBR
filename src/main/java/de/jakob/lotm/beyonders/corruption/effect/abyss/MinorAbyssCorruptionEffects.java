package de.jakob.lotm.beyonders.corruption.effect.abyss;

import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.server.level.ServerPlayer;


//Compulsive craving: hunger drains faster and food gives half as much
public class MinorAbyssCorruptionEffects implements CorruptionEffectProvider {
    private static final float EXTRA_EXHAUSTION_PER_SECOND = 0.1f;
    @Override public String getPathway() { return "abyss"; }
    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {player.getFoodData().addExhaustion(EXTRA_EXHAUSTION_PER_SECOND);}
}