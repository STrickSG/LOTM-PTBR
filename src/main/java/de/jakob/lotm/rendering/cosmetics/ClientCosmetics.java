package de.jakob.lotm.rendering.cosmetics;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientCosmetics {

    private static final Map<UUID, List<String>> SHOWN = new ConcurrentHashMap<>();

    private ClientCosmetics() {
    }

    public static void set(UUID player, List<String> ids) {
        if (ids.isEmpty()) SHOWN.remove(player);
        else SHOWN.put(player, List.copyOf(ids));
    }

    public static List<String> get(UUID player) {
        return SHOWN.getOrDefault(player, List.of());
    }

    public static void clear() {
        SHOWN.clear();
    }
}
