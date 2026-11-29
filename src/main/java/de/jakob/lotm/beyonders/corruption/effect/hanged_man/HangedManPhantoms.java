package de.jakob.lotm.beyonders.corruption.effect.hanged_man;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.util.mixin.EntityAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public final class HangedManPhantoms {

    private static final int COUNT = 3;
    private static final double MIN_SPAWN = 20, MAX_SPAWN = 62;
    private static final double CORNERED_DISTANCE = 1.5;
    private static final double LOOK_RANGE = 64.0;
    private static final double LOOK_FORGIVENESS = 0.35;
    private static final double APPROACH_SPEED = 0.10;
    private static final int UPDATE_INTERVAL = 2;
    private static final int REPLAN_TICKS = 6;
    private static final int RESPAWN_DELAY = 300;
    private static final int LIFETIME_TICKS = 20 * 90;
    private static final double[] BODY_SAMPLES = {0.3, 1.0, 1.7};
    private static final byte FLAGS_INVISIBLE_GLOWING = 0x20 | 0x40;
    private static final int FLEE_DURATION_TICKS = 50; // 2.5 seconds
    private static final int FLEE_REPLAN_TICKS = 3;
    private static final double FLEE_SPEED = 0.55;
    private static final double FLEE_DISTANCE = 5.0;

    private static final class Phantom {
        Entity ghost;
        int id;
        Vec3 pos;
        Vec3 target;
        int replanIn;
        boolean wasFleeing;
        int age;
        int fleeTicks;
    }

    private static final class State {
        final List<Phantom> phantoms = new ArrayList<>();
        long nextSpawnAt;
        ResourceKey<Level> dimension;
    }

    private static final Map<UUID, State> states = new ConcurrentHashMap<>();

    private HangedManPhantoms() {}
    public static boolean hidesAllyOutlines(LivingEntity viewer) {
        return CorruptionEffects.has(viewer, "hanged_man");
    }

    //tick
    public static void tick(ServerPlayer viewer) {
        if (!CorruptionEffects.has(viewer, "hanged_man") || viewer.isDeadOrDying()) {
            clear(viewer);
            return;
        }
        if (viewer.tickCount % UPDATE_INTERVAL != 0) return;
        ServerLevel level = viewer.serverLevel();
        State state = states.computeIfAbsent(viewer.getUUID(), id -> new State());
        if (state.dimension != null && state.dimension != level.dimension()) clear(viewer);
        state = states.computeIfAbsent(viewer.getUUID(), id -> new State());
        state.dimension = level.dimension();
        long now = level.getGameTime();
        RandomSource random = level.random;
        Vec3 eye = viewer.getEyePosition();
        for (Iterator<Phantom> it = state.phantoms.iterator(); it.hasNext(); ) {
            Phantom p = it.next();
            p.age += UPDATE_INTERVAL;
            double distance = horizontalDistance(p.pos, viewer.position());
            if (isLookedAt(level, viewer, p) || distance <= CORNERED_DISTANCE || p.age > LIFETIME_TICKS) {
                viewer.connection.send(new ClientboundRemoveEntitiesPacket(p.id));
                it.remove();
                state.nextSpawnAt = now + RESPAWN_DELAY;
                continue;
            }
            if (distance <= FLEE_DISTANCE) p.fleeTicks = FLEE_DURATION_TICKS;
            else if (p.fleeTicks > 0) p.fleeTicks = Math.max(0, p.fleeTicks - UPDATE_INTERVAL);
            boolean fleeing = p.fleeTicks > 0;
            boolean hidden = isHidden(level, viewer, eye, p.pos);
            // a change of mood, or an old plan running out, means a new plan
            if (fleeing != p.wasFleeing || --p.replanIn <= 0 || p.target == null && !hidden) {
                p.target = plan(level, viewer, p, fleeing, hidden, random);
                p.replanIn = fleeing ? FLEE_REPLAN_TICKS : REPLAN_TICKS;
                p.wasFleeing = fleeing;
            }
            Vec3 moveDirection = Vec3.ZERO;
            if (p.target != null) {
                Vec3 toTarget = new Vec3(p.target.x - p.pos.x, 0, p.target.z - p.pos.z);
                double step = (fleeing ? FLEE_SPEED : APPROACH_SPEED) * UPDATE_INTERVAL;
                if (toTarget.length() <= step) {
                    moveDirection = toTarget;
                    p.target = null;
                    p.replanIn = 0;
                }
                else moveDirection = toTarget.normalize().scale(step);
                if (moveDirection.lengthSqr() > 1.0E-6) {
                    Vec3 next = groundNear(level, p.ghost, p.pos.x + moveDirection.x, p.pos.y, p.pos.z + moveDirection.z);
                    if (next != null) p.pos = next;
                    else {
                        p.ghost.setPos(p.pos);
                        p.target = null;
                        p.replanIn = 0;
                        moveDirection = Vec3.ZERO;
                    }
                }
            }
            p.ghost.setPos(p.pos);
            boolean nowHidden = isHidden(level, viewer, eye, p.pos);
            if (nowHidden || moveDirection.lengthSqr() < 1.0E-6) faceViewer(p, eye);
            else faceDirection(p, moveDirection);
            viewer.connection.send(new ClientboundTeleportEntityPacket(p.ghost));
            viewer.connection.send(new ClientboundRotateHeadPacket(p.ghost, (byte) Mth.floor(p.ghost.getYRot() * 256.0f / 360.0f)));
        }
        if (state.phantoms.size() < COUNT && now >= state.nextSpawnAt) {
            spawn(viewer, level, state, random, eye);
            state.nextSpawnAt = now + 20;
        }
    }
    //planning
    private static Vec3 plan(ServerLevel level, ServerPlayer viewer, Phantom p, boolean fleeing, boolean hidden, RandomSource random) {
        Vec3 eye = viewer.getEyePosition();
        Vec3 viewerPos = viewer.position();
        double currentDistance = horizontalDistance(p.pos, viewerPos);

        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;
        for (int ring = 1; ring <= 3; ring++) {
            double radius = ring * 3.0;
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 8.0;
                Vec3 spot = groundNear(level, p.ghost, p.pos.x + Math.cos(angle) * radius, p.pos.y, p.pos.z + Math.sin(angle) * radius);
                if (spot == null || !isHidden(level, viewer, eye, spot)) continue;
                double spotDistance = horizontalDistance(spot, viewerPos);
                double score;
                if (fleeing) {
                    if (spotDistance < currentDistance + 0.5) continue;
                    score = -spotDistance + 0.2 * radius;
                }
                else if (hidden) {
                    if (spotDistance > currentDistance - 0.5) continue;
                    score = spotDistance + 0.3 * radius;
                }
                else score = radius + 0.5 * spotDistance;
                if (score < bestScore) {
                    bestScore = score;
                    best = spot;
                }
            }
        }
        p.ghost.setPos(p.pos);
        if (best != null) return best;
        if (hidden && !fleeing) return null;
        if (fleeing) {
            Vec3 away = horizontal(p.pos.subtract(viewerPos));
            return away == Vec3.ZERO ? null : groundNear(level, p.ghost, p.pos.x + away.x * 6, p.pos.y, p.pos.z + away.z * 6);
        }
        double angle = random.nextDouble() * Math.PI * 2;
        return groundNear(level, p.ghost, p.pos.x + Math.cos(angle) * 5, p.pos.y, p.pos.z + Math.sin(angle) * 5);
    }
    private static boolean isHidden(ServerLevel level, ServerPlayer viewer, Vec3 eye, Vec3 position) {
        for (double height : BODY_SAMPLES) {
            Vec3 point = position.add(0, height, 0);
            HitResult hit = level.clip(new ClipContext(eye, point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer));
            if (hit.getType() == HitResult.Type.MISS) return false;
        }
        return true;
    }
    private static boolean isLookedAt(ServerLevel level, ServerPlayer viewer, Phantom p) {
        Vec3 eye = viewer.getEyePosition();
        Vec3 lookEnd = eye.add(viewer.getLookAngle().scale(LOOK_RANGE));
        AABB box = p.ghost.getBoundingBox().inflate(LOOK_FORGIVENESS);
        var phantomHit = box.clip(eye, lookEnd);
        if (phantomHit.isEmpty()) return false;
        Vec3 hitPosition = phantomHit.get();
        HitResult blockHit = level.clip(new ClipContext(eye, hitPosition, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer));
        return blockHit.getType() == HitResult.Type.MISS;
    }
    //spawn / clear
    private static void spawn(ServerPlayer viewer, ServerLevel level, State state, RandomSource random, Vec3 eye) {
        Entity ghost = PHANTOM_TYPE.create(level);
        if (ghost == null) return;
        Vec3 pos = null;
        for (int attempt = 0; attempt < 40; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = MIN_SPAWN + random.nextDouble() * (MAX_SPAWN - MIN_SPAWN);
            Vec3 candidate = findGroundPosition(level, ghost, viewer.getX() + Math.cos(angle) * distance, viewer.getZ() + Math.sin(angle) * distance);
            if (candidate == null) continue;
            if (!isHidden(level, viewer, eye, candidate)) continue;
            if (isInPlayerPOV(viewer, candidate)) continue;
            pos = candidate;
            break;
        }
        if (pos == null) return;
        ghost.setPos(pos);
        Phantom p = new Phantom();
        p.ghost = ghost;
        p.id = ghost.getId();
        p.pos = pos;
        viewer.connection.send(new ClientboundAddEntityPacket(p.id, ghost.getUUID(), pos.x, pos.y, pos.z, 0f, 0f, PHANTOM_TYPE, 0, Vec3.ZERO, 0));
        viewer.connection.send(new ClientboundSetEntityDataPacket(p.id, List.of(SynchedEntityData.DataValue.create(EntityAccessor.getSharedFlagsId(), FLAGS_INVISIBLE_GLOWING))));
        state.phantoms.add(p);
    }
    public static void clear(ServerPlayer viewer) {
        State state = states.remove(viewer.getUUID());
        if (state == null || state.phantoms.isEmpty()) return;
        int[] ids = state.phantoms.stream().mapToInt(p -> p.id).toArray();
        viewer.connection.send(new ClientboundRemoveEntitiesPacket(ids));
    }
    public static void forget(UUID playerId) {
        states.remove(playerId);
    }
    //ground
    @javax.annotation.Nullable
    private static Vec3 findGroundPosition(ServerLevel level, Entity entity, double x, double z) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        BlockPos column = new BlockPos(blockX, 0, blockZ);
        if (!level.hasChunkAt(column)) return null;
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
        BlockPos ground = new BlockPos(blockX, groundY - 1, blockZ);
        if (!level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) return null;
        if (!level.getFluidState(ground.above()).isEmpty()) return null;
        Vec3 candidate = new Vec3(x, groundY, z);
        entity.setPos(candidate);
        if (!level.noCollision(entity)) return null;
        return candidate;
    }
    @javax.annotation.Nullable
    private static Vec3 groundNear(ServerLevel level, Entity entity, double x, double y, double z) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        for (int dy : new int[]{0, 1, -1}) {
            BlockPos feet = new BlockPos(blockX, Mth.floor(y) + dy, blockZ);
            if (!level.hasChunkAt(feet)) return null;
            BlockPos below = feet.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) continue;
            if (!level.getFluidState(feet).isEmpty()) continue;
            Vec3 candidate = new Vec3(x, feet.getY(), z);
            entity.setPos(candidate);
            if (level.noCollision(entity)) return candidate;
        }
        return null;
    }
    //facing
    private static void faceViewer(Phantom p, Vec3 viewerEye) {
        Vec3 delta = viewerEye.subtract(p.pos.add(0, 1.6, 0));
        double flat = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Mth.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90f;
        float pitch = (float) -(Mth.atan2(delta.y, flat) * (180.0 / Math.PI));
        p.ghost.setYRot(yaw);
        p.ghost.setXRot(pitch);
        p.ghost.setYHeadRot(yaw);
    }
    private static boolean isInPlayerPOV(ServerPlayer viewer, Vec3 position) {
        Vec3 eye = viewer.getEyePosition();
        Vec3 direction = viewer.getLookAngle().normalize();
        Vec3 toTarget = position.add(0, 1.0, 0).subtract(eye).normalize();
        return direction.dot(toTarget) > Math.cos(Math.toRadians(55));
    }
    private static void faceDirection(Phantom p, Vec3 direction) {
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * (180.0 / Math.PI)) - 90f;
        p.ghost.setYRot(yaw);
        p.ghost.setXRot(0f);
        p.ghost.setYHeadRot(yaw);
    }
    private static double horizontalDistance(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }
    private static Vec3 horizontal(Vec3 v) {
        Vec3 flat = new Vec3(v.x, 0, v.z);
        return flat.lengthSqr() < 1.0E-6 ? Vec3.ZERO : flat.normalize();
    }
    private static final EntityType<?> PHANTOM_TYPE = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "beyonder_npc"));
}