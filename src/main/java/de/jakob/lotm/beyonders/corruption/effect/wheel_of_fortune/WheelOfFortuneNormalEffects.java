package de.jakob.lotm.beyonders.corruption.effect.wheel_of_fortune;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.CalamityAttractionAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;


public class WheelOfFortuneNormalEffects implements CorruptionEffectProvider {

    private static final int INTERVAL_TICKS = 20 * 300;
    private static final int WARNING_TICKS = 20 * 2;

    @Override public String getPathway() { return "wheel_of_fortune"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        if (!TriggerTimers.interval(player, "wof_calamity", INTERVAL_TICKS)) return;

        ServerLevel level = player.serverLevel();
        double angle = player.getRandom().nextDouble() * Math.PI * 2;
        double distance = 6 + player.getRandom().nextDouble() * 6;
        Vec3 pos = player.position().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        int sequence = BeyonderData.getSequence(player, false, true);

        CalamityAttractionAbility.showLanding(level, player, pos);
        ServerScheduler.scheduleDelayed(WARNING_TICKS, () -> {
            if (!player.isAlive()) return;
            CalamityAttractionAbility.spawnAt(level, pos, sequence, BeyonderData.isGriefingEnabled(player), null);
        }, level);
    }
}