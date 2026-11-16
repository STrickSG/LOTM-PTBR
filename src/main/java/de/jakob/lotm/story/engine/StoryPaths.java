package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.data.StoryPathSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StoryPaths {

    private static final TicketType<ChunkPos> TICKET = TicketType.create("lotmcraft_story_path", Comparator.comparingLong(ChunkPos::toLong));
    private static final int SEGMENT = 24;
    private static final int LOOKAHEAD = 4;
    private static final long BUDGET_NANOS = 6_000_000L;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static @Nullable PathJob job;
    private static final Set<String> failed = new HashSet<>();

    private StoryPaths() {}

    public static void tick(MinecraftServer server, StoryDefinition story) {
        StorySavedData data = StorySavedData.get(server);
        if (job != null) {
            if (job.story != story) {
                job.release();
                job = null;
                return;
            }
            try {
                if (job.tick(data)) job = null;
            } catch (Exception e) {
                LOTMCraft.LOGGER.error("[Story] Path '{}' failed", job.spec.id, e);
                failed.add(job.spec.id);
                job.release();
                job = null;
            }
            return;
        }
        if (server.getTickCount() % 20 != 0) return;
        String storyId = story.id().toString();
        for (StoryPathSpec spec : story.paths().values()) {
            if (data.isPathDone(storyId, spec.id) || failed.contains(spec.id)) continue;
            StoryPathSpec.Style style = story.pathStyle(spec);
            GlobalPos from = StoryLocations.peek(server, story, spec.from);
            GlobalPos to = StoryLocations.peek(server, story, spec.to);
            if (style == null || from == null || to == null || !from.dimension().equals(to.dimension())) {
                if (style == null) failed.add(spec.id);
                continue;
            }
            ServerLevel level = server.getLevel(from.dimension());
            if (level == null) continue;
            job = new PathJob(story, spec, style, level, from.pos(), to.pos());
            LOTMCraft.LOGGER.info("[Story] Building path '{}' ({} steps)", spec.id, job.route.size());
            return;
        }
    }

    public static void clear() {
        if (job != null) job.release();
        job = null;
        failed.clear();
    }

    private static final class PathJob {
        final StoryDefinition story;
        final StoryPathSpec spec;
        final StoryPathSpec.Style style;
        final ServerLevel level;
        final RandomSource random;
        final List<int[]> route;
        final int[] heights;
        final boolean[] bridge;
        int next;
        int prevY = Integer.MIN_VALUE;
        final List<ChunkPos> tickets = new ArrayList<>();
        boolean loading;
        final long started = System.currentTimeMillis();

        PathJob(StoryDefinition story, StoryPathSpec spec, StoryPathSpec.Style style, ServerLevel level, BlockPos from, BlockPos to) {
            this.story = story;
            this.spec = spec;
            this.style = style;
            this.level = level;
            this.random = RandomSource.create(spec.seed);
            this.route = route(from, to);
            this.heights = new int[route.size()];
            this.bridge = new boolean[route.size()];
            java.util.Arrays.fill(heights, Integer.MIN_VALUE);
        }

        private List<int[]> route(BlockPos from, BlockPos to) {
            double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            List<int[]> out = new ArrayList<>();
            if (len < 1) return out;
            double ux = dx / len, uz = dz / len;
            double sx = from.getX() + ux * spec.trimFrom, sz = from.getZ() + uz * spec.trimFrom;
            double l = len - spec.trimFrom - spec.trimTo;
            if (l <= 2) return out;
            double px = -uz, pz = ux;
            double phase1 = random.nextDouble() * Math.PI * 2, phase2 = random.nextDouble() * Math.PI * 2;
            int steps = (int) Math.ceil(l * 2);
            int lx = Integer.MIN_VALUE, lz = Integer.MIN_VALUE;
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                double d = t * l;
                double w = style.wiggle * Math.sin(Math.PI * t)
                        * (0.65 * Math.sin(2 * Math.PI * d / style.wavelength + phase1) + 0.35 * Math.sin(2 * Math.PI * d / (style.wavelength * 0.37) + phase2));
                int x = (int) Math.floor(sx + ux * d + px * w), z = (int) Math.floor(sz + uz * d + pz * w);
                if (x == lx && z == lz) continue;
                if (lx != Integer.MIN_VALUE && x != lx && z != lz) out.add(new int[]{x, lz}); // keep it 4-connected
                out.add(new int[]{x, z});
                lx = x;
                lz = z;
            }
            return out;
        }

        boolean tick(StorySavedData data) {
            if (next >= route.size()) {
                finish(data);
                return true;
            }
            int end = Math.min(route.size(), next + SEGMENT);
            if (!loading) {
                requestChunks(next, Math.min(route.size(), end + LOOKAHEAD));
                loading = true;
                return false;
            }
            for (ChunkPos cp : tickets) if (level.getChunkSource().getChunkNow(cp.x, cp.z) == null) return false;
            long deadline = System.nanoTime() + BUDGET_NANOS;
            while (next < end) {
                buildStep(next++);
                if (System.nanoTime() > deadline) return false;
            }
            release();
            loading = false;
            return false;
        }

        private void requestChunks(int from, int to) {
            release();
            Set<Long> seen = new HashSet<>();
            int reach = style.width / 2 + 4;
            for (int i = from; i < to; i++) {
                int[] p = route.get(i);
                for (int ox = -reach; ox <= reach; ox += reach) {
                    for (int oz = -reach; oz <= reach; oz += reach) {
                        ChunkPos cp = new ChunkPos((p[0] + ox) >> 4, (p[1] + oz) >> 4);
                        if (seen.add(cp.toLong())) {
                            tickets.add(cp);
                            level.getChunkSource().addRegionTicket(TICKET, cp, 0, cp);
                        }
                    }
                }
            }
        }

        void release() {
            for (ChunkPos cp : tickets) level.getChunkSource().removeRegionTicket(TICKET, cp, 0, cp);
            tickets.clear();
        }

        private int ground(int x, int z) {
            return level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
        }

        private boolean water(int x, int y, int z) {
            return !level.getBlockState(new BlockPos(x, y, z)).getFluidState().isEmpty();
        }

        private int raw(int i) {
            if (heights[i] == Integer.MIN_VALUE) {
                int[] p = route.get(i);
                int g = ground(p[0], p[1]);
                bridge[i] = water(p[0], g, p[1]);
                heights[i] = bridge[i] ? g + 1 : g;
            }
            return heights[i];
        }

        private void buildStep(int i) {
            int[] p = route.get(i);
            int sum = 0, n = 0;
            for (int k = Math.max(0, i - 3); k <= Math.min(route.size() - 1, i + 3); k++) {
                sum += raw(k);
                n++;
            }
            int y = Math.round(sum / (float) n);
            if (bridge[i]) y = Math.max(y, raw(i));
            if (prevY != Integer.MIN_VALUE) y = Math.max(prevY - 1, Math.min(prevY + 1, y));
            prevY = y;

            double half = style.width / 2.0;
            int r = (int) Math.ceil(half) + 1;
            for (int ox = -r; ox <= r; ox++) {
                for (int oz = -r; oz <= r; oz++) {
                    double d = Math.sqrt(ox * ox + oz * oz);
                    int x = p[0] + ox, z = p[1] + oz;
                    if (d <= half) placeRoad(x, y, z, bridge[i]);
                    else if (d <= half + 1) placeEdge(x, y, z, bridge[i]);
                }
            }
            if (bridge[i] && style.support != null && i % 4 == 0) support(p[0], y - 1, p[1]);
            if (style.lamps != null && i > 0 && i % style.lamps.spacing() == 0) lamp(i, y);
            for (StoryPathSpec.Feature f : style.features) {
                if (i > 0 && i % f.spacing() == f.spacing() / 2 && random.nextDouble() < f.chance()) feature(f, i, y);
            }
        }

        private void placeRoad(int x, int y, int z, boolean onBridge) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
            BlockState current = level.getBlockState(pos);
            boolean overWater = onBridge || !current.getFluidState().isEmpty() || water(x, y - 1, z);
            BlockState block = overWater && style.deck != null ? style.deck.pick(random) : style.blocks.pick(random);
            level.setBlock(pos, block, FLAGS);
            int terrain = ground(x, z);
            for (int yy = y + 1; yy <= y + style.clearHeight; yy++) {
                pos.setY(yy);
                BlockState s = level.getBlockState(pos);
                if (s.isAir()) continue;
                boolean soft = s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS)
                        || !s.getFluidState().isEmpty();
                if (soft || terrain - y <= style.maxCut) level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            }
            if (overWater) return; // bridges stand on their supports
            for (int yy = y - 1; yy >= y - 6; yy--) {
                pos.setY(yy);
                BlockState s = level.getBlockState(pos);
                if (!(s.isAir() || s.canBeReplaced())) break;
                level.setBlock(pos, style.foundation, FLAGS);
            }
        }

        private void placeEdge(int x, int y, int z, boolean onBridge) {
            BlockPos pos = new BlockPos(x, y, z);
            if (onBridge || !level.getBlockState(pos).getFluidState().isEmpty() || water(x, y - 1, z)) {
                if (style.rail != null && !level.getBlockState(pos).isSolid()) {
                    level.setBlock(pos, style.deck != null ? style.deck.pick(random) : style.blocks.pick(random), FLAGS);
                    level.setBlock(pos.above(), style.rail, Block.UPDATE_ALL);
                }
                return;
            }
            if (style.edge == null) return;
            int g = ground(x, z) - 1;
            if (Math.abs(g - y) > 1) return;
            BlockPos at = new BlockPos(x, g, z);
            BlockState s = level.getBlockState(at);
            if (s.isAir() || !s.getFluidState().isEmpty()) return;
            level.setBlock(at, style.edge.pick(random), FLAGS);
            BlockState above = level.getBlockState(at.above());
            if (above.canBeReplaced() && !above.isAir() && above.getFluidState().isEmpty()) level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), FLAGS);
        }

        private void support(int x, int y, int z) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
            for (int k = 0; k < 40; k++) {
                BlockState s = level.getBlockState(pos);
                if (!(s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty())) break;
                level.setBlock(pos, style.support, FLAGS);
                pos.move(0, -1, 0);
            }
        }

        private double[] side(int i) {
            int[] a = route.get(Math.max(0, i - 3)), b = route.get(Math.min(route.size() - 1, i + 3));
            double dx = b[0] - a[0], dz = b[1] - a[1];
            double len = Math.max(1e-6, Math.sqrt(dx * dx + dz * dz));
            return new double[]{-dz / len, dx / len};
        }

        private void lamp(int i, int pathY) {
            int[] p = route.get(i);
            double[] s = side(i);
            double sign = (i / style.lamps.spacing()) % 2 == 0 ? 1 : -1;
            double off = style.width / 2.0 + 1.5;
            int x = (int) Math.floor(p[0] + s[0] * off * sign + 0.5), z = (int) Math.floor(p[1] + s[1] * off * sign + 0.5);
            int g = ground(x, z);
            if (water(x, g - 1, z) || Math.abs(g - (pathY + 1)) > 2) return;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, g, z);
            for (int h = 0; h < style.lamps.height(); h++) {
                level.setBlock(pos, style.lamps.post(), Block.UPDATE_ALL);
                pos.move(0, 1, 0);
            }
            level.setBlock(pos, style.lamps.top(), Block.UPDATE_ALL);
        }

        private void feature(StoryPathSpec.Feature f, int i, int pathY) {
            StructureTemplate template = level.getStructureManager().get(f.structure()).orElse(null);
            if (template == null) return;
            int[] p = route.get(i);
            double[] s = side(i);
            double sign = random.nextBoolean() ? 1 : -1;
            Vec3i size = template.getSize();
            double off = style.width / 2.0 + f.offset() + Math.max(size.getX(), size.getZ()) / 2.0;
            int cx = (int) Math.floor(p[0] + s[0] * off * sign), cz = (int) Math.floor(p[1] + s[1] * off * sign);
            // Face the path: the template's front (north, -z) should point back towards the road.
            double fx = -s[0] * sign, fz = -s[1] * sign;
            Rotation rotation = Math.abs(fx) > Math.abs(fz) ? (fx > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90)
                    : (fz > 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE);
            BlockPos pivot = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
            int floor = ground(cx, cz);
            if (water(cx, floor, cz)) return;
            BlockPos origin = new BlockPos(cx - pivot.getX(), floor + 1 - f.groundLevel(), cz - pivot.getZ());
            StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setRotationPivot(pivot)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
            var box = template.getBoundingBox(settings, origin);
            if (f.blend()) {
                int margin = Math.max(0, Math.min(f.blendMargin(), (int) Math.floor(f.offset()) - 1));
                int x0 = box.minX() - margin, x1 = box.maxX() + margin, z0 = box.minZ() - margin, z1 = box.maxZ() + margin;
                StoryTerrainBlend.Column[][] natural = new StoryTerrainBlend.Column[x1 - x0 + 1][z1 - z0 + 1];
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) natural[x - x0][z - z0] = StoryTerrainBlend.sample(level, x, z);
                }
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        StoryTerrainBlend.shape(level, box, x, z, floor, margin, natural[x - x0][z - z0], style.foundation);
                    }
                }
                template.placeInWorld(level, origin, origin, settings, random, Block.UPDATE_CLIENTS);
                for (int x = box.minX(); x <= box.maxX(); x++) {
                    for (int z = box.minZ(); z <= box.maxZ(); z++) {
                        StoryTerrainBlend.dress(level, box, x, z, floor, natural[x - x0][z - z0], random);
                    }
                }
                return;
            }
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    for (int y = floor + 1; y <= box.maxY() + 3; y++) {
                        BlockPos at = new BlockPos(x, y, z);
                        if (!level.getBlockState(at).isAir()) level.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS);
                    }
                    for (int y = floor; y >= floor - 5; y--) {
                        BlockPos at = new BlockPos(x, y, z);
                        BlockState st = level.getBlockState(at);
                        if (!(st.isAir() || st.canBeReplaced() || !st.getFluidState().isEmpty())) break;
                        level.setBlock(at, style.foundation, FLAGS);
                    }
                }
            }
            template.placeInWorld(level, origin, origin, settings, random, Block.UPDATE_CLIENTS);
        }

        private void finish(StorySavedData data) {
            release();
            data.setPathDone(story.id().toString(), spec.id, true);
            LOTMCraft.LOGGER.info("[Story] Path '{}' finished in {} ms", spec.id, System.currentTimeMillis() - started);
        }
    }
}
