package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.entity.client.ability_entities.abyss_pathway.BloodClawGeometry;
import de.jakob.lotm.particle.ModParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Grim atmospheric wound particles (only on a hit on a block or creature; no marks on a miss):
 * soot and ink seep from the wounds, ash falls, blood drips from the lower ends, and once a second the wound
 * "shudders" - it throws out blood needles in both directions.
 */
final class BloodClawClient {
    private BloodClawClient() {}

    static void tick(BloodClawEntity e) {
        int mode = e.getHitMode();
        if (mode == 0) {
            return;
        }
        float age = e.tickCount;
        float open = BloodClawGeometry.openness(age, mode);
        if (open <= 0.05F) {
            return;
        }
        Level level = e.level();
        RandomSource rnd = level.getRandom();
        BloodClawGeometry.Frame f = BloodClawGeometry.frame(e, 1.0F);
        Vec3 n = f.n();
        float[] p = new float[2];

        // 1) soot seeps from the wounds
        for (int i = 0; i < 2; i++) {
            int k = rnd.nextInt(BloodClawGeometry.CLAWS);
            float pk = BloodClawGeometry.strike(k, age);
            if (pk <= 0.0F) {
                continue;
            }
            BloodClawGeometry.point(k, rnd.nextFloat() * pk, p);
            double side = rnd.nextBoolean() ? 1.0 : -1.0;
            Vec3 w = BloodClawGeometry.world(f, p[0], p[1], (float) (side * 0.03));
            level.addParticle(ModParticles.BLOOD_SOOT.get(), w.x, w.y, w.z,
                    n.x * side * 0.012, 0.005 + rnd.nextDouble() * 0.01, n.z * side * 0.012);
        }

        // 2) blood drips from the lower parts of the wounds; from the very tips - heavy drops (leave splats)
        if (e.tickCount % 2 == 0) {
            int k = rnd.nextInt(BloodClawGeometry.CLAWS);
            if (BloodClawGeometry.strike(k, age) >= 1.0F) {
                BloodClawGeometry.point(k, 0.7F + rnd.nextFloat() * 0.3F, p);
                Vec3 w = BloodClawGeometry.world(f, p[0], p[1], 0.0F);
                level.addParticle(ModParticles.BLOOD_SPIT.get(), w.x, w.y, w.z, 0.0, 0.0, 0.0);
            }
        }
        if (e.tickCount % 8 == 0) {
            int k = rnd.nextInt(BloodClawGeometry.CLAWS);
            if (BloodClawGeometry.strike(k, age) >= 1.0F) {
                BloodClawGeometry.point(k, 0.97F, p);
                Vec3 w = BloodClawGeometry.world(f, p[0], p[1], 0.0F);
                level.addParticle(ModParticles.BLOOD_DROP.get(), w.x, w.y, w.z, 0.0, -0.02, 0.0);
            }
        }

        // 3) ash and black ink drops
        if (rnd.nextFloat() < 0.25F) {
            int k = rnd.nextInt(BloodClawGeometry.CLAWS);
            if (BloodClawGeometry.strike(k, age) > 0.0F) {
                BloodClawGeometry.point(k, rnd.nextFloat(), p);
                Vec3 w = BloodClawGeometry.world(f, p[0], p[1], 0.0F);
                level.addParticle(ParticleTypes.ASH, w.x, w.y, w.z,
                        rnd.nextGaussian() * 0.01, -0.005, rnd.nextGaussian() * 0.01);
            }
        }
        if (rnd.nextFloat() < 0.1F) {
            int k = rnd.nextInt(BloodClawGeometry.CLAWS);
            if (BloodClawGeometry.strike(k, age) >= 1.0F) {
                BloodClawGeometry.point(k, 0.5F + rnd.nextFloat() * 0.5F, p);
                Vec3 w = BloodClawGeometry.world(f, p[0], p[1], 0.0F);
                level.addParticle(ParticleTypes.SQUID_INK, w.x, w.y, w.z, 0.0, -0.02, 0.0);
            }
        }

        // 4) wound shudder: needles on both sides of the slash plane
        if (e.tickCount % 24 == 12) {
            int k = rnd.nextInt(BloodClawGeometry.CLAWS);
            if (BloodClawGeometry.strike(k, age) >= 1.0F) {
                BloodClawGeometry.point(k, 0.2F + rnd.nextFloat() * 0.6F, p);
                Vec3 w = BloodClawGeometry.world(f, p[0], p[1], 0.0F);
                for (int i = 0; i < 6; i++) {
                    double side = i % 2 == 0 ? 1.0 : -1.0;
                    level.addParticle(ModParticles.BLOOD_STREAK.get(), w.x, w.y, w.z,
                            n.x * side * (0.12 + rnd.nextDouble() * 0.13) + rnd.nextGaussian() * 0.05,
                            n.y * side * (0.12 + rnd.nextDouble() * 0.13) + rnd.nextGaussian() * 0.05 + 0.03,
                            n.z * side * (0.12 + rnd.nextDouble() * 0.13) + rnd.nextGaussian() * 0.05);
                }
                level.addParticle(ModParticles.BLOOD_MIST.get(), w.x, w.y, w.z, 0.0, 0.03, 0.0);
            }
        }
    }
}
