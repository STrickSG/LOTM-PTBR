package de.jakob.lotm.util.helper;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CancelPhotonBlockEffectPacket;
import de.jakob.lotm.network.packets.toClient.CancelPhotonEntityEffectPacket;
import de.jakob.lotm.network.packets.toClient.PlayCancellablePhotonBlockEffectPacket;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.network.packets.toClient.PlayPhotonEntityEffectPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.UUID;

public final class FxHandler {

    private static final double RANGE = 160;

    private FxHandler() {
    }

    public static void play(ServerLevel level, String fx, Vec3 pos, double scale) {
        play(level, fx, pos, scale, null);
    }

    public static void play(ServerLevel level, String fx, Vec3 pos, double scale, Quaternionf rotation) {
        BlockPos blockPos = BlockPos.containing(pos);
        PacketHandler.sendToNearbyPlayers(new PlayPhotonBlockEffectPacket(fx, blockPos,
                pos.x - blockPos.getX() - 0.5, pos.y - blockPos.getY() - 0.5, pos.z - blockPos.getZ() - 0.5,
                scale, rotation, -1, false, true, null), level, pos, RANGE);
    }

    public static void playBeam(ServerLevel level, String fx, Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from);
        double length = path.length();
        if (length < 0.2) return;
        BlockPos blockPos = BlockPos.containing(from);
        PacketHandler.sendToNearbyPlayers(new PlayPhotonBlockEffectPacket(fx, blockPos,
                from.x - blockPos.getX() - 0.5, from.y - blockPos.getY() - 0.5, from.z - blockPos.getZ() - 0.5,
                1, pointing(path), -1, false, true, new Vec3(1, length, 1)), level, from, RANGE);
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

    /** Rotation that turns an effect authored facing +Z towards {@code direction}, staying upright. */
    public static Quaternionf yawTowards(Vec3 direction) {
        return new Quaternionf().rotateY((float) Math.atan2(direction.x, direction.z));
    }

    public static void cancel(ServerLevel level, UUID id) {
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
