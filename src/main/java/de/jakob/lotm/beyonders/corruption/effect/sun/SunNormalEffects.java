package de.jakob.lotm.beyonders.corruption.effect.sun;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.ServingCorruptionEffects;
import net.minecraft.server.level.ServerPlayer;

public class SunNormalEffects extends ServingCorruptionEffects {
    public SunNormalEffects() { super("sun"); }
    @Override public float corruptionGainBonus(ServerPlayer player, CorruptionTier tier) { return 0.10f; }
}