package de.jakob.lotm.dimension.forsaken_land.chernobyl;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.Arrays;

final class ChernobylTerrain implements DensityFunction {

    private static final double SLOPE = 0.1;
    private static final int NONE = 0, INSIDE = 1, AROUND = 2;

    private final DensityFunction vanilla;
    private final SimplexNoise rough;
    private final Columns columns;

    ChernobylTerrain(DensityFunction vanilla, SimplexNoise rough) {
        this(vanilla, rough, null);
    }

    private ChernobylTerrain(DensityFunction vanilla, SimplexNoise rough, Columns columns) {
        this.vanilla = vanilla;
        this.rough = rough;
        this.columns = columns;
    }

    DensityFunction vanilla() {
        return vanilla;
    }

    @Override
    public double compute(FunctionContext ctx) {
        int x = ctx.blockX(), z = ctx.blockZ();
        int mode;
        double hill, cut;
        if (columns != null) {
            int i = (x & 15) | (z & 15) << 4;
            long key = (long) x << 32 | (z & 0xFFFFFFFFL);
            if (columns.keys[i] != key) {
                columns.keys[i] = key;
                column(x, z, columns, i);
            }
            mode = columns.modes[i];
            hill = columns.hills[i];
            cut = columns.cuts[i];
        } else {
            Columns one = new Columns();
            column(x, z, one, 0);
            mode = one.modes[0];
            hill = one.hills[0];
            cut = one.cuts[0];
            if (mode != NONE) {
                int y = ctx.blockY();
                double natural = vanilla.compute(ctx);
                double v = Math.max(natural, own(hill, y));
                if (cut < Double.MAX_VALUE) v = Math.min(v, own(cut, y));
                return Mth.lerp(one.weights[0], natural, v);
            }
        }
        if (mode == NONE) return vanilla.compute(ctx);
        int y = ctx.blockY();
        double natural = vanilla.compute(ctx);
        double v = Math.max(natural, own(hill, y));
        if (cut < Double.MAX_VALUE) v = Math.min(v, own(cut, y));
        double weight = columns != null ? columns.weights[(x & 15) | (z & 15) << 4] : weightAt(x, z);
        return weight >= 1 ? v : Mth.lerp(weight, natural, v);
    }

    private static final double BLEND_FROM = 46, BLEND_TO = ChernobylLayout.MARGIN - 4;

    private double weightAt(int x, int z) {
        ChernobylSites.Site site = ChernobylSites.near(x, z);
        ChernobylLayout layout = ChernobylLayout.get();
        if (site == null || layout == null) return 0;
        return blend(layout.distance(site.localX(x, z), site.localZ(x, z)));
    }

    private static double blend(double distance) {
        double t = Mth.clamp((distance - BLEND_FROM) / (BLEND_TO - BLEND_FROM), 0, 1);
        return 1 - t * t * (3 - 2 * t);
    }

    private void column(int x, int z, Columns out, int i) {
        out.weights[i] = 0;
        out.modes[i] = NONE;
        out.cuts[i] = Double.MAX_VALUE;
        ChernobylSites.Site site = ChernobylSites.near(x, z);
        ChernobylLayout layout = ChernobylLayout.get();
        if (site == null || layout == null) return;
        int lx = site.localX(x, z), lz = site.localZ(x, z);
        float h = layout.hill(lx, lz);
        if (h < -60) return;
        double floor = site.baseY() + 1;
        boolean inside = layout.inFootprint(lx, lz);
        double noise = 0.5 + 0.5 * rough.getValue(x / 11.0, z / 11.0);
        double swell = rough.getValue(x / 70.0 + 31.7, z / 70.0 - 17.3) + 0.5 * rough.getValue(x / 31.0 - 9.1, z / 31.0 + 4.4);
        out.modes[i] = inside ? INSIDE : AROUND;
        out.weights[i] = blend(layout.distance(lx, lz));
        double fade = Math.min(1.0, layout.distance(lx, lz) / 20.0);
        double over = noise + 2.5 * Math.max(0, swell);
        double free = 2.5 * noise - 1.0 + 7.0 * swell;
        out.hills[i] = floor + h + over + (free - over) * fade;
        float cut = layout.cutting(lx + 0.5, lz + 0.5);
        if (cut < Float.MAX_VALUE) out.cuts[i] = floor + cut;
    }

    private static double own(double height, int y) {
        return Mth.clamp((height - (y + 0.5)) * SLOPE, -1.0, 1.0);
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ChernobylTerrain(vanilla.mapAll(visitor), rough, new Columns()));
    }

    @Override
    public double minValue() {
        return Math.min(vanilla.minValue(), -1.0);
    }

    @Override
    public double maxValue() {
        return Math.max(vanilla.maxValue(), 1.0);
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return KeyDispatchDataCodec.of(MapCodec.unit(this));
    }

    private static final class Columns {
        final long[] keys = new long[256];
        final int[] modes = new int[256];
        final double[] hills = new double[256];
        final double[] cuts = new double[256];
        final double[] weights = new double[256];

        Columns() {
            Arrays.fill(keys, Long.MIN_VALUE);
        }
    }
}
