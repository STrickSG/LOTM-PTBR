package de.jakob.lotm.dimension.forsaken_land.chernobyl;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.util.ArrayList;
import java.util.List;

final class ChernobylRuins {

    private ChernobylRuins() {}

    static void add(StructurePiecesBuilder builder, Structure.GenerationContext ctx, ChernobylSites.Site site, ChernobylLayout layout) {
        RandomSource random = RandomSource.create(ctx.seed() ^ (long) site.centerX() * 341873128712L ^ (long) site.centerZ() * 132897987541L);
        int top = layout.maxCeiling();

        List<int[]> tall = new ArrayList<>(), low = new ArrayList<>(), edge = new ArrayList<>(), any = new ArrayList<>();
        for (int lx = 4; lx < layout.width - 4; lx += 4) {
            for (int lz = 4; lz < layout.depth - 4; lz += 4) {
                if (!layout.inFootprint(lx, lz) || nearEntrance(layout, lx, lz, 34)) continue;
                int depth = layout.depthInside(lx, lz);
                int[] spot = {lx, lz, depth};
                if (depth >= 2 && depth <= 6) edge.add(spot);
                if (depth < 8) continue;
                any.add(spot);
                if (layout.ceiling(lx, lz) >= top - 2) tall.add(spot); else if (layout.ceiling(lx, lz) <= top - 8) low.add(spot);
            }
        }
        List<int[]> used = new ArrayList<>();

        int[] stack = deepest(tall.isEmpty() ? any : tall);
        if (stack != null) {
            used.add(stack);
            int y = surface(ctx, site, stack) - 3;
            builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.STACK, wx(site, stack), y, wz(site, stack),
                    0, 46 + random.nextInt(10), random.nextLong()));
        }
        int[] shelter = farthest(low.isEmpty() ? any : low, used, 50);
        if (shelter != null) {
            used.add(shelter);
            int y = surface(ctx, site, shelter) - 4;
            int facing = site.worldFacing(layout.outX, layout.outZ);
            builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.SARCOPHAGUS, wx(site, shelter), y, wz(site, shelter),
                    facing, 0, random.nextLong()));
        }
        for (int i = 0; i < 5; i++) {
            int[] spot = pick(any, used, 30, random);
            if (spot == null) break;
            used.add(spot);
            builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.VENT, wx(site, spot), surface(ctx, site, spot) - 2,
                    wz(site, spot), random.nextInt(4), 5 + random.nextInt(8), random.nextLong()));
        }
        for (int i = 0; i < 2; i++) {
            int[] spot = pick(edge, used, 60, random);
            if (spot == null) break;
            used.add(spot);
            builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.PYLON, wx(site, spot), surface(ctx, site, spot) - 1,
                    wz(site, spot), random.nextInt(4), 0, random.nextLong()));
        }

        int[] tower = farthest(any, used, 42);
        if (tower != null) {
            used.add(tower);
            builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.COOLING_TOWER, wx(site, tower), surface(ctx, site, tower) - 3,
                    wz(site, tower), random.nextInt(4), 26 + random.nextInt(9), random.nextLong()));
            int[] crane = near(any, used, tower, 20, 34, random);
            if (crane != null) {
                used.add(crane);
                builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.CRANE, wx(site, crane), surface(ctx, site, crane) - 1,
                        wz(site, crane), random.nextInt(4), 30 + random.nextInt(8), random.nextLong()));
            }
        }
        int[] wheel = pick(edge.isEmpty() ? any : edge, used, 30, random);
        if (wheel != null) {
            used.add(wheel);
            builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.FERRIS_WHEEL, wx(site, wheel), surface(ctx, site, wheel) - 1,
                    wz(site, wheel), random.nextInt(4), 0, random.nextLong()));
        }
        for (int i = 0; i < 3; i++) {
            int[] spot = pick(any, used, 16, random);
            if (spot == null) break;
            used.add(spot);
            builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.SIGN, wx(site, spot), surface(ctx, site, spot) + 1,
                    wz(site, spot), random.nextInt(4), 0, random.nextLong()));
        }
        for (int i = 0; i < 3; i++) {
            int[] spot = pick(edge, used, 14, random);
            if (spot == null) break;
            builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.FENCE, wx(site, spot), surface(ctx, site, spot),
                    wz(site, spot), random.nextInt(4), 18 + random.nextInt(14), random.nextLong()));
        }

        int facing = site.worldFacing(layout.outX, layout.outZ);
        int ex = (int) Math.floor(layout.entranceX + layout.outX), ez = (int) Math.floor(layout.entranceZ + layout.outZ);
        builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.RUBBLE, site.worldX(ex, ez), site.baseY() + 1,
                site.worldZ(ex, ez), facing, 18, random.nextLong()));
        int along = 24;
        int mx = (int) Math.floor(layout.entranceX + layout.outX * along), mz = (int) Math.floor(layout.entranceZ + layout.outZ * along);
        int half = (int) (4.5 + 0.75 * along) - 3;
        builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.MOUTH, site.worldX(mx, mz), site.baseY() + 1,
                site.worldZ(mx, mz), facing, half, random.nextLong()));
        for (int s = -1; s <= 1; s += 2) {
            double sx = layout.entranceX + layout.outX * (along - 2) + layout.outZ * s * (half - 3);
            double sz = layout.entranceZ + layout.outZ * (along - 2) - layout.outX * s * (half - 3);
            builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.SIGN, site.worldX((int) sx, (int) sz), site.baseY() + 1,
                    site.worldZ((int) sx, (int) sz), facing, 0, random.nextLong()));
        }
        double tx = layout.entranceX + layout.outX * 12 + layout.outZ * 6, tz = layout.entranceZ + layout.outZ * 12 - layout.outX * 6;
        builder.addPiece(new ChernobylRuinPiece(ChernobylRuinPiece.Kind.TRUCK, site.worldX((int) tx, (int) tz), site.baseY() + 1,
                site.worldZ((int) tx, (int) tz), (facing + 1) % 4, 0, random.nextLong()));
    }

    private static int[] near(List<int[]> spots, List<int[]> used, int[] to, int min, int max, RandomSource random) {
        List<int[]> ok = new ArrayList<>();
        for (int[] s : spots) {
            double d = Math.hypot(s[0] - to[0], s[1] - to[1]);
            if (d >= min && d <= max && clearance(s, used) >= min) ok.add(s);
        }
        return ok.isEmpty() ? null : ok.get(random.nextInt(ok.size()));
    }

    private static boolean nearEntrance(ChernobylLayout layout, int lx, int lz, double reach) {
        double dx = lx - layout.entranceX, dz = lz - layout.entranceZ;
        return dx * dx + dz * dz < reach * reach;
    }

    private static int[] deepest(List<int[]> spots) {
        int[] best = null;
        for (int[] s : spots) if (best == null || s[2] > best[2]) best = s;
        return best;
    }

    private static int[] farthest(List<int[]> spots, List<int[]> used, int min) {
        int[] best = null;
        double bestScore = -1;
        for (int[] s : spots) {
            double d = clearance(s, used);
            if (d < min) continue;
            double score = s[2] * 4 + Math.min(d, 90);
            if (score > bestScore) { bestScore = score; best = s; }
        }
        return best;
    }

    private static int[] pick(List<int[]> spots, List<int[]> used, int min, RandomSource random) {
        List<int[]> free = new ArrayList<>();
        for (int[] s : spots) if (clearance(s, used) >= min) free.add(s);
        return free.isEmpty() ? null : free.get(random.nextInt(free.size()));
    }

    private static double clearance(int[] s, List<int[]> used) {
        double d = Double.MAX_VALUE;
        for (int[] u : used) d = Math.min(d, Math.hypot(s[0] - u[0], s[1] - u[1]));
        return d;
    }

    private static int wx(ChernobylSites.Site site, int[] spot) {
        return site.worldX(spot[0], spot[1]);
    }

    private static int wz(ChernobylSites.Site site, int[] spot) {
        return site.worldZ(spot[0], spot[1]);
    }

    private static int surface(Structure.GenerationContext ctx, ChernobylSites.Site site, int[] spot) {
        return ctx.chunkGenerator().getFirstOccupiedHeight(wx(site, spot), wz(site, spot), Heightmap.Types.OCEAN_FLOOR_WG,
                ctx.heightAccessor(), ctx.randomState());
    }
}
