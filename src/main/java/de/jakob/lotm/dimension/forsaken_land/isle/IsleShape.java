package de.jakob.lotm.dimension.forsaken_land.isle;

import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame;
import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtGround;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import static de.jakob.lotm.dimension.forsaken_land.isle.IsleGeometry.*;

public final class IsleShape {

    public static final int SEA_SURFACE = 63;
    private static final double SEA_DEPTH = 33;
    private static final int COURT_MARGIN = 6;

    public enum Kind { ISLE, SEA, COURT }

    private final IsleGeometry geo;
    private final CourtFrame court;
    private final SimplexNoise coast;
    private final SimplexNoise coves;
    private final SimplexNoise hills;
    private final SimplexNoise detail;
    private final SimplexNoise floor;
    private final SimplexNoise stacks;
    private final SimplexNoise edge;

    public IsleShape(IsleGeometry geo, long seed) {
        this.geo = geo;
        this.court = CourtFrame.of(geo);
        RandomSource random = RandomSource.create(seed ^ 0x5F0E5A1E15L);
        this.coast = new SimplexNoise(random);
        this.coves = new SimplexNoise(random);
        this.hills = new SimplexNoise(random);
        this.detail = new SimplexNoise(random);
        this.floor = new SimplexNoise(random);
        this.stacks = new SimplexNoise(random);
        this.edge = new SimplexNoise(random);
    }

    public IsleGeometry geometry() {
        return geo;
    }

    public boolean affects(int x, int z) {
        long dx = x - geo.centerX(), dz = z - geo.centerZ();
        return dx * dx + dz * dz < (long) BLEND_END * BLEND_END;
    }

    public double weight(int x, int z) {
        double r = geo.distance(x, z);
        return 1 - smooth((r - BLEND_START) / (BLEND_END - BLEND_START));
    }

    public double inland(double x, double z) {
        double rc = ISLE_RADIUS
                + COAST_VARIATION * fbm(coast, x / 260.0, z / 260.0, 3)
                + 14 * coves.getValue(x / 55.0, z / 55.0);
        return rc - geo.distance(x, z);
    }

    public double height(double x, double z) {
        double natural = natural(x, z);
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int cx = court.courtX(bx, bz), cz = court.courtZ(bx, bz);
        int top = CourtGround.top(cx, cz);
        if (top == 0) return natural;
        if (CourtGround.inside(cx, cz)) return top + 1;
        double rough = 0.5 + 0.5 * detail.getValue(x / 9.0, z / 9.0);
        return Math.max(natural, top + 1 - 2.5 * rough);
    }

    private double natural(double x, double z) {
        double t = inland(x, z);
        if (t >= 0) {
            double beach = 2.5 * smooth(t / 10.0);
            double rise = smooth((t - 6) / 90.0);
            double ridge = Math.pow(0.5 + 0.5 * fbm(hills, x / 150.0, z / 150.0, 3), 1.5);
            double bumps = 2.2 * fbm(detail, x / 32.0, z / 32.0, 2) * smooth((t - 3) / 25.0);
            return SEA_SURFACE + beach + rise * (6 + 30 * ridge) + bumps;
        }
        double deep = smooth(-t / 70.0);
        double sea = SEA_SURFACE - SEA_DEPTH * deep + 4 * deep * fbm(floor, x / 90.0, z / 90.0, 2);
        return sea + seaStack(x, z);
    }

    private double seaStack(double x, double z) {
        double r = geo.distance(x, z);
        double ring = smooth((r - (WALL_OUTER + 30)) / 40.0) * (1 - smooth((r - (STORM_RADIUS - 140)) / 100.0));
        if (ring <= 0) return 0;
        double side = geo.corridorOffset(x, z);
        if (!Double.isNaN(side)) ring *= smooth((Math.abs(side) - 70) / 30.0);
        if (ring <= 0) return 0;
        double v = (stacks.getValue(x / 70.0, z / 70.0) - 0.66) / 0.34;
        if (v <= 0) return 0;
        double jag = 1 + 0.3 * detail.getValue(x / 6.0, z / 6.0);
        return ring * Math.pow(Math.min(v, 1), 0.35) * 60 * jag;
    }

    public Kind kind(double x, double z) {
        double dx = x - geo.centerX(), dz = z - geo.centerZ();
        double r2 = dx * dx + dz * dz;
        double outer = BLEND_END;
        if (r2 > outer * outer) return null;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int cx = court.courtX(bx, bz), cz = court.courtZ(bx, bz);
        if (CourtGround.near(cx, cz, COURT_MARGIN)) return Kind.COURT;
        if (cx < 0 && CourtGround.top(cx, cz) >= SEA_SURFACE) return Kind.ISLE;
        if (r2 < (double) WALL_INNER * WALL_INNER) return inland(x, z) > -5 ? Kind.ISLE : Kind.SEA;
        double r = Math.sqrt(r2);
        return r < BLEND_END - 45 + 40 * edge.getValue(x / 200.0, z / 200.0) ? Kind.SEA : null;
    }

    public boolean isIsleGround(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int cx = court.courtX(bx, bz), cz = court.courtZ(bx, bz);
        if (CourtGround.near(cx, cz, COURT_MARGIN)) return false;
        if (cx < 0 && CourtGround.top(cx, cz) >= SEA_SURFACE) return true;
        return geo.distance(x, z) < WALL_INNER && inland(x, z) > -5;
    }

    private static double fbm(SimplexNoise noise, double x, double z, int octaves) {
        double sum = 0, amp = 1, norm = 0, freq = 1;
        for (int i = 0; i < octaves; i++) {
            sum += amp * noise.getValue(x * freq + i * 31.7, z * freq - i * 17.3);
            norm += amp;
            amp *= 0.5;
            freq *= 2;
        }
        return sum / norm;
    }

    static double smooth(double t) {
        if (t <= 0) return 0;
        if (t >= 1) return 1;
        return t * t * (3 - 2 * t);
    }
}
