package de.jakob.lotm.dimension.forsaken_land.chernobyl;

import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class ChernobylSites {

    private ChernobylSites() {}

    public static final int SPACING = 140;
    public static final int SEPARATION = 70;
    public static final int SALT = 1986_0426;
    public static final RandomSpreadStructurePlacement PLACEMENT =
            new RandomSpreadStructurePlacement(SPACING, SEPARATION, RandomSpreadType.LINEAR, SALT);

    private static final double INLAND = -0.11;
    private static final int SEA_LEVEL = 63;

    public record Site(int originX, int baseY, int originZ, Rotation rotation, int centerX, int centerZ) {

        public int worldX(int lx, int lz) {
            return originX + switch (rotation) {
                case NONE -> lx;
                case CLOCKWISE_90 -> -lz;
                case CLOCKWISE_180 -> -lx;
                case COUNTERCLOCKWISE_90 -> lz;
            };
        }

        public int worldZ(int lx, int lz) {
            return originZ + switch (rotation) {
                case NONE -> lz;
                case CLOCKWISE_90 -> lx;
                case CLOCKWISE_180 -> -lz;
                case COUNTERCLOCKWISE_90 -> -lx;
            };
        }

        public int worldFacing(int dx, int dz) {
            int wx = worldX(dx, dz) - originX, wz = worldZ(dx, dz) - originZ;
            if (Math.abs(wx) > Math.abs(wz)) return wx > 0 ? 3 : 1;
            return wz > 0 ? 0 : 2;
        }

        public int localX(int x, int z) {
            int dx = x - originX, dz = z - originZ;
            return switch (rotation) {
                case NONE -> dx;
                case CLOCKWISE_90 -> dz;
                case CLOCKWISE_180 -> -dx;
                case COUNTERCLOCKWISE_90 -> -dz;
            };
        }

        public int localZ(int x, int z) {
            int dx = x - originX, dz = z - originZ;
            return switch (rotation) {
                case NONE -> dz;
                case CLOCKWISE_90 -> -dx;
                case CLOCKWISE_180 -> -dz;
                case COUNTERCLOCKWISE_90 -> dx;
            };
        }
    }

    private record Install(RandomState random, long seed, DensityFunction vanillaFinal, DensityFunction continents,
                           DensityFunction ridges, @Nullable CourtFrame court) {}

    private static volatile Install install;
    private static final Map<Long, Optional<Site>> SITES = new ConcurrentHashMap<>();

    static void install(RandomState random, long seed, DensityFunction vanillaFinal, DensityFunction continents,
                        DensityFunction ridges, @Nullable CourtFrame court) {
        SITES.clear();
        install = new Install(random, seed, vanillaFinal, continents, ridges, court);
    }

    public static void reset() {
        install = null;
        SITES.clear();
    }

    public static boolean isFor(RandomState random) {
        Install in = install;
        return in != null && in.random == random;
    }

    @Nullable
    public static Site siteAt(ChunkPos start) {
        Install in = install;
        ChernobylLayout layout = ChernobylLayout.get();
        if (in == null || layout == null) return null;
        ChunkPos candidate = PLACEMENT.getPotentialStructureChunk(in.seed, start.x, start.z);
        if (!candidate.equals(start)) return null;
        return SITES.computeIfAbsent(start.toLong(), k -> Optional.ofNullable(compute(in, layout, start))).orElse(null);
    }

    @Nullable
    public static Site near(int x, int z) {
        Install in = install;
        ChernobylLayout layout = ChernobylLayout.get();
        if (in == null || layout == null) return null;
        int reach = Math.max(layout.width, layout.depth) / 2 + ChernobylLayout.MARGIN + 16;
        int cx = x >> 4, cz = z >> 4;
        int rx0 = Math.floorDiv((x - reach) >> 4, SPACING), rx1 = Math.floorDiv((x + reach) >> 4, SPACING);
        int rz0 = Math.floorDiv((z - reach) >> 4, SPACING), rz1 = Math.floorDiv((z + reach) >> 4, SPACING);
        for (int rx = rx0; rx <= rx1; rx++) {
            for (int rz = rz0; rz <= rz1; rz++) {
                ChunkPos start = PLACEMENT.getPotentialStructureChunk(in.seed, rx * SPACING, rz * SPACING);
                if (Math.abs(start.x - cx) * 16 > reach + 16 || Math.abs(start.z - cz) * 16 > reach + 16) continue;
                Site site = siteAt(start);
                if (site != null) return site;
            }
        }
        return null;
    }

    public static boolean onHill(int x, int z) {
        Site site = near(x, z);
        ChernobylLayout layout = ChernobylLayout.get();
        return site != null && layout != null && layout.hill(site.localX(x, z), site.localZ(x, z)) > 3;
    }

    private static Site compute(Install in, ChernobylLayout layout, ChunkPos start) {
        int cx = start.getMiddleBlockX(), cz = start.getMiddleBlockZ();
        int halfW = layout.width / 2, halfD = layout.depth / 2;
        int reach = Math.max(halfW, halfD) + ChernobylLayout.MARGIN;
        if (cx + reach > ForsakenLand.FOG_BARRIER_X - ForsakenLand.FOG_BARRIER_FADE - 64) return null;
        if (in.court != null && in.court.distance(cx, cz) < reach + 140) return null;

        int[][] probes = {{0, 0}, {-halfW, -halfD}, {halfW, -halfD}, {-halfW, halfD}, {halfW, halfD}};
        for (int[] p : probes) {
            if (in.continents.compute(new DensityFunction.SinglePointContext(cx + p[0], 0, cz + p[1])) < INLAND) return null;
        }

        int[] heights = new int[9];
        int n = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) heights[n++] = surface(in.vanillaFinal, cx + i * halfW / 2, cz + j * halfD / 2);
        }
        Arrays.sort(heights);
        int baseY = Math.max(heights[4], SEA_LEVEL + 2);

        Rotation rotation = Rotation.values()[(int) Math.floorMod(in.seed * 31 + start.toLong() * 0x9E3779B97F4A7C15L >>> 7, 4L)];
        int ox = halfW, oz = halfD;
        int rx, rz;
        switch (rotation) {
            case CLOCKWISE_90 -> { rx = -oz; rz = ox; }
            case CLOCKWISE_180 -> { rx = -ox; rz = -oz; }
            case COUNTERCLOCKWISE_90 -> { rx = oz; rz = -ox; }
            default -> { rx = ox; rz = oz; }
        }
        return new Site(cx - rx, baseY, cz - rz, rotation, cx, cz);
    }

    private static int surface(DensityFunction finalDensity, int x, int z) {
        for (int y = 200; y > 0; y--) {
            if (finalDensity.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) return y;
        }
        return SEA_LEVEL;
    }
}
