package de.jakob.lotm.beyonders.corruption.effect.hanged_man;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.ServingCorruptionEffects;
import net.minecraft.server.level.ServerPlayer;

public class HangedManNormalEffects extends ServingCorruptionEffects {
    public HangedManNormalEffects() { super("hanged_man"); }
    @Override public float sanityDamageBonus(ServerPlayer player, CorruptionTier tier) { return 0.10f; }
}
