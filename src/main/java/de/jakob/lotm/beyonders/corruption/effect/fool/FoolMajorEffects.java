package de.jakob.lotm.beyonders.corruption.effect.fool;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import net.minecraft.server.level.ServerPlayer;

import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;


public class FoolMajorEffects implements CorruptionEffectProvider {
    private static final int DELAY_TICKS = 20;
    private record Pending(long runAt, Runnable action) {}
    private static final Map<UUID, Deque<Pending>> QUEUES = new ConcurrentHashMap<>();
    private static final Set<UUID> REPLAYING = ConcurrentHashMap.newKeySet();
    @Override public String getPathway() { return "fool"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
    public static boolean delay(ServerPlayer player, Runnable action) {
        UUID id = player.getUUID();
        if (REPLAYING.contains(id)) return false;
        if (!CorruptionEffects.hasAtLeast(player, "fool", CorruptionTier.MAJOR)) return false;
        QUEUES.computeIfAbsent(id, k -> new ConcurrentLinkedDeque<>()).add(new Pending(player.level().getGameTime() + DELAY_TICKS, action));
        return true;
    }
    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        Deque<Pending> queue = QUEUES.get(player.getUUID());
        if (queue == null || queue.isEmpty()) return;
        long now = player.level().getGameTime();
        REPLAYING.add(player.getUUID());
        try {
            Pending next;
            while ((next = queue.peekFirst()) != null && next.runAt() <= now) {
                queue.pollFirst();
                if (player.isAlive()) next.action().run();
            }
        }
        finally {
            REPLAYING.remove(player.getUUID());
        }
    }
    @Override
    public void reset(ServerPlayer player) {
        QUEUES.remove(player.getUUID());
        REPLAYING.remove(player.getUUID());
    }
}
