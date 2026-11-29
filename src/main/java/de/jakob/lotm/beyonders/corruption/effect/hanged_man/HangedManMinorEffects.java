package de.jakob.lotm.beyonders.corruption.effect.hanged_man;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.ServingCorruptionEffects;
import net.minecraft.server.level.ServerPlayer;

//you are automatically allied to the highest Hanged Man beyonder and made into its anchor, allies stop looking like allies, Spirit Vision shows false spirit bodies
public class HangedManMinorEffects extends ServingCorruptionEffects {
    public HangedManMinorEffects() { super("hanged_man", CorruptionTier.MINOR); }

    @Override
    public void reset(ServerPlayer player) {
        super.reset(player);
        HangedManPhantoms.clear(player);
    }
}