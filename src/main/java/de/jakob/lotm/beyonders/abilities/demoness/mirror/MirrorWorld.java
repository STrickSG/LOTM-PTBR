package de.jakob.lotm.beyonders.abilities.demoness.mirror;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.handlers.GlassScanJob;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MirrorWorld {

    public static final int CELL = 64;
    public static final int ROOM_Y = 100;
    private static final int BLOCKS_PER_TICK = 4000;
    private static final int TUNNEL_REACH = 4;
    private static final int TUNNEL_LINKS = 2;
    private static final int MAZE_ORIGIN = -1_000_000;
    private static final String TRAP_KEY = "lotm_mirror_trap";

    private static final Deque<Job> JOBS = new ArrayDeque<>();
    private static final Set<Integer> QUEUED = new HashSet<>();
    private static final Map<Integer, List<Consumer<MirrorRoom>>> WAITING = new HashMap<>();
    private static final Map<UUID, Trap> TRAPS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> GATE_COOLDOWN = EntityCleanup.track(new ConcurrentHashMap<>());
    private static final Map<UUID, Long> EXPLORE_COOLDOWN = new ConcurrentHashMap<>();

    private MirrorWorld() {
    }

    @Nullable
    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(ModDimensions.MIRROR_WORLD_DIMENSION_KEY);
    }

    public static boolean isMirrorWorld(Level level) {
        return level.dimension().equals(ModDimensions.MIRROR_WORLD_DIMENSION_KEY);
    }

    private static double scale(ResourceKey<Level> dimension) {
        return dimension.equals(Level.NETHER) ? 0.5 : 4.0;
    }

    public static int realCellX(ResourceKey<Level> dimension, BlockPos pos) {
        return Mth.floor(pos.getX() / scale(dimension) / CELL);
    }

    public static int realCellZ(ResourceKey<Level> dimension, BlockPos pos) {
        return Mth.floor(pos.getZ() / scale(dimension) / CELL);
    }

    public static boolean canReadGates(LivingEntity entity) {
        String pathway = BeyonderData.getPathway(entity);
        return BeyonderData.isBeyonder(entity) && ("demoness".equals(pathway) || "door".equals(pathway));
    }

    private static MirrorWorldData data(MinecraftServer server) {
        return MirrorWorldData.get(server);
    }

    public static MirrorRoom roomForMirror(ServerLevel real, BlockPos mirror) {
        MirrorWorldData data = data(real.getServer());
        int rx = realCellX(real.dimension(), mirror), rz = realCellZ(real.dimension(), mirror);
        MirrorRoom room = data.forRealCell(real.dimension(), rx, rz);
        if (room != null) {
            int before = room.mirrors.size();
            room.addMirror(mirror);
            if (room.mirrors.size() != before) {
                room.virtual = false;
                data.setDirty();
            }
            if (!room.built) queueBuild(real, room);
            return room;
        }
        return allocate(real, mirror, false);
    }

    public static MirrorRoom virtualRoom(ServerLevel real, BlockPos point) {
        MirrorWorldData data = data(real.getServer());
        for (MirrorRoom room : data.rooms()) {
            if (room.dimension.equals(real.dimension()) && room.anchor.distSqr(point) <= 12 * 12) {
                if (!room.built) queueBuild(real, room);
                return room;
            }
        }
        return allocate(real, point, true);
    }

    private static MirrorRoom allocate(ServerLevel real, BlockPos anchor, boolean virtual) {
        MirrorWorldData data = data(real.getServer());
        int cx = realCellX(real.dimension(), anchor), cz = realCellZ(real.dimension(), anchor);
        int[] cell = freeCell(data, cx, cz);
        BlockPos origin = new BlockPos(cell[0] * CELL + CELL / 2, ROOM_Y, cell[1] * CELL + CELL / 2);
        MirrorRoom room = data.create(real.dimension(), anchor, virtual, cell[0], cell[1], origin);
        queueBuild(real, room);
        return room;
    }

    private static int[] freeCell(MirrorWorldData data, int cx, int cz) {
        if (!data.cellTaken(cx, cz)) return new int[]{cx, cz};
        for (int ring = 1; ring < 64; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    if (!data.cellTaken(cx + dx, cz + dz)) return new int[]{cx + dx, cz + dz};
                }
            }
        }
        return new int[]{cx + 64, cz};
    }

    @Nullable
    public static MirrorRoom roomAt(MinecraftServer server, BlockPos mirrorWorldPos) {
        int cx = Math.floorDiv(mirrorWorldPos.getX(), CELL), cz = Math.floorDiv(mirrorWorldPos.getZ(), CELL);
        MirrorRoom room = data(server).atCell(cx, cz);
        return room != null && room.contains(mirrorWorldPos, 6) ? room : null;
    }

    @Nullable
    public static MirrorRoom nearestRoom(MinecraftServer server, BlockPos mirrorWorldPos) {
        return data(server).rooms().stream().filter(r -> r.built)
                .min(Comparator.comparingDouble(r -> r.origin.distSqr(mirrorWorldPos))).orElse(null);
    }

    public static void whenBuilt(MinecraftServer server, MirrorRoom room, Consumer<MirrorRoom> then) {
        if (room.built) {
            then.accept(room);
            return;
        }
        WAITING.computeIfAbsent(room.id, k -> new ArrayList<>()).add(then);
        ServerLevel real = server.getLevel(room.dimension);
        if (real != null) queueBuild(real, room);
    }

    public static void enter(LivingEntity entity, MirrorRoom room, @Nullable BlockPos mirror) {
        MinecraftServer server = entity.getServer();
        if (server == null) return;
        ServerLevel mirrorLevel = level(server);
        if (mirrorLevel == null) return;
        if (entity.level() instanceof ServerLevel from) {
            from.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 0.6f);
            from.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getY() + 1, entity.getZ(), 30, 0.3, 0.6, 0.3, 0.05);
        }
        whenBuilt(server, room, built -> {
            if (!entity.isAlive()) return;
            BlockPos through = mirror == null ? built.anchor : mirror;
            Vec3 spot = standNear(mirrorLevel, built.toRoom(through), built.origin);
            teleport(entity, mirrorLevel, spot, -entity.getYRot());
            mirrorLevel.playSound(null, BlockPos.containing(spot), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8f, 1.6f);
            mirrorLevel.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + 1, spot.z, 20, 0.4, 0.6, 0.4, 0.02);
        });
    }

    public static boolean exit(LivingEntity entity, MirrorRoom room, BlockPos realMirror) {
        MinecraftServer server = entity.getServer();
        if (server == null) return false;
        ServerLevel real = server.getLevel(room.dimension);
        if (real == null) return false;
        BlockPos mirror = realMirror;
        if (!DemonessUtil.isMirrorBlock(real.getBlockState(mirror))) {
            BlockPos nearest = DemonessUtil.nearestMirror(real, Vec3.atCenterOf(mirror), 24);
            if (nearest != null) mirror = nearest;
        }
        Vec3 spot = standNear(real, mirror, null);
        teleport(entity, real, spot, -entity.getYRot());
        real.playSound(null, BlockPos.containing(spot), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.4f);
        real.sendParticles(ParticleTypes.REVERSE_PORTAL, spot.x, spot.y + 1, spot.z, 30, 0.3, 0.6, 0.3, 0.05);
        GATE_COOLDOWN.put(entity.getUUID(), server.overworld().getGameTime() + 40);
        return true;
    }

    public static boolean exitReflected(LivingEntity entity) {
        MinecraftServer server = entity.getServer();
        if (server == null) return false;
        MirrorRoom room = roomAt(server, entity.blockPosition());
        if (room == null) room = nearestRoom(server, entity.blockPosition());
        if (room == null) return false;
        ServerLevel real = server.getLevel(room.dimension);
        if (real == null) return false;
        BlockPos target = room.contains(entity.blockPosition(), 6) ? room.toReal(entity.blockPosition()) : room.anchor;
        Vec3 spot = standNear(real, target, null);
        teleport(entity, real, spot, -entity.getYRot());
        real.playSound(null, BlockPos.containing(spot), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.2f);
        return true;
    }

    public static void banish(LivingEntity entity) {
        MinecraftServer server = entity.getServer();
        if (server == null) return;
        MirrorRoom room = roomAt(server, entity.blockPosition());
        if (room == null) room = nearestRoom(server, entity.blockPosition());
        if (room == null) return;
        ServerLevel real = server.getLevel(room.dimension);
        if (real == null) return;
        BlockPos reflected = room.contains(entity.blockPosition(), 6) ? room.toReal(entity.blockPosition()) : room.anchor;
        BlockPos mirror = DemonessUtil.nearestMirror(real, Vec3.atCenterOf(reflected), 32);
        TRAPS.remove(entity.getUUID());
        Vec3 spot = standNear(real, mirror != null ? mirror : reflected, null);
        teleport(entity, real, spot, entity.getYRot());
        real.playSound(null, BlockPos.containing(spot), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2f, 0.7f);
        real.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), spot.x, spot.y + 1, spot.z, 30, 0.4, 0.6, 0.4, 0.1);
    }

    private static void teleport(LivingEntity entity, ServerLevel to, Vec3 pos, float yaw) {
        entity.resetFallDistance();
        entity.teleportTo(to, pos.x, pos.y, pos.z, Set.of(), yaw, entity.getXRot());
        entity.setPortalCooldown(40);
    }

    public static Vec3 standNear(ServerLevel level, BlockPos near, @Nullable BlockPos fallback) {
        for (int radius = 1; radius <= 4; radius++) {
            for (int dy = -2; dy <= 3; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        BlockPos feet = near.offset(dx, dy, dz);
                        if (canStand(level, feet)) return Vec3.atBottomCenterOf(feet);
                    }
                }
            }
        }
        BlockPos base = fallback != null ? fallback : near;
        for (int dy = 0; dy < 24; dy++) {
            if (canStand(level, base.above(dy))) return Vec3.atBottomCenterOf(base.above(dy));
        }
        return Vec3.atBottomCenterOf(base.above());
    }

    private static boolean canStand(ServerLevel level, BlockPos feet) {
        BlockState below = level.getBlockState(feet.below());
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && !below.getCollisionShape(level, feet.below()).isEmpty()
                && level.getFluidState(feet).isEmpty();
    }

    private record Trap(ResourceKey<Level> home, Vec3 returnPos, long until, int mazeSlot, List<BlockPos> panels, int correct) {
        boolean maze() {
            return mazeSlot >= 0;
        }
    }

    public static boolean isTrapped(LivingEntity entity) {
        return TRAPS.containsKey(entity.getUUID());
    }

    public static void trap(LivingEntity entity, ResourceKey<Level> home, Vec3 returnPos, int ticks) {
        if (entity.getServer() == null) return;
        long until = entity.getServer().overworld().getGameTime() + ticks;
        TRAPS.put(entity.getUUID(), new Trap(home, returnPos, until, -1, List.of(), -1));
        rememberTrap(entity, home, returnPos);
    }

    private static void rememberTrap(LivingEntity entity, ResourceKey<Level> home, Vec3 returnPos) {
        if (!(entity instanceof ServerPlayer)) return;
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", home.location().toString());
        tag.putDouble("x", returnPos.x);
        tag.putDouble("y", returnPos.y);
        tag.putDouble("z", returnPos.z);
        entity.getPersistentData().put(TRAP_KEY, tag);
    }

    public static void release(LivingEntity entity) {
        Trap trap = TRAPS.remove(entity.getUUID());
        entity.getPersistentData().remove(TRAP_KEY);
        if (trap == null || entity.getServer() == null) return;
        ServerLevel home = entity.getServer().getLevel(trap.home);
        if (home == null) home = entity.getServer().overworld();
        if (trap.maze()) clearMaze(entity.getServer(), trap.mazeSlot);
        Vec3 spot = standNear(home, BlockPos.containing(trap.returnPos), null);
        teleport(entity, home, spot, entity.getYRot());
        home.playSound(null, BlockPos.containing(spot), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2f, 0.9f);
        home.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), spot.x, spot.y + 1, spot.z, 25, 0.4, 0.6, 0.4, 0.1);
    }

    public static boolean trapInMaze(LivingEntity entity, int ticks, int panels) {
        MinecraftServer server = entity.getServer();
        ServerLevel mirrorLevel = server == null ? null : level(server);
        if (mirrorLevel == null || isTrapped(entity)) return false;
        int slot = data(server).nextMazeSlot() % 400;
        BlockPos center = mazeCenter(slot);
        List<BlockPos> panelSpots = buildMaze(mirrorLevel, center, panels);
        int correct = mirrorLevel.random.nextInt(panelSpots.size());
        ResourceKey<Level> home = entity.level().dimension();
        Vec3 back = entity.position();
        teleport(entity, mirrorLevel, Vec3.atBottomCenterOf(center), entity.getYRot());
        TRAPS.put(entity.getUUID(), new Trap(home, back, server.overworld().getGameTime() + ticks, slot, panelSpots, correct));
        rememberTrap(entity, home, back);
        mirrorLevel.playSound(null, center, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.5f, 0.5f);
        DemonessUtil.msg(entity, "ability.lotmcraft.mirror_maze.trapped");
        return true;
    }

    private static BlockPos mazeCenter(int slot) {
        return new BlockPos(MAZE_ORIGIN + (slot % 20) * 96, ROOM_Y, MAZE_ORIGIN + (slot / 20) * 96);
    }

    private static List<BlockPos> buildMaze(ServerLevel level, BlockPos center, int panelCount) {
        BlockState dark = ModBlocks.MIRROR_DARKNESS.get().defaultBlockState();
        BlockState tinted = Blocks.TINTED_GLASS.defaultBlockState();
        int radius = 12;
        for (int dx = -radius - 1; dx <= radius + 1; dx++) {
            for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > radius + 1.2) continue;
                level.setBlock(center.offset(dx, -1, dz), (dx * 7 + dz * 13) % 9 == 0 ? tinted : dark, Block.UPDATE_CLIENTS);
                for (int dy = 0; dy <= 7; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    boolean shell = d > radius || dy == 7;
                    level.setBlock(pos, shell ? (dy % 3 == 1 && d > radius ? tinted : dark) : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        List<BlockPos> panels = new ArrayList<>();
        for (int i = 0; i < panelCount; i++) {
            double a = i * Mth.TWO_PI / panelCount;
            BlockPos base = center.offset((int) Math.round(Math.cos(a) * (radius - 2)), 0, (int) Math.round(Math.sin(a) * (radius - 2)));
            for (int dy = 0; dy < 3; dy++) level.setBlock(base.above(dy), Blocks.GLASS.defaultBlockState(), Block.UPDATE_CLIENTS);
            panels.add(base);
        }
        return panels;
    }

    private static void clearMaze(MinecraftServer server, int slot) {
        ServerLevel level = level(server);
        if (level == null) return;
        for (Trap trap : TRAPS.values()) if (trap.mazeSlot == slot) return;
        BlockPos center = mazeCenter(slot);
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                for (int dy = -1; dy <= 7; dy++) level.setBlock(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void tickMaze(LivingEntity entity, Trap trap, ServerLevel level) {
        for (int i = 0; i < trap.panels.size(); i++) {
            BlockPos panel = trap.panels.get(i);
            if (i != trap.correct && level.getBlockState(panel).isAir()) continue;
            boolean touching = entity.position().distanceTo(Vec3.atBottomCenterOf(panel)) < 1.4;
            boolean mobGuess = !(entity instanceof ServerPlayer) && entity.tickCount % 60 == 0 && level.random.nextInt(trap.panels.size()) == i;
            if (!touching && !mobGuess) continue;
            if (i == trap.correct) {
                DemonessUtil.msg(entity, "ability.lotmcraft.mirror_maze.escaped");
                release(entity);
                return;
            }
            for (int dy = 0; dy < 3; dy++) level.destroyBlock(panel.above(dy), false);
            entity.hurt(level.damageSources().magic(), Math.max(3f, entity.getMaxHealth() * 0.12f));
            BlockPos center = mazeCenter(trap.mazeSlot);
            teleport(entity, level, Vec3.atBottomCenterOf(center), entity.getYRot() + 180);
            DemonessUtil.msg(entity, "ability.lotmcraft.mirror_maze.wrong");
            return;
        }
    }

    private interface Job {
        int work(int budget);
    }

    private static void queueBuild(ServerLevel real, MirrorRoom room) {
        if (room.built || !QUEUED.add(room.id)) return;
        ServerLevel mirrorLevel = level(real.getServer());
        if (mirrorLevel == null) return;
        JOBS.add(new CopyJob(real, mirrorLevel, room));
    }

    private static final class CopyJob implements Job {
        private final ServerLevel real;
        private final ServerLevel mirror;
        private final MirrorRoom room;
        private final int size = MirrorRoom.HALF * 2 + 1;
        private final int height = MirrorRoom.BELOW + MirrorRoom.ABOVE + 1;
        private final int total = size * size * height;
        private int index;

        CopyJob(ServerLevel real, ServerLevel mirror, MirrorRoom room) {
            this.real = real;
            this.mirror = mirror;
            this.room = room;
        }

        @Override
        public int work(int budget) {
            int used = 0;
            BlockPos.MutableBlockPos source = new BlockPos.MutableBlockPos();
            while (used < budget && index < total) {
                int i = index++;
                int dy = i / (size * size) - MirrorRoom.BELOW;
                int rest = i % (size * size);
                int dx = rest / size - MirrorRoom.HALF;
                int dz = rest % size - MirrorRoom.HALF;
                source.set(room.anchor.getX() + dx, room.anchor.getY() + dy, room.anchor.getZ() + dz);
                BlockState reflected = reflect(real, source);
                BlockPos target = room.toRoom(source);
                if (!reflected.isAir() || !mirror.getBlockState(target).isAir()) mirror.setBlock(target, reflected, Block.UPDATE_CLIENTS);
                used++;
            }
            if (index < total) return used;
            finish();
            return -1;
        }

        private void finish() {
            room.built = true;
            MirrorWorldData data = data(real.getServer());
            data.setDirty();
            QUEUED.remove(room.id);
            List<MirrorRoom> neighbours = data.rooms().stream()
                    .filter(r -> r.id != room.id && r.built && !room.links.contains(r.id))
                    .filter(r -> Math.max(Math.abs(r.cellX - room.cellX), Math.abs(r.cellZ - room.cellZ)) <= TUNNEL_REACH)
                    .sorted(Comparator.comparingInt(r -> Math.abs(r.cellX - room.cellX) + Math.abs(r.cellZ - room.cellZ)))
                    .limit(TUNNEL_LINKS).toList();
            for (MirrorRoom other : neighbours) {
                room.links.add(other.id);
                other.links.add(room.id);
                JOBS.add(new TunnelJob(mirror, room, other));
            }
            List<Consumer<MirrorRoom>> waiting = WAITING.remove(room.id);
            if (waiting != null) waiting.forEach(consumer -> consumer.accept(room));
        }
    }

    private static BlockState reflect(ServerLevel real, BlockPos pos) {
        BlockState state = real.getBlockState(pos);
        if (state.isAir()) return Blocks.AIR.defaultBlockState();
        if (!state.getFluidState().isEmpty()) {
            return state.getFluidState().isSource() && state.getFluidState().is(net.minecraft.tags.FluidTags.WATER)
                    ? Blocks.BLACK_STAINED_GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        if (DemonessUtil.isMirrorBlock(state)) return state.mirror(Mirror.FRONT_BACK);
        if (state.is(BlockTags.LEAVES)) return Blocks.BLACK_STAINED_GLASS.defaultBlockState();
        Block block = state.getBlock();
        if (block instanceof StairBlock) return dry(Blocks.POLISHED_BLACKSTONE_STAIRS.withPropertiesOf(state)).mirror(Mirror.FRONT_BACK);
        if (block instanceof SlabBlock) return dry(Blocks.POLISHED_BLACKSTONE_SLAB.withPropertiesOf(state));
        if (block instanceof WallBlock) return dry(Blocks.POLISHED_BLACKSTONE_WALL.withPropertiesOf(state)).mirror(Mirror.FRONT_BACK);
        if (block instanceof FenceBlock) return Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
        if (state.isCollisionShapeFullBlock(real, pos)) {
            long hash = Mth.getSeed(pos.getX(), pos.getY(), pos.getZ());
            return Math.floorMod(hash, 31) == 0 ? Blocks.TINTED_GLASS.defaultBlockState() : ModBlocks.MIRROR_DARKNESS.get().defaultBlockState();
        }
        return Blocks.AIR.defaultBlockState();
    }

    private static BlockState dry(BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED) ? state.setValue(BlockStateProperties.WATERLOGGED, false) : state;
    }

    private static final class TunnelJob implements Job {
        private final ServerLevel level;
        private final List<BlockPos> path = new ArrayList<>();
        private final List<Boolean> alongX = new ArrayList<>();
        private int index;

        TunnelJob(ServerLevel level, MirrorRoom from, MirrorRoom to) {
            this.level = level;
            int y = ROOM_Y;
            int x0 = from.origin.getX(), z0 = from.origin.getZ();
            int x1 = to.origin.getX(), z1 = to.origin.getZ();
            int stepX = Integer.signum(x1 - x0), stepZ = Integer.signum(z1 - z0);
            for (int x = x0; x != x1; x += stepX) {
                path.add(new BlockPos(x, y, z0));
                alongX.add(true);
            }
            for (int z = z0; z != z1 + stepZ && stepZ != 0; z += stepZ) {
                path.add(new BlockPos(x1, y, z));
                alongX.add(false);
            }
            if (stepZ == 0) {
                path.add(new BlockPos(x1, y, z1));
                alongX.add(true);
            }
            for (int i = path.size() - 1; i >= 0; i--) {
                BlockPos at = path.get(i);
                if (at.distManhattan(from.origin) <= 2 || at.distManhattan(to.origin) <= 2) {
                    path.remove(i);
                    alongX.remove(i);
                }
            }
        }

        @Override
        public int work(int budget) {
            int used = 0;
            BlockState dark = ModBlocks.MIRROR_DARKNESS.get().defaultBlockState();
            BlockState glass = Blocks.TINTED_GLASS.defaultBlockState();
            while (used < budget && index < path.size()) {
                BlockPos at = path.get(index);
                boolean x = alongX.get(index);
                boolean window = index % 7 == 3;
                index++;
                MirrorRoom inside = roomAt(level.getServer(), at);
                for (int w = -2; w <= 2; w++) {
                    for (int dy = -1; dy <= 3; dy++) {
                        BlockPos pos = x ? at.offset(0, dy, w) : at.offset(w, dy, 0);
                        boolean interior = Math.abs(w) <= 1 && dy >= 0 && dy <= 2;
                        if (interior) {
                            if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        } else if (inside == null && level.getBlockState(pos).isAir()) {
                            boolean pane = window && (dy == 3 || (Math.abs(w) == 2 && dy == 1));
                            level.setBlock(pos, pane ? glass : dark, Block.UPDATE_CLIENTS);
                        }
                        used++;
                    }
                }
            }
            return index < path.size() ? used : -1;
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        int budget = BLOCKS_PER_TICK;
        while (budget > 0 && !JOBS.isEmpty()) {
            Job job = JOBS.peekFirst();
            int used = job.work(budget);
            if (used < 0) {
                JOBS.pollFirst();
                budget -= 200;
            } else {
                budget -= Math.max(1, used);
            }
        }

        MinecraftServer server = event.getServer();
        ServerLevel mirrorLevel = level(server);
        long now = server.overworld().getGameTime();
        if (!TRAPS.isEmpty()) tickTraps(server, mirrorLevel, now);
        if (mirrorLevel == null || server.getTickCount() % 4 != 0) return;
        for (ServerPlayer player : new ArrayList<>(mirrorLevel.players())) tickVisitor(server, mirrorLevel, player, now);
        if (server.getTickCount() % 20 == 0) shimmerGates(server, mirrorLevel);
    }

    private static void tickTraps(MinecraftServer server, @Nullable ServerLevel mirrorLevel, long now) {
        for (Map.Entry<UUID, Trap> entry : new ArrayList<>(TRAPS.entrySet())) {
            Trap trap = entry.getValue();
            Entity entity = null;
            for (ServerLevel level : server.getAllLevels()) {
                entity = level.getEntity(entry.getKey());
                if (entity != null) break;
            }
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                if (entity == null && now < trap.until) continue;
                TRAPS.remove(entry.getKey());
                continue;
            }
            if (now >= trap.until) {
                release(living);
                continue;
            }
            if (trap.maze() && mirrorLevel != null && living.level() == mirrorLevel) tickMaze(living, trap, mirrorLevel);
        }
    }

    private static void tickVisitor(MinecraftServer server, ServerLevel mirrorLevel, ServerPlayer player, long now) {
        if (player.getY() < ROOM_Y - 48 && !isTrapped(player)) {
            MirrorRoom nearest = nearestRoom(server, player.blockPosition());
            if (nearest != null) {
                teleport(player, mirrorLevel, standNear(mirrorLevel, nearest.origin, nearest.origin), player.getYRot());
                player.hurt(player.damageSources().fellOutOfWorld(), 4f);
            }
            return;
        }
        MirrorRoom room = roomAt(server, player.blockPosition());
        if (room == null) {
            explore(server, mirrorLevel, player, now);
            return;
        }
        BlockPos gate = gateNear(room, player.position(), 1.6);
        if (gate != null && canReadGates(player)) {
            ServerLevel real = server.getLevel(room.dimension);
            String dim = room.dimension.location().getPath();
            showGate(player, dim, gate, real != null && DemonessUtil.isMirrorBlock(real.getBlockState(gate)));
        }
        if (gate != null && player.isShiftKeyDown() && !isTrapped(player)) {
            Long cooldown = GATE_COOLDOWN.get(player.getUUID());
            if (cooldown == null || cooldown <= now) exit(player, room, gate);
        }
    }

    @Nullable
    public static BlockPos gateNear(MirrorRoom room, Vec3 mwPos, double reach) {
        BlockPos best = null;
        double bestDistance = reach * reach;
        for (BlockPos mirror : room.mirrors) {
            if (!room.containsReal(mirror)) continue;
            double distance = Vec3.atCenterOf(room.toRoom(mirror)).distanceToSqr(mwPos.add(0, 0.9, 0));
            if (distance < bestDistance) {
                bestDistance = distance;
                best = mirror;
            }
        }
        if (best == null && !room.virtual && Vec3.atCenterOf(room.toRoom(room.anchor)).distanceToSqr(mwPos.add(0, 0.9, 0)) < reach * reach) best = room.anchor;
        return best;
    }

    private static void explore(MinecraftServer server, ServerLevel mirrorLevel, ServerPlayer player, long now) {
        Long next = EXPLORE_COOLDOWN.get(player.getUUID());
        if (next != null && next > now) return;
        EXPLORE_COOLDOWN.put(player.getUUID(), now + 200);
        MirrorRoom nearest = nearestRoom(server, player.blockPosition());
        ResourceKey<Level> dimension = nearest != null ? nearest.dimension : Level.OVERWORLD;
        ServerLevel real = server.getLevel(dimension);
        if (real == null) return;
        double s = scale(dimension);
        Vec3 reflected = new Vec3(player.getX() * s, nearest != null ? nearest.anchor.getY() : 64, player.getZ() * s);
        new GlassScanJob(real, reflected, 40, DemonessUtil::isMirrorBlock, found -> {
            if (found == null || !player.isAlive()) return;
            MirrorRoom room = roomForMirror(real, found);
            if (!room.built) player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 1f, 0.7f);
        }).start();
    }

    private static void shimmerGates(MinecraftServer server, ServerLevel mirrorLevel) {
        for (ServerPlayer player : mirrorLevel.players()) {
            MirrorRoom room = roomAt(server, player.blockPosition());
            if (room == null || room.virtual) continue;
            Vec3 gate = Vec3.atCenterOf(room.toRoom(room.anchor));
            mirrorLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, gate.x, gate.y, gate.z, 6, 0.3, 0.5, 0.3, 0.01);
            mirrorLevel.sendParticles(ParticleTypes.END_ROD, gate.x, gate.y, gate.z, 1, 0.3, 0.5, 0.3, 0.005);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || isMirrorWorld(level)) return;
        if (DemonessUtil.isMirrorBlock(event.getPlacedBlock())) roomForMirror(level, event.getPos());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && isMirrorWorld(level) && isTrapped(event.getPlayer())) {
            event.setCanceled(true);
            return;
        }
        if (event.getLevel() instanceof ServerLevel level && DemonessUtil.isMirrorBlock(event.getState())) mirrorDestroyed(level, event.getPos());
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (BlockPos pos : event.getAffectedBlocks()) {
            if (DemonessUtil.isMirrorBlock(level.getBlockState(pos))) mirrorDestroyed(level, pos);
        }
    }

    private static void mirrorDestroyed(ServerLevel real, BlockPos pos) {
        if (isMirrorWorld(real)) return;
        MirrorWorldData data = data(real.getServer());
        MirrorRoom room = data.forRealCell(real.dimension(), realCellX(real.dimension(), pos), realCellZ(real.dimension(), pos));
        if (room == null || !room.mirrors.contains(pos)) return;
        room.mirrors.remove(pos);
        if (room.mirrors.isEmpty()) room.virtual = true;
        data.setDirty();
        MirrorPersonas.mirrorBroken(real, pos);
        ServerLevel mirrorLevel = level(real.getServer());
        if (mirrorLevel != null && room.built && room.containsReal(pos)) {
            BlockPos reflected = room.toRoom(pos);
            if (mirrorLevel.isLoaded(reflected)) {
                mirrorLevel.setBlock(reflected, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                mirrorLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()),
                        reflected.getX() + 0.5, reflected.getY() + 0.5, reflected.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.1);
                mirrorLevel.playSound(null, reflected, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1f, 0.8f);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Trap trap = TRAPS.remove(entity.getUUID());
        if (trap != null) {
            entity.getPersistentData().remove(TRAP_KEY);
            if (trap.maze() && entity.getServer() != null) clearMaze(entity.getServer(), trap.mazeSlot);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.getPersistentData().contains(TRAP_KEY)) return;
        CompoundTag tag = player.getPersistentData().getCompound(TRAP_KEY);
        player.getPersistentData().remove(TRAP_KEY);
        ResourceKey<Level> home = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(tag.getString("dim")));
        ServerLevel level = player.server.getLevel(home);
        if (level == null) level = player.server.overworld();
        Vec3 spot = standNear(level, BlockPos.containing(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")), null);
        teleport(player, level, spot, player.getYRot());
    }

    private static void showGate(ServerPlayer player, String dimension, BlockPos gate, boolean intact) {
        DemonessUtil.msg(player, intact ? DemonessUtil.COLOR : 0xFF8A7F99, intact ? "ability.lotmcraft.mirror_world.gate" : "ability.lotmcraft.mirror_world.gate_broken",
                Component.literal(dimension), gate.getX(), gate.getY(), gate.getZ());
    }
}
