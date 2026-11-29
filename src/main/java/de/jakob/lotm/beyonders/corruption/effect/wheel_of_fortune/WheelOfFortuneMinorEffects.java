package de.jakob.lotm.beyonders.corruption.effect.wheel_of_fortune;

import de.jakob.lotm.attachments.LuckComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;

// Sheet: your base luck is lower than most.
public class WheelOfFortuneMinorEffects implements CorruptionEffectProvider {

    private static final int LUCK_FLOOR = -20;
    private static final int DRAIN_PER_SECOND = 5;
    private static final int REGEN_PAUSE_TICKS = 40;

    @Override public String getPathway() { return "wheel_of_fortune"; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        LuckComponent luck = player.getData(ModAttachments.LUCK_COMPONENT);
        if (luck.getLuck() > LUCK_FLOOR) {
            luck.addLuckWithMin(-DRAIN_PER_SECOND, LUCK_FLOOR);
        }
        if (luck.getLuck() <= 0) {
            luck.setRegenPausedUntil(player.level().getGameTime() + REGEN_PAUSE_TICKS);
        }
    }

    @Override
    public void reset(ServerPlayer player) {
        player.getData(ModAttachments.LUCK_COMPONENT).setRegenPausedUntil(0);
    }
}