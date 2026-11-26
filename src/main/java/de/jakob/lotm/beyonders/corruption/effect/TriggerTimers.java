package de.jakob.lotm.beyonders.corruption.effect;

import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TriggerTimers {

    private static final Map<String, Long> nextEligible = new ConcurrentHashMap<>();
    private TriggerTimers() {}

    private static String key(ServerPlayer player, String name) {
        return player.getUUID() + ":" + name;
    }

    public static boolean roll(ServerPlayer player, String name, int cooldownTicks, float chancePerTick) {
        if (!cooldownOver(player, name, cooldownTicks, true)) return false;
        if (player.getRandom().nextFloat() >= chancePerTick) return false;
        restart(player, name, cooldownTicks);
        return true;
    }

    public static boolean ready(ServerPlayer player, String name) {
        Long next = nextEligible.get(key(player, name));
        return next == null || player.level().getGameTime() >= next;
    }

    public static boolean rollReady(ServerPlayer player, String name, int cooldownTicks, float chancePerTick) {
        if (!ready(player, name)) return false;
        if (player.getRandom().nextFloat() >= chancePerTick) return false;
        restart(player, name, cooldownTicks);
        return true;
    }

    public static boolean trigger(ServerPlayer player, String name, int cooldownTicks) {
        if (!cooldownOver(player, name, cooldownTicks, false)) return false;
        restart(player, name, cooldownTicks);
        return true;
    }

    private static boolean cooldownOver(ServerPlayer player, String name, int cooldownTicks, boolean startIfAbsent) {
        Long next = nextEligible.get(key(player, name));
        if (next == null) {
            if (startIfAbsent) restart(player, name, cooldownTicks);
            return !startIfAbsent;
        }
        return player.level().getGameTime() >= next;
    }

    private static void restart(ServerPlayer player, String name, int cooldownTicks) {
        nextEligible.put(key(player, name), player.level().getGameTime() + cooldownTicks);
    }

    public static void forget(UUID playerId) {
        String prefix = playerId + ":";
        nextEligible.keySet().removeIf(k -> k.startsWith(prefix));
    }

    public static void forget(UUID playerId, String namePrefix) {
        String prefix = playerId + ":" + namePrefix;
        nextEligible.keySet().removeIf(k -> k.startsWith(prefix));
    }

    public static void clear() {
        nextEligible.clear();
    }
}