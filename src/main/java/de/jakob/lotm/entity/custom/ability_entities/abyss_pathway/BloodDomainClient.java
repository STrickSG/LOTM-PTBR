package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.particle.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * Client side of the area: every tick it spawns boiling blood particles.
 * Everything is computed locally on the client (no particle packets from the server needed) and only near the player.
 */
final class BloodDomainClient {
    private BloodDomainClient() {}

    /** No particles are created farther than this distance from the player. */
    private static final double SPAWN_DISTANCE = 40.0;

    static void tick(BloodDomainEntity e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Level level = e.level();
        RandomSource rnd = level.getRandom();

        float age = e.tickCount;
        float vis = e.visibility(age);
        float radius = BloodDomainEntity.RADIUS * e.growth(age);

        if (radius < 0.5F || vis <= 0.0F) {
            return;
        }

        double px = mc.player.getX();
        double pz = mc.player.getZ();
        double[] p = new double[2];

        // Bubbles: the main boiling effect (they pop into ripples and splashes)
        int bubbles = Math.round(14 * vis);
        for (int i = 0; i < bubbles; i++) {
            if (point(e, radius, rnd, px, pz, p)) {
                level.addParticle(ModParticles.BLOOD_BUBBLE.get(), p[0], e.surfaceY(p[0], p[1]) + 0.05, p[1],
                        0.0, 0.0, 0.0);
            }
        }

        // Ripples without bubbles
        for (int i = 0; i < 2; i++) {
            if (point(e, radius, rnd, px, pz, p)) {
                level.addParticle(ModParticles.BLOOD_RIPPLE.get(), p[0], e.surfaceY(p[0], p[1]) + 0.05, p[1],
                        0.0, 0.0, 0.0);
            }
        }

        // Blood steam above the surface
        int steam = Math.round(3 * vis);
        for (int i = 0; i < steam; i++) {
            if (point(e, radius, rnd, px, pz, p)) {
                level.addParticle(ModParticles.BLOOD_MIST.get(), p[0], e.surfaceY(p[0], p[1]) + 0.2, p[1],
                        0.0, 0.15, 0.0);
            }
        }

        // Bursts: from time to time blood shoots up in a fountain
        if (e.tickCount % 12 == 0 && point(e, radius, rnd, px, pz, p)) {
            double gy = e.surfaceY(p[0], p[1]) + 0.05;
            int drops = Math.round(8 * vis);
            for (int i = 0; i < drops; i++) {
                level.addParticle(ModParticles.BLOOD_SPIT.get(), p[0], gy, p[1],
                        rnd.nextGaussian() * 0.05, 0.30 + rnd.nextDouble() * 0.30, rnd.nextGaussian() * 0.05);
            }
            level.addParticle(ModParticles.BLOOD_RIPPLE.get(), p[0], gy, p[1], 0.0, 0.0, 0.0);
        }
        // Rare big splash fan
        if (e.tickCount % 24 == 0 && rnd.nextFloat() < 0.7F && point(e, radius, rnd, px, pz, p)) {
            double gy = e.surfaceY(p[0], p[1]) + 0.05;
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            level.addParticle(ModParticles.BLOOD_SPLASH.get(), p[0], gy, p[1],
                    Math.cos(ang) * 0.3, 0.9, Math.sin(ang) * 0.3);
        }
    }

    /** Random point inside the current circle, not too far from the player. The result is written to out[0..1]. */
    private static boolean point(BloodDomainEntity e, float radius, RandomSource rnd,
                                 double px, double pz, double[] out) {
        for (int attempt = 0; attempt < 3; attempt++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double rad = radius * Math.sqrt(rnd.nextDouble());
            double x = e.getX() + Math.cos(ang) * rad;
            double z = e.getZ() + Math.sin(ang) * rad;
            double dx = x - px;
            double dz = z - pz;
            if (dx * dx + dz * dz < SPAWN_DISTANCE * SPAWN_DISTANCE) {
                out[0] = x;
                out[1] = z;
                return true;
            }
        }
        return false;
    }
}
