package de.jakob.lotm.beyonders.corruption.effect.visonary;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import net.minecraft.server.level.ServerPlayer;


public class VisionaryMajorEffects implements CorruptionEffectProvider {

    private static final int COOLDOWN_TICKS = 20 * 300;
    private static final float CHANCE_PER_TICK = 0.0062f;

    @Override public String getPathway() { return "visionary"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (TriggerTimers.roll(player, "visionary_hallucination", COOLDOWN_TICKS, CHANCE_PER_TICK)) {
            VisionaryHallucinations.spawn(player);
        }
    }
}