package de.jakob.lotm.util.helper;

import de.jakob.lotm.beyonders.abilities.white_tower.handlers.ReconstructionTracker;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CancelPhotonBlockEffectPacket;
import de.jakob.lotm.network.packets.toClient.CancelPhotonEntityEffectPacket;
import de.jakob.lotm.network.packets.toClient.PlayCancellablePhotonBlockEffectPacket;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.network.packets.toClient.PlayPhotonEntityEffectPacket;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class FxHandler {

    private static final double RANGE = 160;
    public static final int HOLD_TICKS = 40;
    private static final int HOLD_CHECK = 5;

    private FxHandler() {
    }

    public static void play(ServerLevel level, String fx, Vec3 pos, double scale) {
        play(level, fx, pos, scale, null);
    }

    public static void play(ServerLevel level, String fx, Vec3 pos, double scale, Quaternionf rotation) {
        BlockPos blockPos = BlockPos.containing(pos);
        PlayPhotonBlockEffectPacket packet = new PlayPhotonBlockEffectPacket(fx, blockPos,
                pos.x - blockPos.getX() - 0.5, pos.y - blockPos.getY() - 0.5, pos.z - blockPos.getZ() - 0.5,
                scale, rotation, -1, false, true, null);
        PacketHandler.sendToNearbyPlayers(packet, level, pos, RANGE);
        ReconstructionTracker.recordFx(level, pos, packet);
    }

    public static void playBeam(ServerLevel level, String fx, Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from);
        double length = path.length();
        if (length < 0.2) return;
        BlockPos blockPos = BlockPos.containing(from);
        PlayPhotonBlockEffectPacket packet = new PlayPhotonBlockEffectPacket(fx, blockPos,
                from.x - blockPos.getX() - 0.5, from.y - blockPos.getY() - 0.5, from.z - blockPos.getZ() - 0.5,
                1, pointing(path), -1, false, true, new Vec3(1, length, 1));
        PacketHandler.sendToNearbyPlayers(packet, level, from, RANGE);
        ReconstructionTracker.recordFx(level, from, packet);
    }

    /** Rotation that turns an effect authored along +Y towards {@code direction}. */
    public static Quaternionf pointing(Vec3 direction) {
        Vec3 dir = direction.normalize();
        return new Quaternionf().rotationTo(0, 1, 0, (float) dir.x, (float) dir.y, (float) dir.z);
    }

    /** Rotation that turns an effect authored facing +Z (local Y up) along an entity's view. */
    public static Quaternionf facing(Entity entity, float extraYawDegrees) {
        return new Quaternionf()
                .rotateY((float) Math.toRadians(-entity.getYRot()))
                .rotateX((float) Math.toRadians(entity.getXRot()))
                .rotateY((float) Math.toRadians(extraYawDegrees));
    }

    /** Plays an effect for a single player only, e.g. weather close around them. */
    public static void playFor(ServerPlayer player, String fx, Vec3 pos, double scale) {
        BlockPos blockPos = BlockPos.containing(pos);
        PacketHandler.sendToPlayer(player, new PlayPhotonBlockEffectPacket(fx, blockPos,
                pos.x - blockPos.getX() - 0.5, pos.y - blockPos.getY() - 0.5, pos.z - blockPos.getZ() - 0.5,
                scale, null, -1, false, true, null));
    }

    public static void playWideFor(ServerPlayer player, String fx, Vec3 center, double scale) {
        BlockPos anchor = new BlockPos(player.getBlockX(), player.level().getMaxBuildHeight() - 1, player.getBlockZ());
        PacketHandler.sendToPlayer(player, new PlayPhotonBlockEffectPacket(fx, anchor,
                center.x - anchor.getX() - 0.5, center.y - anchor.getY() - 0.5, center.z - anchor.getZ() - 0.5,
                scale, null, -1, false, true, null));
    }

    public static void playWide(ServerLevel level, String fx, Vec3 center, double scale, double reach) {
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(center) <= reach * reach) playWideFor(player, fx, center, scale);
        }
    }

    public static void holdWide(ServerLevel level, String fx, Vec3 center, double scale, double reach, int delay, int duration, BooleanSupplier active) {
        ServerScheduler.scheduleRepeating(delay, HOLD_TICKS, pulses(delay, duration), () -> playWide(level, fx, center, scale, reach), level, active::getAsBoolean);
    }

    public static void holdAtFeet(ServerLevel level, String fx, Entity entity, double scale, int delay, int duration, BooleanSupplier active) {
        UUID[] shown = new UUID[2];
        int[] age = {0};
        boolean[] over = {false};
        ServerScheduler.scheduleRepeating(delay, HOLD_CHECK, pulses(delay, duration) * (HOLD_TICKS / HOLD_CHECK), () -> {
            if (active.getAsBoolean() && !entity.isRemoved() && entity.level() == level) {
                if (age[0]++ % (HOLD_TICKS / HOLD_CHECK) == 0) {
                    shown[0] = shown[1];
                    shown[1] = playAtFeet(level, fx, entity, scale);
                }
            } else {
                over[0] = true;
                cancelOnEntity(level, shown[0]);
                cancelOnEntity(level, shown[1]);
            }
        }, level, () -> !over[0]);
    }

    private static int pulses(int delay, int duration) {
        return Math.max(1, (duration - delay - 20 + HOLD_TICKS - 1) / HOLD_TICKS);
    }

    public static UUID playCancellable(ServerLevel level, String fx, Vec3 pos, double scale) {
        return playCancellable(level, fx, pos, scale, null);
    }

    public static UUID playCancellable(ServerLevel level, String fx, Vec3 pos, double scale, Quaternionf rotation) {
        return playCancellable(level, fx, pos, scale, rotation, false);
    }

    /** Same effect, delivered to every player in the level. Used when the scene sits at a shared center. */
    public static UUID playCancellableInLevel(ServerLevel level, String fx, Vec3 pos, double scale) {
        return playCancellable(level, fx, pos, scale, null, true);
    }

    private static UUID playCancellable(ServerLevel level, String fx, Vec3 pos, double scale, Quaternionf rotation, boolean wholeLevel) {
        UUID id = UUID.randomUUID();
        BlockPos blockPos = BlockPos.containing(pos);
        PlayCancellablePhotonBlockEffectPacket packet = new PlayCancellablePhotonBlockEffectPacket(fx, blockPos,
                pos.x - blockPos.getX() - 0.5, pos.y - blockPos.getY() - 0.5, pos.z - blockPos.getZ() - 0.5,
                scale, rotation, -1, false, true, null, id);
        if (wholeLevel) PacketHandler.sendToAllPlayersInSameLevel(packet, level);
        else PacketHandler.sendToNearbyPlayers(packet, level, pos, RANGE);
        return id;
    }

    /** Um efeito duradouro: quem chega perto depois de ele ter sido criado também passa a vê-lo */
    private record Persistent(ServerLevel level, Vec3 pos, PlayCancellablePhotonBlockEffectPacket packet, Set<UUID> viewers) {}

    private static final Map<UUID, Persistent> PERSISTENT = new HashMap<>();

    /**
     * Como {@link #playCancellable}, mas para efeitos que ficam no mundo por muito tempo: quem estava longe quando ele
     * foi criado recebe o efeito ao chegar perto, e quem se afasta demais deixa de recebê-lo. Precisa de {@link #cancel}.
     */
    public static UUID playPersistent(ServerLevel level, String fx, Vec3 pos, double scale, Quaternionf rotation) {
        UUID id = UUID.randomUUID();
        BlockPos blockPos = BlockPos.containing(pos);
        PlayCancellablePhotonBlockEffectPacket packet = new PlayCancellablePhotonBlockEffectPacket(fx, blockPos,
                pos.x - blockPos.getX() - 0.5, pos.y - blockPos.getY() - 0.5, pos.z - blockPos.getZ() - 0.5,
                scale, rotation, -1, false, true, null, id);
        Persistent persistent = new Persistent(level, pos, packet, new HashSet<>());
        PERSISTENT.put(id, persistent);
        syncViewers(persistent);
        return id;
    }

    private static void syncViewers(Persistent fx) {
        for (ServerPlayer player : fx.level().players()) {
            if (!fx.viewers().contains(player.getUUID()) && player.position().distanceTo(fx.pos()) <= RANGE) {
                PacketHandler.sendToPlayer(player, fx.packet());
                fx.viewers().add(player.getUUID());
            }
        }
        for (UUID viewer : new ArrayList<>(fx.viewers())) {
            ServerPlayer player = fx.level().getServer().getPlayerList().getPlayer(viewer);
            boolean here = player != null && player.level() == fx.level() && player.position().distanceTo(fx.pos()) <= RANGE + 32;
            if (here) continue;
            fx.viewers().remove(viewer);
            if (player != null) PacketHandler.sendToPlayer(player, new CancelPhotonBlockEffectPacket(fx.packet().effectUUID()));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PERSISTENT.isEmpty() || event.getServer().getTickCount() % 20 != 0) return;
        for (Persistent fx : new ArrayList<>(PERSISTENT.values())) syncViewers(fx);
    }

    /** Rotation that turns an effect authored facing +Z towards {@code direction}, staying upright. */
    public static Quaternionf yawTowards(Vec3 direction) {
        return new Quaternionf().rotateY((float) Math.atan2(direction.x, direction.z));
    }

    public static void cancel(ServerLevel level, UUID id) {
        if (id != null) PERSISTENT.remove(id);
        if (id != null) PacketHandler.sendToAllPlayersInSameLevel(new CancelPhotonBlockEffectPacket(id), level);
    }

    public static UUID playOnEntity(ServerLevel level, String fx, Entity entity, double yOffset, double scale) {
        UUID id = UUID.randomUUID();
        PacketHandler.sendToNearbyPlayers(new PlayPhotonEntityEffectPacket(fx, entity.getId(), 0, yOffset, 0, scale,
                null, false, true, id, false), level, entity.position(), RANGE);
        return id;
    }

    private static double eyeToFeet(Entity entity) {
        return -entity.getEyeHeight();
    }

    /** Plays an effect centred on the entity, sized to its height (authored for a 1.8 block tall body). */
    public static UUID playOnBody(ServerLevel level, String fx, Entity entity) {
        return playOnEntity(level, fx, entity, eyeToFeet(entity) + entity.getBbHeight() * 0.5, bodyScale(entity));
    }

    public static UUID playAtFeet(ServerLevel level, String fx, Entity entity) {
        return playAtFeet(level, fx, entity, bodyScale(entity));
    }

    public static UUID playAtFeet(ServerLevel level, String fx, Entity entity, double scale) {
        return playOnEntity(level, fx, entity, eyeToFeet(entity), scale);
    }

    public static void keepAtFeet(ServerLevel level, String fx, Entity entity, double scale) {
        PacketHandler.sendToNearbyPlayers(new PlayPhotonEntityEffectPacket(fx, entity.getId(), 0, eyeToFeet(entity), 0, scale,
                null, false, false, UUID.randomUUID(), false), level, entity.position(), RANGE);
    }

    public static UUID playAtHead(ServerLevel level, String fx, Entity entity) {
        return playOnEntity(level, fx, entity, 0, bodyScale(entity));
    }

    public static void playAtFeetFor(ServerPlayer viewer, String fx, Entity entity) {
        PacketHandler.sendToPlayer(viewer, new PlayPhotonEntityEffectPacket(fx, entity.getId(), 0, eyeToFeet(entity), 0,
                bodyScale(entity), null, false, true, UUID.randomUUID(), false));
    }

    public static UUID playAtHeadFor(ServerPlayer viewer, String fx, Entity entity) {
        UUID id = UUID.randomUUID();
        PacketHandler.sendToPlayer(viewer, new PlayPhotonEntityEffectPacket(fx, entity.getId(), 0, 0, 0,
                bodyScale(entity), null, false, true, id, false));
        return id;
    }

    public static void cancelFor(ServerPlayer viewer, UUID id) {
        if (id != null) PacketHandler.sendToPlayer(viewer, new de.jakob.lotm.network.packets.toClient.CancelPhotonEntityEffectPacket(id));
    }

    public static void playAlong(ServerLevel level, String fx, java.util.List<Vec3> points, double ticksPerPoint) {
        for (int i = 0; i < points.size(); i++) {
            Vec3 point = points.get(i);
            int delay = (int) Math.round(i * ticksPerPoint);
            if (delay == 0) play(level, fx, point, 1);
            else de.jakob.lotm.util.scheduling.ServerScheduler.scheduleDelayed(delay, () -> play(level, fx, point, 1), level);
        }
    }

    public static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
    }

    public static double bodyScale(Entity entity) {
        return Math.max(0.6, entity.getBbHeight() / 1.8);
    }

    public static void cancelOnEntity(ServerLevel level, UUID id) {
        if (id != null) PacketHandler.sendToAllPlayersInSameLevel(new CancelPhotonEntityEffectPacket(id), level);
    }
}
