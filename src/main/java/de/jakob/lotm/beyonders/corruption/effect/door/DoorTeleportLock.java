package de.jakob.lotm.beyonders.corruption.effect.door;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class DoorTeleportLock {
    private static final Map<UUID, Long> until = new ConcurrentHashMap<>();
    private DoorTeleportLock() {}

    public static void lock(ServerPlayer player, int ticks) {
        until.put(player.getUUID(), player.level().getGameTime() + ticks);
    }

    public static boolean isLocked(ServerPlayer player) {
        Long u = until.get(player.getUUID());
        if (u == null) return false;
        if (player.level().getGameTime() >= u) { until.remove(player.getUUID()); return false; }
        return true;
    }

    public static void clear(UUID id) { until.remove(id); }

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && isLocked(p)) event.setCanceled(true);
    }
}
