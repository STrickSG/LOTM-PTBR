package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylLayout;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites;
import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame;
import de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.data.StoryLocationSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class StoryAnchors {

    public static final String NAMES = "forsaken_arrival, forsaken_court, chernobyl, berserk_sea, isle_gap";
    private static final Set<String> ALL = Set.of("forsaken_arrival", "forsaken_court", "chernobyl", "berserk_sea", "isle_gap");
    private static final Set<String> OVERWORLD = Set.of("berserk_sea", "isle_gap");
    private static final int SEA_RADIUS = 800;
    private static final int GAP_RADIUS = CourtFrame.INNER + CourtFrame.LENGTH - 6;
    private static final int CHERNOBYL_SEARCH = 6000;

    private static final Map<String, ChernobylSites.Site> SITES = new HashMap<>();
    private static int[] deepest;

    private StoryAnchors() {}

    public static boolean isAnchor(String name) {
        return ALL.contains(name);
    }

    public static String dimension(String anchor) {
        return OVERWORLD.contains(anchor) ? "minecraft:overworld" : "lotmcraft:forsaken_land";
    }

    public static @Nullable BlockPos position(MinecraftServer server, StoryDefinition story, ServerLevel level, StoryLocationSpec spec) {
        if (OVERWORLD.contains(spec.anchor)) return seaPosition(server, story, level, spec);
        CourtFrame frame = ForsakenCourt.frame();
        BlockPos arrival = frame == null ? new BlockPos(0, 0, 0)
                : new BlockPos(frame.worldX(-28, CourtFrame.WIDTH / 2), 0, frame.worldZ(-28, CourtFrame.WIDTH / 2));
        return switch (spec.anchor) {
            case "forsaken_arrival" -> offset(arrival, spec);
            case "forsaken_court" -> offset(frame == null ? arrival
                    : new BlockPos(frame.worldX(CourtFrame.LENGTH / 2, CourtFrame.WIDTH / 2), 0, frame.worldZ(CourtFrame.LENGTH / 2, CourtFrame.WIDTH / 2)), spec);
            case "chernobyl" -> {
                BlockPos near = arrival;
                if (spec.near != null) {
                    GlobalPos g = StoryLocations.get(server, story, spec.near);
                    if (g != null) near = g.pos();
                }
                ChernobylSites.Site site = nearestSite(level, near);
                ChernobylLayout layout = ChernobylLayout.get();
                if (site == null || layout == null) {
                    LOTMCraft.LOGGER.warn("[Story] Location '{}': no Chernobyl within {} blocks of {}", spec.id, CHERNOBYL_SEARCH, near.toShortString());
                    yield offset(near.offset(900, 0, 900), spec);
                }
                SITES.put(spec.id, site);
                double lx = layout.entranceX + layout.outX * 10, lz = layout.entranceZ + layout.outZ * 10;
                yield new BlockPos(site.worldX((int) Math.floor(lx), (int) Math.floor(lz)), 0, site.worldZ((int) Math.floor(lx), (int) Math.floor(lz)));
            }
            default -> null;
        };
    }

    private static BlockPos seaPosition(MinecraftServer server, StoryDefinition story, ServerLevel level, StoryLocationSpec spec) {
        int sea = level.getSeaLevel();
        var isle = de.jakob.lotm.dimension.forsaken_land.isle.ForsakenIsle.state();
        if (isle == null) {
            BlockPos near = level.getSharedSpawnPos();
            if (spec.near != null) {
                GlobalPos g = StoryLocations.get(server, story, spec.near);
                if (g != null) near = g.pos();
            }
            LOTMCraft.LOGGER.warn("[Story] Location '{}': this world has no Forsaken Isle; using a stand-in spot", spec.id);
            return offset(new BlockPos(near.getX(), sea, near.getZ() + ("isle_gap".equals(spec.anchor) ? 1900 : 1700)), spec);
        }
        var geo = isle.geometry();
        int radius = "berserk_sea".equals(spec.anchor) ? SEA_RADIUS : GAP_RADIUS;
        int x = (int) Math.floor(geo.centerX() + geo.gapX() * radius);
        int z = (int) Math.floor(geo.centerZ() + geo.gapZ() * radius);
        return offset(new BlockPos(x, sea, z), spec);
    }

    private static BlockPos offset(BlockPos p, StoryLocationSpec spec) {
        return p.offset((int) Math.floor(spec.dx), 0, (int) Math.floor(spec.dz));
    }

    public static void extraPoints(ServerLevel level, StoryLocationSpec spec, BlockPos base, Map<String, BlockPos> out) {
        if (!"chernobyl".equals(spec.anchor)) return;
        ChernobylSites.Site site = SITES.get(spec.id);
        ChernobylLayout layout = ChernobylLayout.get();
        if (site == null || layout == null) {
            for (String m : new String[]{".entrance", ".center", ".deep"}) out.put(spec.id + m, base);
            return;
        }
        int ex = (int) Math.floor(layout.entranceX), ez = (int) Math.floor(layout.entranceZ);
        out.put(spec.id + ".entrance", world(site, ex, layout.entranceY, ez));
        out.put(spec.id + ".center", new BlockPos(site.centerX(), site.baseY() + 1, site.centerZ()));
        int[] deep = deepest(level, layout);
        out.put(spec.id + ".deep", deep == null ? world(site, ex, layout.entranceY, ez) : world(site, deep[0], deep[1], deep[2]));
    }

    private static BlockPos world(ChernobylSites.Site site, int lx, int ly, int lz) {
        return new BlockPos(site.worldX(lx, lz), site.baseY() + ly, site.worldZ(lx, lz));
    }

    private static @Nullable ChernobylSites.Site nearestSite(ServerLevel level, BlockPos near) {
        int span = ChernobylSites.SPACING * 16;
        int r = CHERNOBYL_SEARCH / span + 1;
        int rx0 = Math.floorDiv(near.getX() >> 4, ChernobylSites.SPACING), rz0 = Math.floorDiv(near.getZ() >> 4, ChernobylSites.SPACING);
        ChernobylSites.Site best = null;
        double bestD = Double.MAX_VALUE;
        for (int rx = rx0 - r; rx <= rx0 + r; rx++) {
            for (int rz = rz0 - r; rz <= rz0 + r; rz++) {
                ChunkPos start = ChernobylSites.PLACEMENT.getPotentialStructureChunk(level.getSeed(), rx * ChernobylSites.SPACING, rz * ChernobylSites.SPACING);
                ChernobylSites.Site site = ChernobylSites.siteAt(start);
                if (site == null) continue;
                double d = Math.hypot(site.centerX() - near.getX(), site.centerZ() - near.getZ());
                if (d < bestD && d <= CHERNOBYL_SEARCH) {
                    bestD = d;
                    best = site;
                }
            }
        }
        return best;
    }

    private static synchronized int @Nullable [] deepest(ServerLevel level, ChernobylLayout layout) {
        if (deepest != null) return deepest;
        Optional<StructureTemplate> template = level.getStructureManager().get(ChernobylLayout.TEMPLATE);
        if (template.isEmpty()) return null;
        int w = layout.width, h = layout.height, d = layout.depth;
        boolean[] solid = new boolean[w * h * d];
        var palettes = ((de.jakob.lotm.util.mixin.StructureTemplateAccessor) template.get()).lotm$palettes();
        for (StructureTemplate.StructureBlockInfo info : palettes.get(0).blocks()) {
            BlockState s = info.state();
            if (s.isAir() || s.is(Blocks.STRUCTURE_VOID) || !s.blocksMotion()) continue;
            solid[(info.pos().getX() * h + info.pos().getY()) * d + info.pos().getZ()] = true;
        }
        int sx = Math.min(w - 1, Math.max(0, (int) Math.floor(layout.entranceX)));
        int sz = Math.min(d - 1, Math.max(0, (int) Math.floor(layout.entranceZ)));
        int sy = Math.min(h - 2, Math.max(1, layout.entranceY));
        int[] dist = new int[w * h * d];
        java.util.Arrays.fill(dist, -1);
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{sx, sy, sz});
        dist[(sx * h + sy) * d + sz] = 0;
        int[] best = {sx, sy, sz};
        int bestDist = 0;
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            int cd = dist[(c[0] * h + c[1]) * d + c[2]];
            if (cd > bestDist && solidAt(solid, w, h, d, c[0], c[1] - 1, c[2])) {
                bestDist = cd;
                best = c;
            }
            for (int[] st : steps) {
                for (int dy = -1; dy <= 1; dy++) {
                    int nx = c[0] + st[0], ny = c[1] + dy, nz = c[2] + st[1];
                    if (nx < 0 || nz < 0 || nx >= w || nz >= d || ny < 1 || ny >= h - 1) continue;
                    int idx = (nx * h + ny) * d + nz;
                    if (dist[idx] >= 0 || solid[idx] || solid[idx + d] || !solidAt(solid, w, h, d, nx, ny - 1, nz)) continue;
                    dist[idx] = cd + 1;
                    queue.add(new int[]{nx, ny, nz});
                }
            }
        }
        deepest = best;
        return deepest;
    }

    private static boolean solidAt(boolean[] solid, int w, int h, int d, int x, int y, int z) {
        return x >= 0 && z >= 0 && y >= 0 && x < w && y < h && z < d && solid[(x * h + y) * d + z];
    }

    public static void reset() {
        SITES.clear();
        deepest = null;
    }
}
