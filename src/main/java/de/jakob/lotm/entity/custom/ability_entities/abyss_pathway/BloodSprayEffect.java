package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Standalone effect: a DIRECTIONAL blood splash (a fan of spray flying in one direction).
 * Independent of the clone - can be called from anywhere:
 *
 *   BloodSprayEffect.spawn(level, x, y, z, dirX, dirZ, 1.0, new BloodSprayEffect.Settings());
 *
 * x, y, z   - the point the splash comes from (y - feet/ground level)
 * dirX/dirZ - horizontal direction (not necessarily normalised)
 * power     - 0..1, wave strength (scales amount and reach); 1.0 - full strike
 * Settings  - all effect settings (cone angle, reach, density, etc.)
 */
public final class BloodSprayEffect {
    private BloodSprayEffect() {}

    /** Effect settings. Change the field values - no other code needs touching. */
    public static class Settings {
        /** Reach multiplier (1.0 = base, larger = farther). */
        public double reach = 1.6;
        /** Half the spread cone angle, in degrees. Smaller = narrow jet, larger = wide fan. */
        public double coneAngleDeg = 30.0;
        /** Number of splash sheets in the cone (the main "canvases" of spray). */
        public int sheets = 26;
        /** Extra long-range sheets strictly along the axis (central jet). */
        public int coreSheets = 8;
        /** Maximum start height of the sheets above the ground, in blocks. */
        public double sheetHeight = 1.4;
        /** Lift multiplier (how much the spray is thrown upward). */
        public double upward = 1.0;
        /** Number of flying drops. */
        public int drops = 160;
        /** Number of blood mist particles along the jet. */
        public int mist = 30;
        /** Number of splats landing on the ground along the jet. */
        public int splats = 70;
        /** Maximum distance at which splats land, in blocks. */
        public double splatDistance = 8.0;
    }

    public static void spawn(ServerLevel level, double x, double y, double z,
                             double dirX, double dirZ, double power, Settings s) {
        if (power <= 0.0) {
            return;
        }
        RandomSource rnd = level.getRandom();

        double len = Math.hypot(dirX, dirZ);
        if (len < 1.0E-6) {
            dirX = 1.0;
            dirZ = 0.0;
            len = 1.0;
        }
        dirX /= len;
        dirZ /= len;

        double base = Math.atan2(dirZ, dirX);
        double cone = Math.max(Math.toRadians(s.coneAngleDeg), 1.0E-3);
        double rm = s.reach * (0.6 + 0.4 * power);   // a weak wave strikes slightly closer

        // 1) Splash sheets (wide fans) within the cone. Closer to the axis - they fly farther.
        int sheets = s.sheets <= 0 ? 0 : Math.max(1, (int) (s.sheets * power));
        for (int i = 0; i < sheets; i++) {
            double off = (rnd.nextDouble() * 2.0 - 1.0) * cone;
            double axis = 1.0 - 0.5 * Math.abs(off) / cone;
            double ang = base + off;
            double r = (1.0 + rnd.nextDouble()) * rm * axis;
            double h = y + 0.05 + rnd.nextDouble() * s.sheetHeight;
            double up = s.upward * (0.5 + rnd.nextDouble() * 1.3);
            double cx = Math.cos(ang);
            double cz = Math.sin(ang);
            level.sendParticles(ModParticles.BLOOD_SPLASH.get(),
                    x + cx * 0.15, h, z + cz * 0.15, 0, cx * r, up, cz * r, 1.0);
        }

        // 2) Central jet: narrow long-range sheets strictly along the axis
        int core = (int) (s.coreSheets * power);
        for (int i = 0; i < core; i++) {
            double ang = base + (rnd.nextDouble() * 2.0 - 1.0) * cone * 0.25;
            double r = (1.5 + rnd.nextDouble() * 0.8) * rm;
            double h = y + 0.2 + rnd.nextDouble() * (s.sheetHeight * 0.8);
            double up = s.upward * (0.4 + rnd.nextDouble() * 0.9);
            double cx = Math.cos(ang);
            double cz = Math.sin(ang);
            level.sendParticles(ModParticles.BLOOD_SPLASH.get(),
                    x + cx * 0.15, h, z + cz * 0.15, 0, cx * r, up, cz * r, 1.0);
        }

        // 3) Drops: fly in the cone, fall and leave splats
        int drops = (int) (s.drops * power);
        for (int i = 0; i < drops; i++) {
            double off = (rnd.nextDouble() * 2.0 - 1.0) * cone;
            double axis = 1.0 - 0.4 * Math.abs(off) / cone;
            double ang = base + off;
            double hs = (0.4 + rnd.nextDouble() * 0.8) * rm * 0.8 * axis;
            double vy = (0.1 + rnd.nextDouble() * 0.6) * s.upward;
            level.sendParticles(ModParticles.BLOOD_DROP.get(),
                    x, y + 0.6 + rnd.nextDouble() * 0.8, z,
                    0, Math.cos(ang) * hs, vy, Math.sin(ang) * hs, 1.0);
        }

        // 4) Mist along the jet
        int mist = (int) (s.mist * power);
        for (int i = 0; i < mist; i++) {
            double ang = base + (rnd.nextDouble() * 2.0 - 1.0) * cone;
            double sp = 0.5 + rnd.nextDouble() * 0.6;
            level.sendParticles(ModParticles.BLOOD_MIST.get(),
                    x, y + 0.5 + rnd.nextDouble() * 1.0, z,
                    0, Math.cos(ang) * sp * rm, 0.1, Math.sin(ang) * sp * rm, 1.0);
        }

        // 5) Splats on the ground along the splash direction
        double perpX = -dirZ;
        double perpZ = dirX;
        int splats = (int) (s.splats * power);
        for (int i = 0; i < splats; i++) {
            double dist = 0.5 + Math.pow(rnd.nextDouble(), 1.3) * (s.splatDistance * rm / 1.6);
            double lateral = rnd.nextGaussian() * dist * Math.tan(cone) * 0.45;
            double px = x + dirX * dist + perpX * lateral;
            double pz = z + dirZ * dist + perpZ * lateral;
            double gy = groundY(level, px, y, pz);
            level.sendParticles(ModParticles.BLOOD_SPLAT.get(), px, gy + 0.02, pz, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** Height of the ground's top surface under the point (searching down from y+1.5, at most 6 blocks). */
    static double groundY(ServerLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Math.floor(x), Math.floor(y + 1.5), Math.floor(z));
        for (int i = 0; i < 8; i++) {
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                return pos.getY() + shape.max(Direction.Axis.Y);
            }
            pos.move(Direction.DOWN);
        }
        return y;
    }
}
