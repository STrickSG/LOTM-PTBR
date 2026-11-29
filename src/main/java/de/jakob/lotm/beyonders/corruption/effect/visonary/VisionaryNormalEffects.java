package de.jakob.lotm.beyonders.corruption.effect.visonary;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncControlsInversionPacket;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VisionaryNormalEffects implements CorruptionEffectProvider {
    private static final int INVERT_TICKS = 60;
    private static final Map<UUID, Long> nextInversion = new ConcurrentHashMap<>();
    @Override public String getPathway() { return "visionary"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public float sanityDamageBonus(ServerPlayer player, CorruptionTier tier) { return 0.25f; }
    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        long now = player.level().getGameTime();
        Long next = nextInversion.get(player.getUUID());
        if (next == null) {
            nextInversion.put(player.getUUID(), now + interval(player));
            return;
        }
        if (now < next) return;
        nextInversion.put(player.getUUID(), now + interval(player));
        PacketHandler.sendToPlayer(player, new SyncControlsInversionPacket(INVERT_TICKS));
    }
    private static long interval(ServerPlayer player) {return (180L + player.getRandom().nextInt(121)) * 20L;}
}