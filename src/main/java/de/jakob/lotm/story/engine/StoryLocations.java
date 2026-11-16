package de.jakob.lotm.story.engine;

import com.mojang.datafixers.util.Pair;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.data.StoryLocationSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class StoryLocations {

    private static final TicketType<ChunkPos> TICKET = TicketType.create("lotmcraft_story", Comparator.comparingLong(ChunkPos::toLong));
    private static final long BUILD_BUDGET_NANOS = 8_000_000L; // per tick
    private static final int LOAD_TIMEOUT_TICKS = 20 * 60;

    private static final Set<String> resolving = new HashSet<>();
    private static final Deque<String> queue = new ArrayDeque<>();
    private static @Nullable Job job;

    private StoryLocations() {}

    public static @Nullable GlobalPos get(StoryContext ctx, String id) {
        return get(ctx.server(), ctx.story(), id);
    }

    public static @Nullable GlobalPos get(MinecraftServer server, StoryDefinition story, String id) {
        StorySavedData data = StorySavedData.get(server);
        String storyId = story.id().toString();
        GlobalPos pos = data.location(storyId, id);
        if (pos != null) return pos;
        int dot = id.indexOf('.');
        String base = dot < 0 ? id : id.substring(0, dot);
        if (data.location(storyId, base) == null) {
            StoryLocationSpec spec = story.location(base);
            if (spec == null) {
                LOTMCraft.LOGGER.warn("[Story] Unknown location '{}'", base);
                return null;
            }
            if (!resolving.add(storyId + "|" + base)) {
                LOTMCraft.LOGGER.error("[Story] Location '{}' depends on itself", base);
                return null;
            }
            try {
                if (job != null && job.story == story && job.id.equals(base)) {
                    job.finishNow(server, data);
                } else {
                    resolve(server, story, spec, data);
                }
            } catch (Exception e) {
                LOTMCraft.LOGGER.error("[Story] Could not resolve location '{}'", base, e);
            } finally {
                resolving.remove(storyId + "|" + base);
            }
        }
        pos = data.location(storyId, id);
        if (pos == null && dot >= 0) LOTMCraft.LOGGER.warn("[Story] Location '{}' has no marker '{}'", base, id.substring(dot + 1));
        return pos;
    }

    public static @Nullable GlobalPos peek(MinecraftServer server, StoryDefinition story, String id) {
        return StorySavedData.get(server).location(story.id().toString(), id);
    }

    public static void resolveEager(MinecraftServer server, StoryDefinition story) {
        for (StoryLocationSpec spec : story.locations().values()) {
            if (!spec.lazy) get(server, story, spec.id);
        }
    }

    public static void queueBackground(MinecraftServer server, StoryDefinition story) {
        queue.clear();
        for (StoryLocationSpec spec : story.locations().values()) {
            if (spec.lazy && peek(server, story, spec.id) == null) queue.add(spec.id);
        }
        if (!queue.isEmpty()) LOTMCraft.LOGGER.info("[Story] Building {} location(s) in the background: {}", queue.size(), queue);
    }

    public static void tickBuilder(MinecraftServer server, StoryDefinition story) {
        StorySavedData data = StorySavedData.get(server);
        if (job != null) {
            if (job.story != story) {
                job.cancel();
                job = null;
                return;
            }
            try {
                long t = System.nanoTime();
                Job current = job;
                boolean done = current.tick(server, data);
                current.worstTickNanos = Math.max(current.worstTickNanos, System.nanoTime() - t);
                if (done) job = null;
            } catch (Exception e) {
                LOTMCraft.LOGGER.error("[Story] Background build of '{}' failed", job.id, e);
                job.cancel();
                job = null;
            }
            return;
        }
        while (!queue.isEmpty()) {
            String id = queue.poll();
            StoryLocationSpec spec = story.location(id);
            if (spec == null || peek(server, story, id) != null) continue;
            job = Job.start(server, story, spec, data);
            return;
        }
    }

    public static boolean isIdle() {
        return job == null && queue.isEmpty();
    }

    public static void clearBuilder() {
        queue.clear();
        if (job != null) job.cancel();
        job = null;
    }

    private static void resolve(MinecraftServer server, StoryDefinition story, StoryLocationSpec spec, StorySavedData data) {
        ServerLevel level = level(server, spec);
        if (level == null) return;
        Map<String, BlockPos> out = new LinkedHashMap<>();

        if (spec.mode == StoryLocationSpec.Mode.LOCATE) {
            BoundingBox box = locate(server, story, level, spec);
            if (box == null) {
                if (spec.fallback != null) {
                    LOTMCraft.LOGGER.info("[Story] Location '{}': no {} nearby, using the fallback", spec.id, spec.locate);
                    resolve(server, story, spec.fallback, data);
                } else {
                    LOTMCraft.LOGGER.warn("[Story] Location '{}': no {} found and no fallback", spec.id, spec.locate);
                }
                return;
            }
            addBoxPoints(level, spec.id, box, box.minY(), out);
        } else {
            BlockPos base = basePosition(server, story, level, spec, true);
            if (base == null) return;
            if (spec.structure != null) {
                Placement placement = Placement.create(level, spec, base);
                if (placement == null) out.put(spec.id, base);
                else {
                    placement.build(Long.MAX_VALUE);
                    placement.finish(out);
                }
            } else {
                out.put(spec.id, base);
            }
        }
        commit(level, story, spec, out, data);
    }

    private static void commit(ServerLevel level, StoryDefinition story, StoryLocationSpec spec, Map<String, BlockPos> out, StorySavedData data) {
        String storyId = story.id().toString();
        out.forEach((key, pos) -> data.setLocation(storyId, key, GlobalPos.of(level.dimension(), pos)));
        spawnEntities(level, spec, out);
        LOTMCraft.LOGGER.info("[Story] Location '{}' resolved at {}", spec.id, out.get(spec.id));
    }

    private static @Nullable ServerLevel level(MinecraftServer server, StoryLocationSpec spec) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, spec.dimension));
        if (level == null) LOTMCraft.LOGGER.warn("[Story] Location '{}': unknown dimension {}", spec.id, spec.dimension);
        return level;
    }

    /** @param withY false: only x/z matter (the y is computed later, once the chunks exist). */
    private static @Nullable BlockPos basePosition(MinecraftServer server, StoryDefinition story, ServerLevel level, StoryLocationSpec spec, boolean withY) {
        return switch (spec.mode) {
            case SPAWN -> {
                BlockPos spawn = level.getSharedSpawnPos();
                int x = (int) Math.floor(spawn.getX() + spec.dx), z = (int) Math.floor(spawn.getZ() + spec.dz);
                yield new BlockPos(x, withY ? surface(level, x, z) : 0, z);
            }
            case ABSOLUTE -> {
                int x = (int) Math.floor(spec.x), z = (int) Math.floor(spec.z);
                yield new BlockPos(x, spec.hasY ? (int) Math.floor(spec.y) : withY ? surface(level, x, z) : 0, z);
            }
            case RELATIVE -> {
                GlobalPos rel = get(server, story, spec.relativeTo);
                if (rel == null) yield null;
                double bx = rel.pos().getX(), bz = rel.pos().getZ();
                if (spec.toward != null) {
                    // "side" pushes the spot sideways: positive = to the right when looking towards the target
                    GlobalPos target = get(server, story, spec.toward);
                    if (target == null) yield null;
                    double tx = target.pos().getX() - bx, tz = target.pos().getZ() - bz;
                    double len = Math.max(1, Math.sqrt(tx * tx + tz * tz));
                    double along = spec.towardDistance >= 0 ? Math.min(spec.towardDistance, len) : len * spec.towardFraction;
                    bx += tx / len * along - tz / len * spec.side;
                    bz += tz / len * along + tx / len * spec.side;
                }
                int x = (int) Math.floor(bx + spec.dx), z = (int) Math.floor(bz + spec.dz);
                yield new BlockPos(x, spec.hasY ? (int) Math.floor(rel.pos().getY() + spec.dy) : withY ? surface(level, x, z) : 0, z);
            }
            case LOCATE -> null;
        };
    }

    private static @Nullable BoundingBox locate(MinecraftServer server, StoryDefinition story, ServerLevel level, StoryLocationSpec spec) {
        BlockPos origin = level.getSharedSpawnPos();
        if (spec.relativeTo != null) {
            GlobalPos rel = get(server, story, spec.relativeTo);
            if (rel != null) origin = rel.pos();
        }
        Registry<Structure> registry = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        HolderSet<Structure> set;
        if (spec.locate.startsWith("#")) {
            Optional<HolderSet.Named<Structure>> tag = registry.getTag(TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(spec.locate.substring(1))));
            if (tag.isEmpty()) return null;
            set = tag.get();
        } else {
            Optional<Holder.Reference<Structure>> holder = registry.getHolder(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse(spec.locate)));
            if (holder.isEmpty()) {
                LOTMCraft.LOGGER.warn("[Story] Location '{}': unknown structure {}", spec.id, spec.locate);
                return null;
            }
            set = HolderSet.direct(holder.get());
        }
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, set, origin, spec.searchRadius, false);
        if (found == null) return null;
        BlockPos p = found.getFirst();
        double distance = Math.sqrt(Math.pow(p.getX() - origin.getX(), 2) + Math.pow(p.getZ() - origin.getZ(), 2));
        if (distance > spec.maxDistance) {
            LOTMCraft.LOGGER.info("[Story] Location '{}': nearest {} is {} blocks away (max_distance {})", spec.id, spec.locate, (int) distance, spec.maxDistance);
            return null;
        }
        ChunkAccess chunk = level.getChunk(p.getX() >> 4, p.getZ() >> 4);
        StructureStart start = level.structureManager().getStartForStructure(SectionPos.of(p), found.getSecond().value(), chunk);
        if (start != null && start.isValid()) return start.getBoundingBox();
        int y = surface(level, p.getX(), p.getZ());
        return new BoundingBox(p.getX() - 8, y, p.getZ() - 8, p.getX() + 8, y + 8, p.getZ() + 8);
    }

    private static final class Placement {
        private static final int PAD = 2;
        final ServerLevel level;
        final boolean blend;
        final int pad;
        final RandomSource random;
        final StoryLocationSpec spec;
        final StructureTemplate template;
        final StructurePlaceSettings settings;
        final BlockPos origin;
        final BoundingBox box;
        final int floor;
        final BlockState foundation;
        final List<ChunkPos> columns = new ArrayList<>();
        int next;

        private Placement(ServerLevel level, StoryLocationSpec spec, StructureTemplate template, BlockPos base, boolean spotChosen) {
            this.level = level;
            this.spec = spec;
            this.template = template;
            this.blend = spec.blend;
            this.pad = spec.blend ? spec.blendMargin + 1 : PAD;
            this.random = RandomSource.create(spec.id.hashCode());
            Vec3i size = template.getSize();
            Rotation rotation = spec.rotation != null ? spec.rotation : Rotation.getRandom(level.random);
            BlockPos pivot = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
            boolean fixedY = spec.hasY && spec.mode != StoryLocationSpec.Mode.SPAWN;
            BlockPos spot = spec.avoidWater && !fixedY && !spotChosen ? findDryGround(level, base, size) : base;
            boolean quarter = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
            int surfaceY = (fixedY ? base.getY() : groundHeight(level, spot, quarter ? size.getZ() : size.getX(),
                    quarter ? size.getX() : size.getZ())) + spec.yOffset;
            this.floor = surfaceY - 1;
            this.origin = new BlockPos(spot.getX() - pivot.getX(), surfaceY - spec.groundLevel, spot.getZ() - pivot.getZ());
            this.settings = new StructurePlaceSettings()
                    .setRotation(rotation)
                    .setRotationPivot(pivot)
                    .setIgnoreEntities(false)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
            this.box = template.getBoundingBox(settings, origin);
            this.foundation = BuiltInRegistries.BLOCK.getOptional(spec.foundation).orElse(Blocks.DIRT).defaultBlockState();
            for (int cx = (box.minX() - pad) >> 4; cx <= (box.maxX() + pad) >> 4; cx++) {
                for (int cz = (box.minZ() - pad) >> 4; cz <= (box.maxZ() + pad) >> 4; cz++) columns.add(new ChunkPos(cx, cz));
            }
        }

        static @Nullable Placement create(ServerLevel level, StoryLocationSpec spec, BlockPos base) {
            return create(level, spec, base, false);
        }

        static @Nullable Placement create(ServerLevel level, StoryLocationSpec spec, BlockPos base, boolean spotChosen) {
            Optional<StructureTemplate> template = level.getStructureManager().get(spec.structure);
            if (template.isEmpty()) {
                LOTMCraft.LOGGER.warn("[Story] Location '{}': structure template {} not found", spec.id, spec.structure);
                return null;
            }
            return new Placement(level, spec, template.get(), base, spotChosen);
        }

        boolean build(long budgetNanos) {
            long deadline = budgetNanos == Long.MAX_VALUE ? Long.MAX_VALUE : System.nanoTime() + budgetNanos;
            while (next < columns.size()) {
                buildColumn(columns.get(next++));
                if (System.nanoTime() > deadline) break;
            }
            return next >= columns.size();
        }

        private void buildColumn(ChunkPos c) {
            int x0 = Math.max(c.getMinBlockX(), box.minX() - pad), x1 = Math.min(c.getMaxBlockX(), box.maxX() + pad);
            int z0 = Math.max(c.getMinBlockZ(), box.minZ() - pad), z1 = Math.min(c.getMaxBlockZ(), box.maxZ() + pad);
            StoryTerrainBlend.Column[][] natural = null;
            if (blend) {
                // Sample every column first (shaping one must not change what its neighbour sees), then shape.
                natural = new StoryTerrainBlend.Column[x1 - x0 + 1][z1 - z0 + 1];
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) natural[x - x0][z - z0] = StoryTerrainBlend.sample(level, x, z);
                }
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        StoryTerrainBlend.shape(level, box, x, z, floor, spec.blendMargin, natural[x - x0][z - z0], foundation);
                    }
                }
            } else if (spec.flatten) {
                flatten(level, x0, z0, x1, z1, floor + 1, box.maxY() + 8, foundation);
            }
            BoundingBox slice = new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(),
                    c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ());
            template.placeInWorld(level, origin, origin, settings.copy().setBoundingBox(slice), level.random, Block.UPDATE_CLIENTS);
            if (natural != null) {
                for (int x = Math.max(x0, box.minX()); x <= Math.min(x1, box.maxX()); x++) {
                    for (int z = Math.max(z0, box.minZ()); z <= Math.min(z1, box.maxZ()); z++) {
                        StoryTerrainBlend.dress(level, box, x, z, floor, natural[x - x0][z - z0], random);
                    }
                }
            }
        }

        void finish(Map<String, BlockPos> out) {
            addBoxPoints(level, spec.id, box, floor, out);
            out.put(spec.id + ".origin", origin);
            for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(origin, settings, Blocks.STRUCTURE_BLOCK)) {
                CompoundTag nbt = info.nbt();
                if (nbt == null || !"DATA".equals(nbt.getString("mode"))) continue;
                String name = nbt.getString("metadata").trim();
                if (!name.isEmpty()) out.put(spec.id + "." + name, info.pos());
            }
        }
    }

    private static final class Job {
        final StoryDefinition story;
        final String id;
        final ServerLevel level;
        StoryLocationSpec spec;
        BlockPos base;
        Vec3i size;
        List<BlockPos> candidates = new ArrayList<>();
        int candidate;
        List<ChunkPos> sampleTickets = new ArrayList<>();
        BlockPos spot;
        ChunkPos ticketCenter;
        int ticketRadius;
        Placement placement;
        int waited;
        long worstTickNanos;
        final long startedAt = System.currentTimeMillis();

        private Job(StoryDefinition story, String id, ServerLevel level) {
            this.story = story;
            this.id = id;
            this.level = level;
        }

        static @Nullable Job start(MinecraftServer server, StoryDefinition story, StoryLocationSpec spec, StorySavedData data) {
            ServerLevel level = level(server, spec);
            if (level == null) return null;
            if (spec.mode == StoryLocationSpec.Mode.LOCATE) {
                BoundingBox found = locate(server, story, level, spec);
                if (found != null || spec.fallback == null || spec.fallback.structure == null) {
                    get(server, story, spec.id);
                    return null;
                }
                spec = spec.fallback;
            }
            if (spec.structure == null) {
                get(server, story, spec.id);
                return null;
            }
            Job job = new Job(story, spec.id, level);
            job.spec = spec;
            job.base = basePosition(server, story, level, spec, false);
            if (job.base == null) return null;
            Optional<StructureTemplate> template = level.getStructureManager().get(spec.structure);
            job.size = template.map(StructureTemplate::getSize).orElse(new Vec3i(16, 16, 16));
            boolean fixedY = spec.hasY && spec.mode != StoryLocationSpec.Mode.SPAWN;
            if (spec.avoidWater && !fixedY) {
                int step = (int) (Math.max(job.size.getX(), job.size.getZ()) * 1.5) + 8;
                int[][] offsets = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
                for (int[] o : offsets) job.candidates.add(job.base.offset(o[0] * step, 0, o[1] * step));
                job.requestSamples();
            } else {
                job.chooseSpot(job.base);
            }
            LOTMCraft.LOGGER.info("[Story] Background: preparing '{}' around {}", spec.id, job.base.toShortString());
            return job;
        }

        private List<ChunkPos> sampleChunks(BlockPos c) {
            int hx = size.getX() / 2, hz = size.getZ() / 2;
            int[][] samples = {{0, 0}, {-hx, -hz}, {hx, -hz}, {-hx, hz}, {hx, hz}};
            List<ChunkPos> out = new ArrayList<>();
            for (int[] s : samples) {
                ChunkPos cp = new ChunkPos((c.getX() + s[0]) >> 4, (c.getZ() + s[1]) >> 4);
                if (!out.contains(cp)) out.add(cp);
            }
            return out;
        }

        private void requestSamples() {
            releaseSamples();
            sampleTickets = sampleChunks(candidates.get(candidate));
            for (ChunkPos cp : sampleTickets) level.getChunkSource().addRegionTicket(TICKET, cp, 0, cp);
        }

        private void releaseSamples() {
            for (ChunkPos cp : sampleTickets) level.getChunkSource().removeRegionTicket(TICKET, cp, 0, cp);
            sampleTickets = new ArrayList<>();
        }

        private void chooseSpot(BlockPos chosen) {
            releaseSamples();
            spot = chosen;
            int half = Math.max(size.getX(), size.getZ()) / 2 + 4 + (spec.blend ? spec.blendMargin : 0);
            ticketCenter = new ChunkPos(spot);
            ticketRadius = Math.min(16, (half >> 4) + 1);
            level.getChunkSource().addRegionTicket(TICKET, ticketCenter, ticketRadius, ticketCenter);
        }

        boolean tick(MinecraftServer server, StorySavedData data) {
            if (spot == null) {
                for (ChunkPos cp : sampleTickets) if (!loaded(cp.x, cp.z)) return false;
                BlockPos c = candidates.get(candidate);
                boolean dry = isDry(level, c, size);
                if (dry || candidate == candidates.size() - 1) {
                    chooseSpot(dry ? c : candidates.get(0));
                } else {
                    candidate++;
                    requestSamples();
                }
                return false;
            }
            if (placement == null) {
                if (!chunksReady() && ++waited < LOAD_TIMEOUT_TICKS) return false;
                placement = Placement.create(level, spec, withGround(spot), true);
                if (placement == null) {
                    finishWithout(data);
                    return true;
                }
                return false;
            }
            boolean built = placement.build(BUILD_BUDGET_NANOS);
            if (!built) return false;
            complete(data);
            return true;
        }


        void finishNow(MinecraftServer server, StorySavedData data) {
            if (spot == null) chooseSpot(findDryGround(level, base, size));
            if (placement == null) placement = Placement.create(level, spec, withGround(spot), true);
            if (placement == null) {
                finishWithout(data);
            } else {
                placement.build(Long.MAX_VALUE);
                complete(data);
            }
            job = null;
        }

        private BlockPos withGround(BlockPos p) {
            boolean fixedY = spec.hasY && spec.mode != StoryLocationSpec.Mode.SPAWN;
            return fixedY ? p : new BlockPos(p.getX(), surface(level, p.getX(), p.getZ()), p.getZ());
        }

        /** Fully generated and loaded. (hasChunk only checks the ticket level, not that generation finished.) */
        private boolean loaded(int x, int z) {
            return level.getChunkSource().getChunkNow(x, z) != null;
        }

        private boolean chunksReady() {
            for (int dx = -ticketRadius; dx <= ticketRadius; dx++) {
                for (int dz = -ticketRadius; dz <= ticketRadius; dz++) {
                    if (!loaded(ticketCenter.x + dx, ticketCenter.z + dz)) return false;
                }
            }
            return true;
        }

        private void complete(StorySavedData data) {
            Map<String, BlockPos> out = new LinkedHashMap<>();
            placement.finish(out);
            commit(level, story, spec, out, data);
            cancel();
            LOTMCraft.LOGGER.info("[Story] Background: '{}' finished in {} ms (longest tick {} ms)", id,
                    System.currentTimeMillis() - startedAt, worstTickNanos / 1_000_000L);
        }

        private void finishWithout(StorySavedData data) {
            Map<String, BlockPos> out = new LinkedHashMap<>();
            out.put(spec.id, withGround(spot != null ? spot : base));
            commit(level, story, spec, out, data);
            cancel();
        }

        void cancel() {
            releaseSamples();
            if (ticketCenter != null) level.getChunkSource().removeRegionTicket(TICKET, ticketCenter, ticketRadius, ticketCenter);
        }
    }

    private static void addBoxPoints(ServerLevel level, String id, BoundingBox box, int floor, Map<String, BlockPos> out) {
        int cx = (box.minX() + box.maxX()) / 2, cz = (box.minZ() + box.maxZ()) / 2;
        BlockPos center = new BlockPos(cx, surface(level, cx, cz), cz);
        int fz = box.minZ() - 3;
        out.put(id, center);
        out.put(id + ".center", center);
        out.put(id + ".base", new BlockPos(cx, floor + 1, cz));
        out.put(id + ".front", new BlockPos(cx, surface(level, cx, fz), fz));
    }

    private static void flatten(ServerLevel level, int x0, int z0, int x1, int z1, int floor, int clearTop, BlockState foundation) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int top = Math.max(clearTop, surface(level, x, z));
                for (int y = floor; y <= top; y++) {
                    pos.set(x, y, z);
                    if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
                }
                for (int y = floor - 1; y >= floor - 24 && y > level.getMinBuildHeight(); y--) {
                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    boolean soft = state.isAir() || state.canBeReplaced() || !state.getFluidState().isEmpty()
                            || state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS);
                    if (!soft && y < floor - 1) break;
                    level.setBlock(pos, foundation, flags);
                }
            }
        }
    }

    private static BlockPos findDryGround(ServerLevel level, BlockPos base, Vec3i size) {
        int step = (int) (Math.max(size.getX(), size.getZ()) * 1.5) + 8;
        int[][] offsets = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int[] o : offsets) {
            BlockPos c = base.offset(o[0] * step, 0, o[1] * step);
            if (isDry(level, c, size)) return c;
        }
        return base;
    }

    private static boolean isDry(ServerLevel level, BlockPos c, Vec3i size) {
        int hx = size.getX() / 2, hz = size.getZ() / 2;
        int[][] samples = {{0, 0}, {-hx, -hz}, {hx, -hz}, {-hx, hz}, {hx, hz}};
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int[] s : samples) {
            int x = c.getX() + s[0], z = c.getZ() + s[1];
            int y = surface(level, x, z);
            min = Math.min(min, y);
            max = Math.max(max, y);
            if (!level.getBlockState(new BlockPos(x, y - 1, z)).getFluidState().isEmpty()) return false;
        }
        return max - min <= 12;
    }

    private static int groundHeight(ServerLevel level, BlockPos c, int sizeX, int sizeZ) {
        int nx = Math.max(3, Math.min(8, sizeX / 12 + 2)), nz = Math.max(3, Math.min(8, sizeZ / 12 + 2));
        int x0 = c.getX() - sizeX / 2 + 1, x1 = c.getX() + (sizeX - 1) / 2 - 1;
        int z0 = c.getZ() - sizeZ / 2 + 1, z1 = c.getZ() + (sizeZ - 1) / 2 - 1;
        if (x1 < x0) x1 = x0;
        if (z1 < z0) z1 = z0;
        int[] ys = new int[nx * nz];
        int i = 0;
        for (int ix = 0; ix < nx; ix++) {
            for (int iz = 0; iz < nz; iz++) {
                ys[i++] = surface(level, x0 + (x1 - x0) * ix / (nx - 1), z0 + (z1 - z0) * iz / (nz - 1));
            }
        }
        Arrays.sort(ys);
        return ys[ys.length / 2];
    }

    /** First free block above the ground. Generates the chunk if needed (Level#getHeight would return the world bottom). */
    private static int surface(Level level, int x, int z) {
        ChunkAccess chunk = level.getChunk(x >> 4, z >> 4);
        return chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
    }

    private static void spawnEntities(ServerLevel level, StoryLocationSpec spec, Map<String, BlockPos> points) {
        for (StoryLocationSpec.EntitySpec e : spec.entities) {
            BlockPos anchor = points.getOrDefault(spec.id + "." + e.at(), points.get(spec.id));
            if (anchor == null) continue;
            spawn(level, e.entity(), e.nbt(), anchor.getX() + 0.5 + e.dx(), anchor.getY() + e.dy(), anchor.getZ() + 0.5 + e.dz(), e.yaw(),
                    e.tag(), e.name().isEmpty() ? null : e.name().resolve(), e.invulnerable(), e.noAi(), true);
        }
    }

    public static @Nullable Entity spawn(ServerLevel level, ResourceLocation id, String snbt, double x, double y, double z, float yaw,
                                         @Nullable String tag, @Nullable Component name,
                                         boolean invulnerable, boolean noAi, boolean persistent) {
        CompoundTag nbt;
        try {
            nbt = TagParser.parseTag(snbt == null || snbt.isBlank() ? "{}" : snbt);
        } catch (Exception ex) {
            LOTMCraft.LOGGER.warn("[Story] Invalid entity nbt: {}", snbt);
            return null;
        }
        nbt.putString("id", id.toString());
        if (noAi) nbt.putBoolean("NoAI", true);
        Entity entity = EntityType.loadEntityRecursive(nbt, level, en -> {
            en.moveTo(x, y, z, yaw, 0);
            return en;
        });
        if (entity == null) return null;
        entity.setYHeadRot(yaw);
        if (tag != null) entity.addTag(tag);
        if (name != null) {
            entity.setCustomName(name);
            entity.setCustomNameVisible(true);
        }
        if (invulnerable) entity.setInvulnerable(true);
        if (persistent && entity instanceof Mob mob) mob.setPersistenceRequired();
        level.tryAddFreshEntityWithPassengers(entity);
        return entity;
    }

    public static boolean exists(MinecraftServer server, String tag) {
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) if (e.getTags().contains(tag)) return true;
        }
        return false;
    }
}
