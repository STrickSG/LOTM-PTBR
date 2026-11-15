package de.jakob.lotm.beyonders.corruption.effect.hanged_man;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.BodyDistortion;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import net.minecraft.server.level.ServerPlayer;


public class HangedManMajorEffects implements CorruptionEffectProvider {

    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final int DURATION_TICKS = 20 * 300;
    private static final float CHANCE_PER_TICK = 0.0062f;

    @Override public String getPathway() { return "hanged_man"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { BodyDistortion.tick(player); }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (BodyDistortion.isActive(player)) return;
        if (TriggerTimers.roll(player, "hanged_man_mutation", COOLDOWN_TICKS, CHANCE_PER_TICK)) {
            BodyDistortion.start(player, DURATION_TICKS, false);
        }
    }
}