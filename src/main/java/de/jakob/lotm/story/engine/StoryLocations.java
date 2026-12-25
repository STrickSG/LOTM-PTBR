package de.jakob.lotm.story.engine;

import com.mojang.datafixers.util.Pair;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.data.StoryLocationSpec;
import de.jakob.lotm.structure.ForcedStructureStart;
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
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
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
    private static final Deque<String> planQueue = new ArrayDeque<>();
    private static final Map<String, BoundingBox> located = new java.util.HashMap<>();
    private static final Set<String> locateMisses = new HashSet<>();

    private StoryLocations() {}

    public static @Nullable GlobalPos get(StoryContext ctx, String id) {
        return get(ctx.server(), ctx.story(), vars(ctx, id));
    }

    private static final java.util.regex.Pattern VAR = java.util.regex.Pattern.compile("\\{var:([A-Za-z0-9_.\\-]+)}");

    public static String vars(StoryContext ctx, String id) {
        if (id == null || !id.contains("{var:")) return id;
        java.util.regex.Matcher m = VAR.matcher(id);
        StringBuilder sb = new StringBuilder();
        while (m.find()) m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(ctx.progress().display(m.group(1))));
        m.appendTail(sb);
        return sb.toString();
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
                    job.provisional(server, data);
                } else if (spec.lazy && !isCheapAnchor(spec)) {
                    provisionalFor(server, story, spec, data);
                    queue.remove(base);
                    queue.addFirst(base);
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
        if (pos == null && dot >= 0) {
            StoryLocationSpec spec = story.location(base);
            if (spec != null && isCheapAnchor(spec) && resolving.add(storyId + "|" + base)) {
                try {
                    queue.remove(base);
                    resolve(server, story, spec, data);
                } catch (Exception e) {
                    LOTMCraft.LOGGER.error("[Story] Could not resolve location '{}'", base, e);
                } finally {
                    resolving.remove(storyId + "|" + base);
                }
                pos = data.location(storyId, id);
            }
        }
        if (pos == null && dot >= 0) LOTMCraft.LOGGER.warn("[Story] Location '{}' has no marker '{}'", base, id.substring(dot + 1));
        return pos;
    }

    private static boolean isCheapAnchor(StoryLocationSpec spec) {
        return spec.mode == StoryLocationSpec.Mode.ANCHOR && spec.structure == null;
    }

    public static @Nullable GlobalPos peek(MinecraftServer server, StoryDefinition story, String id) {
        return StorySavedData.get(server).location(story.id().toString(), id);
    }

    public static void resolveEager(MinecraftServer server, StoryDefinition story) {
        for (StoryLocationSpec spec : story.locations().values()) {
            if (!spec.lazy) get(server, story, spec.id);
        }
    }

    public static boolean isPlanned(MinecraftServer server, StoryDefinition story, String id) {
        StoryLocationSpec spec = story.location(id);
        if (spec == null || (spec.structure == null && spec.mode != StoryLocationSpec.Mode.LOCATE)) return peek(server, story, id) != null;
        return peek(server, story, id + ".min") != null;
    }

    private static boolean planPending(String id) {
        return planQueue.contains(id);
    }

    private static void tickPlanner(MinecraftServer server, StoryDefinition story) {
        long deadline = System.nanoTime() + 10_000_000L;
        while (!planQueue.isEmpty() && System.nanoTime() < deadline) {
            String id = planQueue.poll();
            StoryLocationSpec spec = story.location(id);
            if (spec == null || isBuilt(server, story, spec) || isPlanned(server, story, id)) continue;
            try {
                plan(server, story, spec);
            } catch (Exception e) {
                LOTMCraft.LOGGER.error("[Story] Planning '{}' failed", id, e);
            }
        }
    }

    private static BlockPos avoidOverlaps(ServerLevel level, StoryDefinition story, String id, StoryLocationSpec spec, Vec3i size, BlockPos p) {
        Map<String, BoundingBox> others = footprints(level.getServer(), story, level.dimension());
        others.remove(id);
        if (others.isEmpty()) return p;
        int half = Math.max(size.getX(), size.getZ()) / 2 + 8 + (spec.blend ? spec.blendMargin : 0);
        BlockPos cur = p;
        for (int step = 0; step < 80; step++) {
            BoundingBox hit = null;
            for (BoundingBox o : others.values()) {
                if (cur.getX() >= o.minX() - half && cur.getX() <= o.maxX() + half && cur.getZ() >= o.minZ() - half && cur.getZ() <= o.maxZ() + half) {
                    hit = o;
                    break;
                }
            }
            if (hit == null) {
                if (step > 0) LOTMCraft.LOGGER.info("[Story] Location '{}' moved {} blocks to keep clear of other story builds", id,
                        (int) Math.sqrt(cur.distSqr(p)));
                return cur;
            }
            double dx = cur.getX() - hit.getCenter().getX(), dz = cur.getZ() - hit.getCenter().getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 1) { dx = 0; dz = 1; len = 1; }
            cur = cur.offset((int) Math.round(dx / len * 8), 0, (int) Math.round(dz / len * 8));
        }
        return cur;
    }

    private static void plan(MinecraftServer server, StoryDefinition story, StoryLocationSpec spec) {
        if (spec.structure == null || spec.mode == StoryLocationSpec.Mode.LOCATE) return;
        ServerLevel level = level(server, spec);
        if (level == null) return;
        BlockPos base = basePosition(server, story, level, spec, false);
        if (base == null) return;
        Optional<StructureTemplate> template = level.getStructureManager().get(spec.structure);
        if (template.isEmpty()) return;
        Vec3i size = template.get().getSize();
        BlockPos chosen = base;
        boolean fixedY = spec.hasY && spec.mode != StoryLocationSpec.Mode.SPAWN;
        if (spec.avoidWater && !fixedY) chosen = driestByNoise(level, base, size);
        BlockPos spot = avoidOverlaps(level, story, spec.id, spec, size, chosen);
        BlockPos ground = fixedY ? new BlockPos(spot.getX(), base.getY(), spot.getZ()) : estimateGround(level, spot);
        boolean quarter = spec.rotation == null || spec.rotation == Rotation.CLOCKWISE_90 || spec.rotation == Rotation.COUNTERCLOCKWISE_90;
        int ex = quarter ? Math.max(size.getX(), size.getZ()) : size.getX();
        int ez = quarter ? Math.max(size.getX(), size.getZ()) : size.getZ();
        BlockPos min = new BlockPos(spot.getX() - ex / 2, ground.getY() - spec.groundLevel, spot.getZ() - ez / 2);
        BlockPos max = min.offset(ex - 1, size.getY() - 1, ez - 1);
        StorySavedData data = StorySavedData.get(server);
        String storyId = story.id().toString();
        data.setLocation(storyId, spec.id, GlobalPos.of(level.dimension(), new BlockPos(spot.getX(), ground.getY(), spot.getZ())));
        data.setLocation(storyId, spec.id + ".min", GlobalPos.of(level.dimension(), min));
        data.setLocation(storyId, spec.id + ".max", GlobalPos.of(level.dimension(), max));
        LOTMCraft.LOGGER.info("[Story] Planned '{}' at {}", spec.id, spot.toShortString());
    }

    private static BlockPos driestByNoise(ServerLevel level, BlockPos base, Vec3i size) {
        int span = Math.max(size.getX(), size.getZ());
        int step = span / 2 + 8;
        int rings = span > 96 ? 8 : 4;
        // Every sample is a full terrain-noise column, and this runs on the server thread: rank the candidates with a
        // cheap 5x5 sea-level check first, only give promising ones the detailed check, and never take longer than
        // SEARCH_BUDGET (a full detailed scan of a city-sized footprint stalled world creation for minutes).
        long deadline = System.nanoTime() + SEARCH_BUDGET_NANOS;
        BlockPos best = base;
        double bestScore = Double.MAX_VALUE;
        List<BlockPos> shortlist = new ArrayList<>();
        List<Double> shortScores = new ArrayList<>();
        search:
        for (int ring = 0; ring <= rings; ring++) {
            int count = ring == 0 ? 1 : ring * 8;
            for (int i = 0; i < count; i++) {
                if (System.nanoTime() > deadline) break search;
                double a = ring == 0 ? 0 : Math.PI * 2 * i / count;
                BlockPos c = base.offset((int) Math.round(Math.cos(a) * ring * step), 0, (int) Math.round(Math.sin(a) * ring * step));
                double rough = roughWetScore(level, c, size) + ring * 0.002;
                if (rough <= 0.02 + ring * 0.002) {
                    double score = wetScore(level, c, size);
                    if (score <= 0.02) return c;
                    rough = Math.max(rough, score + ring * 0.002);
                }
                if (rough < bestScore) { bestScore = rough; best = c; }
                shortlist.add(c);
                shortScores.add(rough);
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < shortlist.size(); i++) order.add(i);
        order.sort(Comparator.comparingDouble(shortScores::get));
        double detailed = Double.MAX_VALUE;
        for (int k = 0; k < Math.min(3, order.size()); k++) {
            BlockPos c = shortlist.get(order.get(k));
            double score = wetScore(level, c, size);
            if (score < detailed) { detailed = score; best = c; }
        }
        LOTMCraft.LOGGER.warn("[Story] No fully dry spot for a {}x{} build near {}; using the driest ({} wet)", size.getX(), size.getZ(),
                base.toShortString(), String.format("%.2f", detailed == Double.MAX_VALUE ? bestScore : detailed));
        return best;
    }

    private static final long SEARCH_BUDGET_NANOS = 1_500_000_000L;

    private static double roughWetScore(ServerLevel level, BlockPos c, Vec3i size) {
        var gen = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        int sea = level.getSeaLevel();
        int hx = size.getX() / 2, hz = size.getZ() / 2;
        int wet = 0, total = 0;
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                int x = c.getX() - hx + i * size.getX() / 4, z = c.getZ() - hz + j * size.getZ() / 4;
                int floor = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                total++;
                if (floor <= sea) wet++;
            }
        }
        return (double) wet / total;
    }

    private static double wetScore(ServerLevel level, BlockPos c, Vec3i size) {
        var gen = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        int sea = level.getSeaLevel();
        int hx = size.getX() / 2, hz = size.getZ() / 2;
        int spacing = Math.max(4, Math.max(Math.min(20, Math.max(size.getX(), size.getZ()) / 6), (Math.max(size.getX(), size.getZ()) + 8) / 9));
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, wet = 0, total = 0;
        for (int sx = -hx - 4; sx <= hx + 4; sx += spacing) {
            for (int sz = -hz - 4; sz <= hz + 4; sz += spacing) {
                int x = c.getX() + sx, z = c.getZ() + sz;
                int top, floor;
                if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null) {
                    top = surface(level, x, z);
                    floor = level.getBlockState(new BlockPos(x, top - 1, z)).getFluidState().isEmpty() ? top : top - 1;
                } else {
                    top = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random);
                    floor = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                }
                total++;
                if (top > floor || top <= sea) wet++;
                min = Math.min(min, floor);
                max = Math.max(max, floor);
            }
        }
        double score = (double) wet / Math.max(1, total);
        int allowed = Math.max(12, Math.max(size.getX(), size.getZ()) / 8);
        if (max - min > allowed) score += 0.05 + (max - min - allowed) * 0.01;
        return score;
    }

    public static boolean isBuilt(MinecraftServer server, StoryDefinition story, String id) {
        StoryLocationSpec spec = story.location(id);
        return spec == null ? peek(server, story, id) != null : isBuilt(server, story, spec);
    }

    private static boolean isBuilt(MinecraftServer server, StoryDefinition story, StoryLocationSpec spec) {
        boolean template = spec.structure != null || spec.mode == StoryLocationSpec.Mode.LOCATE;
        return peek(server, story, template ? spec.id + ".center" : spec.id) != null;
    }

    private static void provisionalFor(MinecraftServer server, StoryDefinition story, StoryLocationSpec spec, StorySavedData data) {
        ServerLevel level = level(server, spec);
        if (level == null) return;
        BlockPos guess;
        if (spec.mode == StoryLocationSpec.Mode.LOCATE) {
            guess = spec.fallback != null ? basePosition(server, story, level, spec.fallback, false) : null;
            if (guess == null) guess = locateOrigin(server, story, level, spec);
        } else {
            guess = basePosition(server, story, level, spec, false);
        }
        if (guess == null) return;
        BlockPos at = estimateGround(level, guess);
        data.setLocation(story.id().toString(), spec.id, GlobalPos.of(level.dimension(), at));
        LOTMCraft.LOGGER.info("[Story] Location '{}' was needed before it was ready: using {} for now, building it next", spec.id,
                at.toShortString());
    }

    private static BlockPos estimateGround(ServerLevel level, BlockPos p) {
        if (level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null) {
            return new BlockPos(p.getX(), surface(level, p.getX(), p.getZ()), p.getZ());
        }
        int y = level.getChunkSource().getGenerator().getBaseHeight(p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level,
                level.getChunkSource().randomState());
        return new BlockPos(p.getX(), y, p.getZ());
    }

    public static void queueBackground(MinecraftServer server, StoryDefinition story) {
        repairMisplacedFixedHeight(server, story);
        queue.clear();
        List<StoryLocationSpec> pending = new ArrayList<>();
        for (StoryLocationSpec spec : story.locations().values()) {
            if (spec.lazy && !isBuilt(server, story, spec)) pending.add(spec);
        }
        pending.sort(Comparator.comparingInt((StoryLocationSpec sp) -> -effectivePriority(story, sp))); // stable: same priority keeps file order
        for (StoryLocationSpec spec : pending) queue.add(spec.id);
        planQueue.clear();
        for (StoryLocationSpec spec : pending) if (!isPlanned(server, story, spec.id)) planQueue.add(spec.id);
        if (!queue.isEmpty()) LOTMCraft.LOGGER.info("[Story] Building {} location(s) in the background: {}", queue.size(), queue);
    }

    private static void repairMisplacedFixedHeight(MinecraftServer server, StoryDefinition story) {
        StorySavedData data = StorySavedData.get(server);
        String storyId = story.id().toString();
        for (StoryLocationSpec spec : story.locations().values()) {
            if (!spec.lazy || spec.structure == null || !spec.hasY || spec.mode != StoryLocationSpec.Mode.ABSOLUTE) continue;
            GlobalPos origin = data.location(storyId, spec.id + ".origin");
            int expected = (int) Math.floor(spec.y) + spec.yOffset - spec.groundLevel;
            if (origin == null || origin.pos().getY() == expected) {
                GlobalPos planned = origin == null && isPlanned(server, story, spec.id) ? data.location(storyId, spec.id) : null;
                if (planned == null || planned.pos().getY() == (int) Math.floor(spec.y)) continue;
            }
            LOTMCraft.LOGGER.warn("[Story] Location '{}' was placed at the wrong height; building it again", spec.id);
            data.forgetLocation(storyId, spec.id);
        }
    }

    public static void tickBuilder(MinecraftServer server, StoryDefinition story) {
        StorySavedData data = StorySavedData.get(server);
        tickPlanner(server, story);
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
            if (spec == null || isBuilt(server, story, spec)) continue;
            if (StoryPaths.hasReadyPath(server, story, effectivePriority(story, spec))) {
                queue.addFirst(id);
                return;
            }
            if (spec.structure != null && spec.mode != StoryLocationSpec.Mode.LOCATE && !isPlanned(server, story, id) && planPending(id)) {
                queue.addFirst(id);
                return;
            }
            job = Job.start(server, story, spec, data);
            return;
        }
    }

    /** "prepare" items come before everything else; then the location's own priority. */
    static int effectivePriority(StoryDefinition story, StoryLocationSpec spec) {
        return StoryPreparation.isPrepLocation(story, spec.id) ? Integer.MAX_VALUE - 1 : spec.priority;
    }

    public static boolean isWorkingOn(String id) {
        return job != null && job.id.equals(id);
    }

    public static double progressOf(String id) {
        if (job == null || !job.id.equals(id)) return 0;
        if (job.placement == null) {
            // Loading its terrain: count the chunks that are ready.
            if (job.ticketCenter == null) return 0.02;
            int total = 0, ready = 0;
            for (int dx = -job.ticketRadius; dx <= job.ticketRadius; dx++) {
                for (int dz = -job.ticketRadius; dz <= job.ticketRadius; dz++) {
                    total++;
                    if (job.level.getChunkSource().getChunkNow(job.ticketCenter.x + dx, job.ticketCenter.z + dz) != null) ready++;
                }
            }
            return 0.02 + 0.48 * ready / Math.max(1, total);
        }
        if (job.placement.tilesFuture != null) return 0.5;
        return 0.5 + 0.5 * job.placement.next / (double) Math.max(1, job.placement.columns.size());
    }

    public static boolean isIdle() {
        return job == null && queue.isEmpty() && planQueue.isEmpty();
    }

    static void collectRequestedChunks(List<Map.Entry<ServerLevel, ChunkPos>> out) {
        if (job == null) return;
        for (ChunkPos cp : job.sampleTickets) out.add(Map.entry(job.level, cp));
        if (job.ticketCenter != null) {
            for (int dx = -job.ticketRadius; dx <= job.ticketRadius; dx++) {
                for (int dz = -job.ticketRadius; dz <= job.ticketRadius; dz++) {
                    out.add(Map.entry(job.level, new ChunkPos(job.ticketCenter.x + dx, job.ticketCenter.z + dz)));
                }
            }
        }
    }

    public static void clearBuilder() {
        queue.clear();
        planQueue.clear();
        located.clear();
        locateMisses.clear();
        if (job != null) job.cancel();
        job = null;
    }

    private static void resolve(MinecraftServer server, StoryDefinition story, StoryLocationSpec spec, StorySavedData data) {
        ServerLevel level = level(server, spec);
        if (level == null) return;
        Map<String, BlockPos> out = new LinkedHashMap<>();

        if (spec.mode == StoryLocationSpec.Mode.LOCATE) {
            String key = story.id() + "|" + spec.id;
            BoundingBox box = located.remove(key);
            if (box == null && !locateMisses.contains(key)) box = locate(server, story, level, spec);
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
                if (spec.mode == StoryLocationSpec.Mode.ANCHOR) StoryAnchors.extraPoints(level, spec, base, out);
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
            case ANCHOR -> {
                BlockPos at = StoryAnchors.position(server, story, level, spec);
                if (at == null) yield null;
                yield new BlockPos(at.getX(), withY ? (spec.hasY ? at.getY() : surface(level, at.getX(), at.getZ())) : 0, at.getZ());
            }
        };
    }

    private static int searchRadius(ServerLevel level, HolderSet<Structure> set, StoryLocationSpec spec) {
        int radius = Math.max(1, spec.searchRadius);
        for (Holder<Structure> holder : set) {
            for (StructurePlacement placement : level.getChunkSource().getGeneratorState().getPlacementsForStructure(holder)) {
                if (placement instanceof RandomSpreadStructurePlacement spread) {
                    int needed = (int) Math.ceil(spec.maxDistance / (spread.spacing() * 16.0)) + 1;
                    radius = Math.min(radius, Math.max(1, needed));
                }
            }
        }
        return radius;
    }

    private static BlockPos locateOrigin(MinecraftServer server, StoryDefinition story, ServerLevel level, StoryLocationSpec spec) {
        BlockPos origin = level.getSharedSpawnPos();
        if (spec.relativeTo != null) {
            GlobalPos rel = get(server, story, spec.relativeTo);
            if (rel != null) origin = rel.pos();
        }
        return origin;
    }

    private static @Nullable HolderSet<Structure> locateSet(MinecraftServer server, StoryLocationSpec spec) {
        Registry<Structure> registry = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        if (spec.locate.startsWith("#")) {
            Optional<HolderSet.Named<Structure>> tag = registry.getTag(TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(spec.locate.substring(1))));
            return tag.isEmpty() ? null : tag.get();
        }
        Optional<Holder.Reference<Structure>> holder = registry.getHolder(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse(spec.locate)));
        if (holder.isEmpty()) {
            LOTMCraft.LOGGER.warn("[Story] Location '{}': unknown structure {}", spec.id, spec.locate);
            return null;
        }
        return HolderSet.direct(holder.get());
    }

    private static @Nullable BoundingBox locate(MinecraftServer server, StoryDefinition story, ServerLevel level, StoryLocationSpec spec) {
        BlockPos origin = locateOrigin(server, story, level, spec);
        HolderSet<Structure> set = locateSet(server, spec);
        if (set == null) return null;
        int radius = searchRadius(level, set, spec);
        long started = System.nanoTime();
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, set, origin, radius, false);
        LOTMCraft.LOGGER.info("[Story] Location '{}': searched for {} within {} region(s) in {} ms - {}", spec.id, spec.locate, radius,
                (System.nanoTime() - started) / 1_000_000L, found == null ? "none found" : "found at " + found.getFirst().toShortString());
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
        @Nullable List<StoryTemplateTiles.Tile> tiles;
        @Nullable java.util.concurrent.CompletableFuture<List<StoryTemplateTiles.Tile>> tilesFuture;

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
                    // Don't waterlog slabs/stairs/lanterns etc. when the build lands in water: they flood the interior.
                    .setLiquidSettings(net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings.IGNORE_WATERLOGGING)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
            this.box = template.getBoundingBox(settings, origin);
            if (StoryTemplateTiles.worthTiling(template)) {
                var blocks = level.holderLookup(net.minecraft.core.registries.Registries.BLOCK);
                BlockPos o = origin;
                StructurePlaceSettings s = settings;
                this.tilesFuture = java.util.concurrent.CompletableFuture.supplyAsync(() -> StoryTemplateTiles.split(template, blocks, o, s, spec.excludeEntities));
            }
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

        boolean ready() {
            if (tilesFuture == null) return true;
            if (!tilesFuture.isDone()) return false;
            try {
                tiles = tilesFuture.join();
            } catch (Exception e) {
                LOTMCraft.LOGGER.warn("[Story] Location '{}': could not split the template into tiles, placing it whole", spec.id, e);
                tiles = null;
            }
            tilesFuture = null;
            return true;
        }

        boolean build(long budgetNanos) {
            if (budgetNanos == Long.MAX_VALUE && tilesFuture != null) {
                try { tiles = tilesFuture.join(); } catch (Exception e) { tiles = null; }
                tilesFuture = null;
            }
            if (!ready()) return false;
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
            if (tiles != null) {
                for (StoryTemplateTiles.Tile t : tiles) {
                    if (!t.box().intersects(slice)) continue;
                    t.template().placeInWorld(level, t.origin(), t.origin(), t.settings().copy().setBoundingBox(slice), level.random, Block.UPDATE_CLIENTS);
                }
            } else {
                template.placeInWorld(level, origin, origin, settings.copy().setBoundingBox(slice), level.random, Block.UPDATE_CLIENTS);
            }
            if (natural != null) {
                for (int x = Math.max(x0, box.minX()); x <= Math.min(x1, box.maxX()); x++) {
                    for (int z = Math.max(z0, box.minZ()); z <= Math.min(z1, box.maxZ()); z++) {
                        StoryTerrainBlend.dress(level, box, x, z, floor, natural[x - x0][z - z0], random);
                    }
                }
            }
        }

        void finish(Map<String, BlockPos> out) {
            if (!spec.excludeEntities.isEmpty()) {
                var area = net.minecraft.world.phys.AABB.of(box).inflate(2);
                for (var e : level.getEntities((net.minecraft.world.entity.Entity) null, area,
                        e -> spec.excludeEntities.contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString()))) {
                    e.discard();
                }
            }
            addBoxPoints(level, spec.id, box, floor, out);
            out.put(spec.id + ".origin", origin);
            for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(origin, settings, Blocks.STRUCTURE_BLOCK)) {
                CompoundTag nbt = info.nbt();
                if (nbt == null || !"DATA".equals(nbt.getString("mode"))) continue;
                String name = nbt.getString("metadata").trim();
                if (!name.isEmpty()) out.put(spec.id + "." + name, info.pos());
                if (!level.getBlockState(info.pos()).isAir()) level.setBlock(info.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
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
        StoryLocator locator;
        StoryLocationSpec locateSpec;
        long locateStarted;
        @Nullable StructureStart forced;
        List<ChunkPos> forcedChunks = List.of();
        int forcedNext;
        boolean forcedLoaded;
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
                HolderSet<Structure> set = locateSet(server, spec);
                BlockPos origin = locateOrigin(server, story, level, spec);
                StoryLocator locator = set == null ? null : StoryLocator.start(level, set, origin, spec.maxDistance);
                if (locator != null) {
                    Job job = new Job(story, spec.id, level);
                    job.locator = locator;
                    job.locateSpec = spec;
                    job.locateStarted = System.currentTimeMillis();
                    LOTMCraft.LOGGER.info("[Story] Background: looking for {} within {} blocks of {} ({} candidate spot(s))", spec.locate,
                            spec.maxDistance, origin.toShortString(), locator.candidateCount());
                    return job;
                }
                BoundingBox found = locate(server, story, level, spec);
                if (found == null && spec.buildIfMissing) {
                    locateMisses.add(story.id() + "|" + spec.id);
                    Job job = new Job(story, spec.id, level);
                    job.locateSpec = spec;
                    if (job.startForced(server)) return job;
                }
                if (found != null || spec.fallback == null || spec.fallback.structure == null) {
                    if (found != null) located.put(story.id() + "|" + spec.id, found);
                    else locateMisses.add(story.id() + "|" + spec.id);
                    get(server, story, spec.id);
                    return null;
                }
                locateMisses.add(story.id() + "|" + spec.id);
                spec = spec.fallback;
            }
            if (spec.structure == null) {
                get(server, story, spec.id);
                return null;
            }
            Job job = new Job(story, spec.id, level);
            return job.prepare(server, spec) ? job : null;
        }

        private BlockPos avoidOverlaps(BlockPos p) {
            return StoryLocations.avoidOverlaps(level, story, id, spec, size, p);
        }

        private boolean prepare(MinecraftServer server, StoryLocationSpec spec) {
            this.spec = spec;
            this.base = basePosition(server, story, level, spec, false);
            if (base == null) return false;
            Optional<StructureTemplate> template = level.getStructureManager().get(spec.structure);
            size = template.map(StructureTemplate::getSize).orElse(new Vec3i(16, 16, 16));
            boolean fixedY = spec.hasY && spec.mode != StoryLocationSpec.Mode.SPAWN;
            GlobalPos planned = isPlanned(server, story, spec.id) ? peek(server, story, spec.id) : null;
            if (planned != null) {
                chooseSpot(fixedY ? new BlockPos(planned.pos().getX(), base.getY(), planned.pos().getZ()) : planned.pos());
            } else if (spec.avoidWater && !fixedY) {
                chooseSpot(driestByNoise(level, base, size));
            } else {
                chooseSpot(base);
            }
            LOTMCraft.LOGGER.info("[Story] Background: preparing '{}' around {}", spec.id, base.toShortString());
            return true;
        }

        private boolean tickLocate(MinecraftServer server, StorySavedData data) {
            Optional<BoundingBox> result = locator.poll();
            if (result == null) return false;
            locator.release();
            locator = null;
            String key = story.id() + "|" + id;
            long ms = System.currentTimeMillis() - locateStarted;
            if (result.isPresent()) {
                LOTMCraft.LOGGER.info("[Story] Background: found {} for '{}' after {} ms", locateSpec.locate, id, ms);
                located.put(key, result.get());
                resolve(server, story, locateSpec, data);
                return true;
            }
            locateMisses.add(key);
            if (locateSpec.buildIfMissing && startForced(server)) return false;
            StoryLocationSpec fallback = locateSpec.fallback;
            LOTMCraft.LOGGER.info("[Story] Background: no {} within {} blocks for '{}' ({} ms){}", locateSpec.locate, locateSpec.maxDistance,
                    id, ms, fallback != null ? ", building the fallback" : "");
            if (fallback == null || fallback.structure == null) {
                resolve(server, story, locateSpec, data);
                return true;
            }
            if (!prepare(server, fallback)) {
                resolve(server, story, locateSpec, data);
                return true;
            }
            return false;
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
            spot = avoidOverlaps(chosen);
            int half = Math.max(size.getX(), size.getZ()) / 2 + 4 + (spec.blend ? spec.blendMargin : 0);
            ticketCenter = new ChunkPos(spot);
            ticketRadius = Math.min(16, (half >> 4) + 1);
            level.getChunkSource().addRegionTicket(TICKET, ticketCenter, ticketRadius, ticketCenter);
        }

        private boolean startForced(MinecraftServer server) {
            HolderSet<Structure> set = locateSet(server, locateSpec);
            Structure structure = null;
            if (set != null) {
                for (Holder<Structure> h : set) {
                    if (h.value() instanceof ForcedStructureStart) {
                        structure = h.value();
                        break;
                    }
                }
            }
            if (structure == null) return false;
            GlobalPos saved = peek(server, story, id);
            BlockPos near = saved != null && saved.dimension().equals(level.dimension()) ? saved.pos()
                    : locateSpec.fallback != null ? basePosition(server, story, level, locateSpec.fallback, false) : null;
            if (near == null) near = locateOrigin(server, story, level, locateSpec);
            near = StoryLocations.avoidOverlaps(level, story, id, locateSpec, new Vec3i(240, 1, 240), near);
            StructureStart start = ((ForcedStructureStart) structure).forcedStart(level, near);
            if (start == null || !start.isValid()) return false;
            forced = start;
            BoundingBox box = start.getBoundingBox();
            ChunkPos min = new ChunkPos(SectionPos.blockToSectionCoord(box.minX()), SectionPos.blockToSectionCoord(box.minZ()));
            ChunkPos max = new ChunkPos(SectionPos.blockToSectionCoord(box.maxX()), SectionPos.blockToSectionCoord(box.maxZ()));
            forcedChunks = ChunkPos.rangeClosed(min, max).toList();
            ticketCenter = new ChunkPos((min.x + max.x) / 2, (min.z + max.z) / 2);
            ticketRadius = Math.max(max.x - ticketCenter.x, max.z - ticketCenter.z) + 1;
            level.getChunkSource().addRegionTicket(TICKET, ticketCenter, ticketRadius, ticketCenter);
            LOTMCraft.LOGGER.info("[Story] Background: no {} within reach for '{}' - building one at {} ({} chunks)", locateSpec.locate,
                    id, box.getCenter().toShortString(), forcedChunks.size());
            return true;
        }

        private boolean tickForced(MinecraftServer server, StorySavedData data) {
            if (!forcedLoaded) {
                if (!chunksReady() && ++waited < LOAD_TIMEOUT_TICKS) return false;
                forcedLoaded = true;
            }
            long deadline = System.nanoTime() + (StoryPreparation.isActive() ? 35_000_000L : BUILD_BUDGET_NANOS);
            var generator = level.getChunkSource().getGenerator();
            do {
                ChunkPos cp = forcedChunks.get(forcedNext++);
                BoundingBox chunkBox = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(),
                        cp.getMaxBlockX(), level.getMaxBuildHeight() - 1, cp.getMaxBlockZ());
                forced.placeInChunk(level, level.structureManager(), generator, level.getRandom(), chunkBox, cp);
            } while (forcedNext < forcedChunks.size() && System.nanoTime() < deadline);
            if (forcedNext < forcedChunks.size()) return false;
            Structure structure = forced.getStructure();
            ChunkPos startChunk = forced.getChunkPos();
            level.getChunk(startChunk.x, startChunk.z).setStartForStructure(structure, forced);
            for (ChunkPos cp : forcedChunks) level.getChunk(cp.x, cp.z).addReferenceForStructure(structure, startChunk.toLong());
            String storyId = story.id().toString();
            Set<String> stale = new HashSet<>(Set.of(id));
            boolean grew = true;
            while (grew) {
                grew = false;
                for (StoryLocationSpec other : story.locations().values()) {
                    if (other.structure != null || other.mode != StoryLocationSpec.Mode.RELATIVE || stale.contains(other.id)) continue;
                    if (stale.contains(other.relativeTo) || (other.toward != null && stale.contains(other.toward))) grew |= stale.add(other.id);
                }
            }
            for (String s : stale) data.forgetLocation(storyId, s);
            located.put(story.id() + "|" + id, forced.getBoundingBox());
            resolve(server, story, locateSpec, data);
            cancel();
            LOTMCraft.LOGGER.info("[Story] Background: built {} for '{}' in {} ms (longest tick {} ms); {} point(s) laid out again",
                    locateSpec.locate, id, System.currentTimeMillis() - startedAt, worstTickNanos / 1_000_000L, stale.size() - 1);
            return true;
        }

        boolean tick(MinecraftServer server, StorySavedData data) {
            if (forced != null) return tickForced(server, data);
            if (locator != null) return tickLocate(server, data);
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
            boolean built = placement.build(StoryPreparation.isActive() ? 35_000_000L : BUILD_BUDGET_NANOS);
            if (!built) return false;
            complete(data);
            return true;
        }


        // Never builds synchronously: a big template (the city) took up to a minute and froze the server
        void provisional(MinecraftServer server, StorySavedData data) {
            BlockPos at;
            if (forced != null) {
                at = estimateGround(level, forced.getBoundingBox().getCenter());
            } else if (locator != null) {
                StoryLocationSpec fallback = locateSpec.fallback;
                BlockPos guess = fallback != null ? basePosition(server, story, level, fallback, false) : null;
                if (guess == null) guess = locateOrigin(server, story, level, locateSpec);
                at = estimateGround(level, guess);
            } else {
                at = estimateGround(level, spot != null ? spot : base);
            }
            data.setLocation(story.id().toString(), id, GlobalPos.of(level.dimension(), at));
            LOTMCraft.LOGGER.info("[Story] Location '{}' was needed before it was ready: using {} for now, it keeps going in the background",
                    id, at.toShortString());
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
            if (locator != null) locator.release();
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
        out.put(id + ".min", new BlockPos(box.minX(), box.minY(), box.minZ()));
        out.put(id + ".max", new BlockPos(box.maxX(), box.maxY(), box.maxZ()));
    }

    public static Map<String, BoundingBox> footprints(MinecraftServer server, StoryDefinition story, net.minecraft.resources.ResourceKey<Level> dimension) {
        Map<String, GlobalPos> locs = StorySavedData.get(server).locations(story.id().toString());
        Map<String, BoundingBox> out = new LinkedHashMap<>();
        for (var e : locs.entrySet()) {
            String k = e.getKey();
            if (!k.endsWith(".min") || !e.getValue().dimension().equals(dimension)) continue;
            String owner = k.substring(0, k.length() - 4);
            GlobalPos max = locs.get(owner + ".max");
            if (max != null) out.put(owner, BoundingBox.fromCorners(e.getValue().pos(), max.pos()));
        }
        return out;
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
        return driestByNoise(level, base, size);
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

    private static int surface(Level level, int x, int z) {
        ChunkAccess chunk = level.getChunk(x >> 4, z >> 4);
        return chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
    }

    private static void spawnEntities(ServerLevel level, StoryLocationSpec spec, Map<String, BlockPos> points) {
        for (StoryLocationSpec.EntitySpec e : spec.entities) {
            BlockPos anchor = points.getOrDefault(spec.id + "." + e.at(), points.get(spec.id));
            if (anchor == null) continue;
            spawn(level, e.entity(), e.nbt(), anchor.getX() + 0.5 + e.dx(), anchor.getY() + e.dy(), anchor.getZ() + 0.5 + e.dz(), e.yaw(),
                    e.tag(), e.name().isEmpty() ? null : e.name().resolve(), e.invulnerable(), e.noAi(), true, e.snap());
        }
    }

    public static void syncName(Entity entity) {
        Component current = entity.getCustomName();
        if (current == null || entity.getTags().isEmpty() || entity.level().getServer() == null) return;
        StoryDefinition story = StoryManager.activeStory(entity.level().getServer());
        if (story == null) return;
        String text = current.getString();
        for (StoryLocationSpec spec : story.locations().values()) {
            for (StoryLocationSpec.EntitySpec e : spec.entities) {
                if (e.tag() == null || e.name().isEmpty() || !entity.getTags().contains(e.tag())) continue;
                Component wanted = e.name().resolve();
                if (!wanted.getString().equals(text)) continue;
                if (!wanted.equals(current)) entity.setCustomName(wanted);
                return;
            }
        }
    }

    public static @Nullable Entity spawn(ServerLevel level, ResourceLocation id, String snbt, double x, double y, double z, float yaw,
                                         @Nullable String tag, @Nullable Component name,
                                         boolean invulnerable, boolean noAi, boolean persistent) {
        return spawn(level, id, snbt, x, y, z, yaw, tag, name, invulnerable, noAi, persistent, null);
    }

    public static @Nullable Entity spawn(ServerLevel level, ResourceLocation id, String snbt, double x, double y, double z, float yaw,
                                         @Nullable String tag, @Nullable Component name,
                                         boolean invulnerable, boolean noAi, boolean persistent,
                                         @Nullable de.jakob.lotm.story.data.StorySnap snap) {
        CompoundTag nbt;
        try {
            nbt = TagParser.parseTag(snbt == null || snbt.isBlank() ? "{}" : snbt);
        } catch (Exception ex) {
            LOTMCraft.LOGGER.warn("[Story] Invalid entity nbt: {}", snbt);
            return null;
        }
        nbt.putString("id", id.toString());
        nbt.putLong("BornAt", level.getGameTime()); // story NPCs: standing vanish orders don't reach new arrivals
        if (noAi) nbt.putBoolean("NoAI", true);
        Entity entity = EntityType.loadEntityRecursive(nbt, level, en -> {
            double sx = x, sy = y, sz = z;
            de.jakob.lotm.story.data.StorySnap mode = snap != null ? snap : de.jakob.lotm.story.data.StorySnap.defaultFor(en);
            net.minecraft.world.phys.Vec3 fixed = mode.settle(level, en.getDimensions(en.getPose()), x, y, z);
            if (fixed != null) {
                LOTMCraft.LOGGER.debug("[Story] Snapped {} from ({}, {}, {}) to ({}, {}, {})", id, x, y, z, fixed.x, fixed.y, fixed.z);
                sx = fixed.x;
                sy = fixed.y;
                sz = fixed.z;
            }
            en.moveTo(sx, sy, sz, yaw, 0);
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

    private static final java.util.Set<String> REPAIRED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final java.util.Set<String> BUILTIN_POINTS = java.util.Set.of("center", "base", "front", "origin", "min", "max");

    public static void repairMarkersNear(net.minecraft.server.level.ServerPlayer player, StoryDefinition story, double range) {
        StorySavedData data = StorySavedData.get(player.server);
        ServerLevel level = player.serverLevel();
        for (var e : data.locations(story.id().toString()).entrySet()) {
            String key = e.getKey();
            int dot = key.indexOf('.');
            if (dot < 0 || BUILTIN_POINTS.contains(key.substring(dot + 1)) || REPAIRED.contains(key)) continue;
            GlobalPos g = e.getValue();
            if (!g.dimension().equals(level.dimension()) || g.pos().distSqr(player.blockPosition()) > range * range) continue;
            StoryLocationSpec spec = story.location(key.substring(0, dot));
            if (spec == null || spec.structure == null || !level.isLoaded(g.pos())) continue;
            REPAIRED.add(key);
            BlockState state = level.getBlockState(g.pos());
            if (state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || state.is(net.minecraft.tags.BlockTags.DIRT)
                    || state.is(net.minecraft.tags.BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY)
                    || state.is(Blocks.CALCITE) || state.is(Blocks.SANDSTONE) || state.is(Blocks.TUFF) || state.is(Blocks.DEEPSLATE)) {
                level.setBlock(g.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    public static boolean exists(MinecraftServer server, String tag) {
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                if (e.getTags().contains(tag) && !(e instanceof de.jakob.lotm.story.npc.StoryNpcEntity n && n.isVanishing())) return true;
            }
        }
        return false;
    }
}