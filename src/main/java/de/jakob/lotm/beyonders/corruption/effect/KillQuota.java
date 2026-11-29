package de.jakob.lotm.beyonders.corruption.effect;

import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public final class KillQuota {
    private static final Map<String, Long> LAST_KILL = new ConcurrentHashMap<>();
    private KillQuota() {}

    private static String key(UUID id, String name) { return id + ":" + name; }

    public static void startIfAbsent(ServerPlayer player, String name) {
        LAST_KILL.putIfAbsent(key(player.getUUID(), name), player.level().getGameTime());
    }
    public static void record(ServerPlayer player, String name) {
        LAST_KILL.put(key(player.getUUID(), name), player.level().getGameTime());
    }
    public static boolean overdue(ServerPlayer player, String name, long intervalTicks) {
        Long last = LAST_KILL.get(key(player.getUUID(), name));
        return last != null && player.level().getGameTime() - last >= intervalTicks;
    }
    public static void clear(UUID id, String name) { LAST_KILL.remove(key(id, name)); }
}