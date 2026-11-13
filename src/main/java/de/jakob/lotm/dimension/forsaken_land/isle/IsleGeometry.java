package de.jakob.lotm.dimension.forsaken_land.isle;

import net.minecraft.util.Mth;

public record IsleGeometry(int centerX, int centerZ, float gapAngle) {

    public static final int ISLE_RADIUS = 340;
    public static final int COAST_VARIATION = 55;
    public static final int WALL_INNER = 440;
    public static final int WALL_OUTER = 480;
    public static final int GAP_HALF_WIDTH = 40;
    public static final int STORM_RADIUS = 1000;
    public static final int BLEND_START = 1050;
    public static final int BLEND_END = 1300;

    private static final double EPS = 0.05;

    public enum Zone { INSIDE, GAP, WALL, OUTSIDE }

    public int quarter() {
        return Math.floorMod(Math.round(gapAngle / Mth.HALF_PI), 4);
    }

    public static float snap(float angle) {
        return Math.floorMod(Math.round(angle / Mth.HALF_PI), 4) * Mth.HALF_PI;
    }

    public double gapX() {
        int q = quarter();
        return q == 0 ? 1 : q == 2 ? -1 : 0;
    }

    public double gapZ() {
        int q = quarter();
        return q == 1 ? 1 : q == 3 ? -1 : 0;
    }

    public double distance(double x, double z) {
        double dx = x - centerX, dz = z - centerZ;
        return Math.sqrt(dx * dx + dz * dz);
    }

    public Zone zone(double x, double z) {
        double dx = x - centerX, dz = z - centerZ;
        double r2 = dx * dx + dz * dz;
        if (r2 <= (double) WALL_INNER * WALL_INNER) return Zone.INSIDE;
        if (r2 >= (double) WALL_OUTER * WALL_OUTER) return Zone.OUTSIDE;
        return inCorridor(dx, dz) ? Zone.GAP : Zone.WALL;
    }

    private boolean inCorridor(double dx, double dz) {
        double gx = gapX(), gz = gapZ();
        double along = dx * gx + dz * gz;
        double side = -dx * gz + dz * gx;
        return along > 0 && Math.abs(side) < GAP_HALF_WIDTH;
    }

    public double corridorOffset(double x, double z) {
        double dx = x - centerX, dz = z - centerZ;
        double gx = gapX(), gz = gapZ();
        if (dx * gx + dz * gz <= 0) return Double.NaN;
        return -dx * gz + dz * gx;
    }

    public double penetration(double x, double z) {
        if (zone(x, z) != Zone.WALL) return 0;
        double r = distance(x, z);
        double depth = Math.min(r - WALL_INNER, WALL_OUTER - r);
        double side = corridorOffset(x, z);
        if (!Double.isNaN(side)) depth = Math.min(depth, Math.abs(side) - GAP_HALF_WIDTH);
        return depth;
    }

    public double wallDistance(double x, double z) {
        Zone zone = zone(x, z);
        if (zone == Zone.WALL) return 0;
        double r = distance(x, z);
        double radial = zone == Zone.OUTSIDE ? r - WALL_OUTER : zone == Zone.INSIDE ? WALL_INNER - r : 0;
        double side = corridorOffset(x, z);
        if (Double.isNaN(side) || Math.abs(side) >= GAP_HALF_WIDTH) return radial;
        double sideways = GAP_HALF_WIDTH - Math.abs(side);
        return zone == Zone.GAP ? sideways : Math.sqrt(radial * radial + sideways * sideways);
    }

    public float storm(double x, double z) {
        double r = distance(x, z);
        float f = (float) ((r - (STORM_RADIUS - 60)) / 220.0);
        f = Mth.clamp(f, 0f, 1f);
        return 1f - f * f * (3f - 2f * f);
    }

    public double[] pushOut(double x, double z, Zone from) {
        if (zone(x, z) != Zone.WALL) return null;
        double dx = x - centerX, dz = z - centerZ;
        if (from == Zone.GAP) {
            double gx = gapX(), gz = gapZ();
            double along = dx * gx + dz * gz;
            double side = Math.copySign(GAP_HALF_WIDTH - EPS, -dx * gz + dz * gx);
            return new double[]{centerX + along * gx - side * gz, centerZ + along * gz + side * gx};
        }
        double r = Math.max(Math.sqrt(dx * dx + dz * dz), 1e-6);
        double target = from == Zone.INSIDE ? WALL_INNER - EPS : WALL_OUTER + EPS;
        return new double[]{centerX + dx / r * target, centerZ + dz / r * target};
    }
}
