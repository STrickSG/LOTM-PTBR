package de.jakob.lotm.dimension.forsaken_land.isle;

import net.minecraft.util.Mth;

public final class IsleWeather {

    private IsleWeather() {}

    private static final float EASE = 0.012f;

    private static volatile float previous;
    private static volatile float current;

    public static float storm(float partialTick) {
        return Mth.lerp(partialTick, previous, current);
    }

    public static float current() {
        return current;
    }

    public static void tick(float target) {
        previous = current;
        current = target > current ? Math.min(target, current + EASE) : Math.max(target, current - EASE * 2);
    }

    private static volatile float duskPrevious;
    private static volatile float duskCurrent;

    public static float dusk(float partialTick) {
        return Mth.lerp(partialTick, duskPrevious, duskCurrent);
    }

    public static void tickDusk(float target) {
        duskPrevious = duskCurrent;
        duskCurrent = target > duskCurrent ? Math.min(target, duskCurrent + 0.02f) : Math.max(target, duskCurrent - 0.02f);
    }

    public static void reset() {
        previous = current = 0f;
        duskPrevious = duskCurrent = 0f;
    }
}
