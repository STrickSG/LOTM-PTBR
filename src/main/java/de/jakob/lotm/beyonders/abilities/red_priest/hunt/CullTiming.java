package de.jakob.lotm.beyonders.abilities.red_priest.hunt;

/**
 * Cull's two-circle timing, shared by the server (damage) and the client (drawing), so both agree on the rings.
 * <p>
 * Every marked enemy runs its own cycle: the big ring closes on the small one ({@link #CLOSE} ticks), both rings
 * overlap for {@link #HOLD} ticks (a perfect strike), then the big ring opens again ({@link #OPEN} ticks). A cycle
 * starts at a per-target offset and restarts whenever the Red Priest lands a hit on that target.
 */
public final class CullTiming {

    public static final int CLOSE = 34;
    public static final int HOLD = 5;
    public static final int OPEN = 7;
    public static final int CYCLE = CLOSE + HOLD + OPEN;

    public static final int LENIENCY = 3;

    public static final float SMALL_RING = 0.38f;
    public static final float BIG_RING = 2.3f;

    private CullTiming() {
    }

    public static long defaultStart(int entityId) {
        int h = entityId * 0x9E3779B1;
        h ^= h >>> 15;
        return -Math.floorMod(h, CYCLE);
    }

    public static float closeness(double time, long start) {
        double t = floorMod(time - start, CYCLE);
        if (t < CLOSE) return (float) Math.pow(t / CLOSE, 1.35);
        if (t < CLOSE + HOLD) return 1f;
        return 0f;
    }

    public static float openness(double time, long start) {
        double t = floorMod(time - start, CYCLE);
        if (t < CLOSE) return 1f - (float) Math.pow(t / CLOSE, 1.35);
        if (t < CLOSE + HOLD) return 0f;
        double k = (t - CLOSE - HOLD) / OPEN;
        return (float) (k * k * (3 - 2 * k));
    }

    public static boolean perfect(float closeness) {
        return closeness >= 0.97f;
    }

    public static float maxMultiplier(int sequence) {
        return switch (Math.max(0, Math.min(5, sequence))) {
            case 5 -> 1.8f;
            case 4 -> 1.95f;
            case 3 -> 2.1f;
            case 2 -> 2.25f;
            case 1 -> 2.4f;
            default -> 2.6f;
        };
    }

    public static final float MIN_MULTIPLIER = 0.85f;

    public static float multiplier(float closeness, int sequence) {
        float max = maxMultiplier(sequence);
        if (perfect(closeness)) return max;
        return MIN_MULTIPLIER + (max - MIN_MULTIPLIER) * closeness * closeness;
    }

    private static double floorMod(double value, int mod) {
        double r = value % mod;
        return r < 0 ? r + mod : r;
    }
}
