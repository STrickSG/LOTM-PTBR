package de.jakob.lotm.beyonders.corruption.effect.darkness;

import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import net.minecraft.server.level.ServerPlayer;


public class DarknessMajorEffects implements CorruptionEffectProvider {
    private static final String TIMER = "darkness_concealed";
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final int CONCEALED_TICKS = 20 * 120;
    private static final float CHANCE_PER_TICK = 0.0062f;

    @Override public String getPathway() { return "darkness"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, CHANCE_PER_TICK)) {
            ConcealmentAbility.concealByCorruption(player, CONCEALED_TICKS);
        }
    }
    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        ConcealmentAbility.endCorruptionConcealment(player);
    }
}
