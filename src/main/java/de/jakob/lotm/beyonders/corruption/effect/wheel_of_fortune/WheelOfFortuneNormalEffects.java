package de.jakob.lotm.beyonders.corruption.effect.wheel_of_fortune;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;

// all positive luck gain is reduced by 50% and all negative luck gain is increased by 50%
public class WheelOfFortuneNormalEffects implements CorruptionEffectProvider {

    @Override public String getPathway() { return "wheel_of_fortune"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        player.getData(ModAttachments.LUCK_COMPONENT).setFatesIre(true);
    }

    @Override
    public void reset(ServerPlayer player) {
        player.getData(ModAttachments.LUCK_COMPONENT).setFatesIre(false);
    }
}