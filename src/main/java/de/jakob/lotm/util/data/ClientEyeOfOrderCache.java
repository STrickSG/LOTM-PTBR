package de.jakob.lotm.util.data;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ClientEyeOfOrderCache {

    private static final long TIMEOUT_TICKS = 40;
    private static final Map<Integer, Integer> COLORS = new HashMap<>();
    private static long lastUpdate;

    private ClientEyeOfOrderCache() {
    }

    public static void update(List<Integer> ids, List<Integer> colors) {
        COLORS.clear();
        for (int i = 0; i < ids.size() && i < colors.size(); i++) COLORS.put(ids.get(i), colors.get(i));
        Minecraft mc = Minecraft.getInstance();
        lastUpdate = mc.level != null ? mc.level.getGameTime() : 0;
    }

    public static Integer colorFor(Entity entity) {
        if (COLORS.isEmpty()) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.getGameTime() - lastUpdate > TIMEOUT_TICKS) {
            COLORS.clear();
            return null;
        }
        return COLORS.get(entity.getId());
    }

    public static void clear() {
        COLORS.clear();
    }
}
