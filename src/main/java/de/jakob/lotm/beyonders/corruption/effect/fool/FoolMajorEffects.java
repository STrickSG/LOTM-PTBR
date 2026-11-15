package de.jakob.lotm.beyonders.corruption.effect.fool;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncControlsInversionPacket;
import net.minecraft.server.level.ServerPlayer;


public class FoolMajorEffects implements CorruptionEffectProvider {

    private static final int COOLDOWN_TICKS = 20 * 300;
    private static final int DURATION_TICKS = 20 * 150;
    private static final float CHANCE_PER_TICK = 0.0062f;

    @Override public String getPathway() { return "fool"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (TriggerTimers.roll(player, "fool_historical_eyes", COOLDOWN_TICKS, CHANCE_PER_TICK)) {
            PacketHandler.sendToPlayer(player, new SyncControlsInversionPacket(DURATION_TICKS));
        }
    }
}