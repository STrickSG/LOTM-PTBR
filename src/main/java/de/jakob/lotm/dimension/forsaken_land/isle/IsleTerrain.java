package de.jakob.lotm.dimension.forsaken_land.isle;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

import java.util.Arrays;

final class IsleTerrain implements DensityFunction {
    private static final double SLOPE = 0.1;

    private final DensityFunction vanilla;
    private final IsleShape shape;
    private final double offset;
    private final Columns columns;

    IsleTerrain(DensityFunction vanilla, IsleShape shape, double offset) {
        this(vanilla, shape, offset, null);
    }

    private IsleTerrain(DensityFunction vanilla, IsleShape shape, double offset, Columns columns) {
        this.vanilla = vanilla;
        this.shape = shape;
        this.offset = offset;
        this.columns = columns;
    }

    DensityFunction vanilla() {
        return vanilla;
    }

    @Override
    public double compute(FunctionContext ctx) {
        int x = ctx.blockX(), z = ctx.blockZ();
        if (!shape.affects(x, z)) return vanilla.compute(ctx);

        double weight, height;
        if (columns != null) {
            int i = (x & 15) | (z & 15) << 4;
            long key = (long) x << 32 | (z & 0xFFFFFFFFL);
            if (columns.keys[i] != key) {
                columns.keys[i] = key;
                columns.weights[i] = shape.weight(x, z);
                columns.heights[i] = columns.weights[i] > 0 ? shape.height(x, z) : 0;
            }
            weight = columns.weights[i];
            height = columns.heights[i];
        } else {
            weight = shape.weight(x, z);
            height = weight > 0 ? shape.height(x, z) : 0;
        }
        if (weight <= 0) return vanilla.compute(ctx);

        double own = Mth.clamp((height - offset - (ctx.blockY() + 0.5)) * SLOPE, -1.0, 1.0);
        if (weight >= 1) return own;
        return Mth.lerp(weight, vanilla.compute(ctx), own);
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new IsleTerrain(vanilla.mapAll(visitor), shape, offset, new Columns()));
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
        // only ever built at runtime around a live router, never serialized
        return KeyDispatchDataCodec.of(MapCodec.unit(this));
    }

    private static final class Columns {
        final long[] keys = new long[256];
        final double[] weights = new double[256];
        final double[] heights = new double[256];

        Columns() {
            Arrays.fill(keys, Long.MIN_VALUE);
        }
    }
}
