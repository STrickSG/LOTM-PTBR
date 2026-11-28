package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.DemonessStatusPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class DemonessStatus {

    public enum Kind {
        BLACK_FLAME, FROST_SEAL, PETRIFY, UNRAVEL, CHAOS_BARRIER, FUSE, DEAF, MIRROR_GLASS, DESTABILIZED;

        public static Kind byId(int id) {
            Kind[] values = values();
            return id >= 0 && id < values.length ? values[id] : BLACK_FLAME;
        }
    }

    private record State(int amount, long until) {
    }

    private static final Map<UUID, EnumMap<Kind, State>> ACTIVE = new ConcurrentHashMap<>();

    private DemonessStatus() {
    }

    public static void set(LivingEntity entity, Kind kind, int ticks, int amount) {
        if (entity.level().isClientSide) return;
        long now = entity.level().getGameTime();
        if (ticks <= 0) {
            EnumMap<Kind, State> states = ACTIVE.get(entity.getUUID());
            if (states == null || states.remove(kind) == null) return;
            if (states.isEmpty()) ACTIVE.remove(entity.getUUID());
        } else {
            ACTIVE.computeIfAbsent(entity.getUUID(), k -> new EnumMap<>(Kind.class)).put(kind, new State(amount, now + ticks));
        }
        PacketHandler.sendToTrackingAndSelf(entity, new DemonessStatusPacket(entity.getId(), kind.ordinal(), Math.max(0, ticks), amount));
    }

    public static void clear(LivingEntity entity, Kind kind) {
        set(entity, kind, 0, 0);
    }

    public static void sendSelf(ServerPlayer player, Kind kind, int ticks, int amount) {
        PacketHandler.sendToPlayer(player, new DemonessStatusPacket(player.getId(), kind.ordinal(), Math.max(0, ticks), amount));
    }

    public static void sendTo(ServerPlayer viewer, LivingEntity target, Kind kind, int ticks, int amount) {
        PacketHandler.sendToPlayer(viewer, new DemonessStatusPacket(target.getId(), kind.ordinal(), Math.max(0, ticks), amount));
    }

    public static boolean has(LivingEntity entity, Kind kind) {
        EnumMap<Kind, State> states = ACTIVE.get(entity.getUUID());
        if (states == null) return false;
        State state = states.get(kind);
        return state != null && state.until > entity.level().getGameTime();
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        EnumMap<Kind, State> states = ACTIVE.get(target.getUUID());
        if (states == null || !(event.getEntity() instanceof ServerPlayer player)) return;
        long now = target.level().getGameTime();
        states.forEach((kind, state) -> {
            if (state.until > now) PacketHandler.sendToPlayer(player,
                    new DemonessStatusPacket(target.getId(), kind.ordinal(), (int) (state.until - now), state.amount));
        });
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 100 != 0) return;
        long now = event.getServer().overworld().getGameTime();
        ACTIVE.values().forEach(states -> states.values().removeIf(state -> state.until < now - 200));
        ACTIVE.values().removeIf(EnumMap::isEmpty);
    }
}
