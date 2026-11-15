package de.jakob.lotm.dimension.forsaken_land.chernobyl;

import com.mojang.logging.LogUtils;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.mixin.StructureTemplateAccessor;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ChernobylLayout {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final ResourceLocation TEMPLATE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "chernobyl");

    public static final int MARGIN = 90;
    private static final int COVER = 5;
    private static final double SLOPE = 0.62;

    public final int width, height, depth;
    private final boolean[] foot;
    private final int[] top;
    private final int[] ceiling;
    private final float[] hill;
    private final float[] distance;
    public final double entranceX, entranceZ;
    public final int entranceY, outX, outZ;

    private static volatile ChernobylLayout current;

    @Nullable
    public static ChernobylLayout get() {
        return current;
    }

    public static void load(StructureTemplateManager templates) {
        current = null;
        Optional<StructureTemplate> template = templates.get(TEMPLATE);
        if (template.isEmpty()) {
            LOGGER.warn("Chernobyl: template {} is missing, the structure will not generate", TEMPLATE);
            return;
        }
        try {
            current = new ChernobylLayout(template.get());
        } catch (Exception e) {
            LOGGER.error("Chernobyl: could not work out the template's shape", e);
        }
    }

    private ChernobylLayout(StructureTemplate template) {
        Vec3i size = template.getSize();
        width = size.getX();
        height = size.getY();
        depth = size.getZ();
        boolean[] solid = new boolean[width * height * depth];
        List<StructureTemplate.Palette> palettes = ((StructureTemplateAccessor) template).lotm$palettes();
        for (StructureTemplate.StructureBlockInfo info : palettes.get(0).blocks()) {
            BlockState s = info.state();
            if (s.isAir() || s.is(Blocks.STRUCTURE_VOID)) continue;
            solid[index(info.pos().getX(), info.pos().getY(), info.pos().getZ())] = true;
        }

        int[] top = new int[width * depth];
        boolean[] cols = new boolean[width * depth];
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                top[x * depth + z] = -1;
                for (int y = height - 1; y >= 0; y--) {
                    if (solid[index(x, y, z)]) {
                        top[x * depth + z] = y;
                        cols[x * depth + z] = true;
                        break;
                    }
                }
            }
        }

        boolean[] outside = new boolean[(width + 2) * (depth + 2)];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        outside[0] = true;
        queue.add(new int[]{0, 0});
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int a = c[0] + d[0], b = c[1] + d[1];
                if (a < 0 || b < 0 || a >= width + 2 || b >= depth + 2 || outside[a * (depth + 2) + b]) continue;
                boolean built = a >= 1 && b >= 1 && a <= width && b <= depth && cols[(a - 1) * depth + (b - 1)];
                if (built) continue;
                outside[a * (depth + 2) + b] = true;
                queue.add(new int[]{a, b});
            }
        }
        foot = new boolean[width * depth];
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) foot[x * depth + z] = !outside[(x + 1) * (depth + 2) + (z + 1)];
        }

        int[] t = new int[width * depth];
        for (int i = 0; i < t.length; i++) t[i] = foot[i] ? Math.max(top[i], 0) : -1;
        int[] best = new int[width * depth];
        java.util.Arrays.fill(best, Integer.MAX_VALUE);
        for (int z = 0; z < depth; z++) {
            int run = -1;
            for (int x = 0; x < width; x++) { run = foot[x * depth + z] ? Math.max(run, t[x * depth + z]) : -1; best[x * depth + z] = Math.min(best[x * depth + z], run); }
            run = -1;
            for (int x = width - 1; x >= 0; x--) { run = foot[x * depth + z] ? Math.max(run, t[x * depth + z]) : -1; best[x * depth + z] = Math.min(best[x * depth + z], run); }
        }
        for (int x = 0; x < width; x++) {
            int run = -1;
            for (int z = 0; z < depth; z++) { run = foot[x * depth + z] ? Math.max(run, t[x * depth + z]) : -1; best[x * depth + z] = Math.min(best[x * depth + z], run); }
            run = -1;
            for (int z = depth - 1; z >= 0; z--) { run = foot[x * depth + z] ? Math.max(run, t[x * depth + z]) : -1; best[x * depth + z] = Math.min(best[x * depth + z], run); }
        }
        this.top = top;
        ceiling = new int[width * depth];
        for (int i = 0; i < ceiling.length; i++) ceiling[i] = foot[i] ? Math.max(t[i], best[i]) : -1;

        List<int[]> holes = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (!foot[x * depth + z] || !cols[x * depth + z]) continue;
                int[] out = outwards(x, z);
                if (out == null) continue;
                for (int y = 1; y < top[x * depth + z]; y++) {
                    if (!solid[index(x, y, z)]) holes.add(new int[]{x, y, z, out[0], out[1]});
                }
            }
        }
        int[] e = largestCluster(holes);
        if (e != null) {
            entranceX = e[0] + 0.5;
            entranceZ = e[2] + 0.5;
            entranceY = e[1];
            outX = e[3];
            outZ = e[4];
        } else {
            entranceX = width - 0.5;
            entranceZ = depth / 2.0;
            entranceY = 1;
            outX = 1;
            outZ = 0;
            LOGGER.warn("Chernobyl: found no broken wall, leaving the middle of the east side open");
        }

        int gw = width + 2 * MARGIN, gd = depth + 2 * MARGIN;
        hill = new float[gw * gd];
        java.util.Arrays.fill(hill, -1000f);
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (!foot[x * depth + z]) continue;
                int c = 0, n = 0;
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        int a = x + dx, b = z + dz;
                        if (a < 0 || b < 0 || a >= width || b >= depth || !foot[a * depth + b]) continue;
                        c += ceiling[a * depth + b];
                        n++;
                    }
                }
                float smooth = c / (float) n;
                hill[(x + MARGIN) * gd + (z + MARGIN)] = Math.max(smooth, ceiling[x * depth + z]) + COVER;
            }
        }
        float diag = (float) (SLOPE * Math.sqrt(2));
        float straight = (float) SLOPE;
        for (int pass = 0; pass < 2; pass++) {
            for (int x = 0; x < gw; x++) {
                for (int z = 0; z < gd; z++) {
                    float h = hill[x * gd + z];
                    if (x > 0) h = Math.max(h, hill[(x - 1) * gd + z] - straight);
                    if (z > 0) h = Math.max(h, hill[x * gd + z - 1] - straight);
                    if (x > 0 && z > 0) h = Math.max(h, hill[(x - 1) * gd + z - 1] - diag);
                    if (x > 0 && z < gd - 1) h = Math.max(h, hill[(x - 1) * gd + z + 1] - diag);
                    hill[x * gd + z] = h;
                }
            }
            for (int x = gw - 1; x >= 0; x--) {
                for (int z = gd - 1; z >= 0; z--) {
                    float h = hill[x * gd + z];
                    if (x < gw - 1) h = Math.max(h, hill[(x + 1) * gd + z] - straight);
                    if (z < gd - 1) h = Math.max(h, hill[x * gd + z + 1] - straight);
                    if (x < gw - 1 && z < gd - 1) h = Math.max(h, hill[(x + 1) * gd + z + 1] - diag);
                    if (x < gw - 1 && z > 0) h = Math.max(h, hill[(x + 1) * gd + z - 1] - diag);
                    hill[x * gd + z] = h;
                }
            }
        }
        distance = new float[gw * gd];
        for (int x = 0; x < gw; x++) {
            for (int z = 0; z < gd; z++) {
                int lx = x - MARGIN, lz = z - MARGIN;
                distance[x * gd + z] = inFootprint(lx, lz) ? 0 : 1e6f;
            }
        }
        float d2 = (float) Math.sqrt(2);
        for (int pass = 0; pass < 2; pass++) {
            for (int x = 0; x < gw; x++) {
                for (int z = 0; z < gd; z++) {
                    float d = distance[x * gd + z];
                    if (x > 0) d = Math.min(d, distance[(x - 1) * gd + z] + 1);
                    if (z > 0) d = Math.min(d, distance[x * gd + z - 1] + 1);
                    if (x > 0 && z > 0) d = Math.min(d, distance[(x - 1) * gd + z - 1] + d2);
                    if (x > 0 && z < gd - 1) d = Math.min(d, distance[(x - 1) * gd + z + 1] + d2);
                    distance[x * gd + z] = d;
                }
            }
            for (int x = gw - 1; x >= 0; x--) {
                for (int z = gd - 1; z >= 0; z--) {
                    float d = distance[x * gd + z];
                    if (x < gw - 1) d = Math.min(d, distance[(x + 1) * gd + z] + 1);
                    if (z < gd - 1) d = Math.min(d, distance[x * gd + z + 1] + 1);
                    if (x < gw - 1 && z < gd - 1) d = Math.min(d, distance[(x + 1) * gd + z + 1] + d2);
                    if (x < gw - 1 && z > 0) d = Math.min(d, distance[(x + 1) * gd + z - 1] + d2);
                    distance[x * gd + z] = d;
                }
            }
        }
        LOGGER.info("Chernobyl: {}x{}x{} template, entrance at {} {} facing {} {}", width, height, depth,
                entranceX, entranceZ, outX, outZ);
    }

    private int[] outwards(int x, int z) {
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int a = x + d[0], b = z + d[1];
            if (a < 0 || b < 0 || a >= width || b >= depth || !foot[a * depth + b]) return d;
        }
        return null;
    }

    private static int[] largestCluster(List<int[]> cells) {
        java.util.Map<Long, int[]> byPos = new java.util.HashMap<>();
        for (int[] c : cells) byPos.put(key(c[0], c[1], c[2]), c);
        java.util.Set<Long> seen = new java.util.HashSet<>();
        List<int[]> bestCluster = null;
        for (int[] c : cells) {
            if (!seen.add(key(c[0], c[1], c[2]))) continue;
            List<int[]> cluster = new ArrayList<>();
            ArrayDeque<int[]> q = new ArrayDeque<>();
            q.add(c);
            while (!q.isEmpty()) {
                int[] u = q.poll();
                cluster.add(u);
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                    long k = key(u[0] + dx, u[1] + dy, u[2] + dz);
                    int[] v = byPos.get(k);
                    if (v != null && seen.add(k)) q.add(v);
                }
            }
            if (bestCluster == null || cluster.size() > bestCluster.size()) bestCluster = cluster;
        }
        if (bestCluster == null) return null;
        double sx = 0, sz = 0;
        int minY = Integer.MAX_VALUE;
        for (int[] u : bestCluster) { sx += u[0]; sz += u[2]; minY = Math.min(minY, u[1]); }
        int[] first = bestCluster.get(0);
        return new int[]{(int) Math.floor(sx / bestCluster.size()), minY, (int) Math.floor(sz / bestCluster.size()), first[3], first[4]};
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0xFFFFF) << 40 | ((long) y & 0xFFFFF) << 20 | ((long) z & 0xFFFFF);
    }

    private int index(int x, int y, int z) {
        return (x * height + y) * depth + z;
    }

    public boolean inFootprint(int x, int z) {
        return x >= 0 && z >= 0 && x < width && z < depth && foot[x * depth + z];
    }

    public int top(int x, int z) {
        return x >= 0 && z >= 0 && x < width && z < depth ? top[x * depth + z] : -1;
    }

    public int ceiling(int x, int z) {
        return x >= 0 && z >= 0 && x < width && z < depth ? ceiling[x * depth + z] : -1;
    }

    public float hill(int x, int z) {
        int gx = x + MARGIN, gz = z + MARGIN;
        int gd = depth + 2 * MARGIN;
        if (gx < 0 || gz < 0 || gx >= width + 2 * MARGIN || gz >= gd) return -1000f;
        return hill[gx * gd + gz];
    }

    public int depthInside(int x, int z) {
        if (!inFootprint(x, z)) return 0;
        int d = 0;
        while (d < 64 && inFootprint(x + d + 1, z) && inFootprint(x - d - 1, z) && inFootprint(x, z + d + 1) && inFootprint(x, z - d - 1)) d++;
        return d;
    }

    public int maxCeiling() {
        int m = 0;
        for (int c : ceiling) m = Math.max(m, c);
        return m;
    }

    public float distance(int x, int z) {
        int gx = x + MARGIN, gz = z + MARGIN;
        int gd = depth + 2 * MARGIN;
        if (gx < 0 || gz < 0 || gx >= width + 2 * MARGIN || gz >= gd) return 1e6f;
        return distance[gx * gd + gz];
    }

    public float cutting(double x, double z) {
        double rx = x - entranceX, rz = z - entranceZ;
        double along = rx * outX + rz * outZ;
        if (along < 0.5) return Float.MAX_VALUE;
        double side = Math.abs(rx * outZ - rz * outX);
        double half = 4.5 + 0.75 * along;
        return (float) (Math.max(0, (side - half) * 1.3) + Math.max(0, along - 26) * 0.9);
    }
}
