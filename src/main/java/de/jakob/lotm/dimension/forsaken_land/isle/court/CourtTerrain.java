package de.jakob.lotm.dimension.forsaken_land.isle.court;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

final class CourtTerrain implements DensityFunction {

    private static final double SLOPE = 0.1;

    private final DensityFunction vanilla;
    private final CourtFrame frame;
    private final SimplexNoise rough;

    CourtTerrain(DensityFunction vanilla, CourtFrame frame, SimplexNoise rough) {
        this.vanilla = vanilla;
        this.frame = frame;
        this.rough = rough;
    }

    DensityFunction vanilla() {
        return vanilla;
    }

    @Override
    public double compute(FunctionContext ctx) {
        int x = ctx.blockX(), z = ctx.blockZ();
        int cx = frame.courtX(x, z), cz = frame.courtZ(x, z);
        int top = CourtGround.top(cx, cz);
        if (top == 0) return vanilla.compute(ctx);
        if (CourtGround.inside(cx, cz)) return own(top + 1, ctx.blockY());
        double height = top + 1 - 2.5 * (0.5 + 0.5 * rough.getValue(x / 9.0, z / 9.0));
        return Math.max(vanilla.compute(ctx), own(height, ctx.blockY()));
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
        return visitor.apply(new CourtTerrain(vanilla.mapAll(visitor), frame, rough));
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
}
