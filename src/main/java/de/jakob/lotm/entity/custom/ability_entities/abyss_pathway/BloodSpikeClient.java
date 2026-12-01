package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.particle.ModParticles;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class BloodSpikeClient {
    private BloodSpikeClient() {}

    static void tick(BloodSpikeEntity e) {
        int flight = e.getFlightTicks();
        if (flight <= 0) {
            return;
        }
        Level level = e.level();
        RandomSource rnd = level.getRandom();
        Vec3 start = e.position();
        Vec3 d = e.targetVec().subtract(start);
        double dist = d.length();
        if (dist < 0.05) {
            return;
        }
        Vec3 dir = d.scale(1.0 / dist);

        if (e.tickCount <= flight) {
            float prev = e.travel(e.tickCount - 1);
            float cur = e.travel(e.tickCount);
            int n = Math.max(1, (int) Math.ceil((cur - prev) / 1.0F));
            for (int k = 1; k <= n; k++) {
                float s = prev + (cur - prev) * k / n;
                Vec3 p = start.add(dir.scale(s));
                level.addParticle(ModParticles.BLOOD_SPIT.get(), p.x, p.y, p.z,
                        rnd.nextGaussian() * 0.03, 0.02 + rnd.nextDouble() * 0.04, rnd.nextGaussian() * 0.03);
                if (rnd.nextFloat() < 0.4F) {
                    level.addParticle(ModParticles.BLOOD_MIST.get(), p.x, p.y, p.z, 0.0, 0.02, 0.0);
                }
            }
        } else if (e.visibility(e.tickCount) > 0.0F && e.tickCount % 3 == 0) {
            // blood drips from the embedded spike
            Vec3 tip = e.targetVec();
            level.addParticle(ModParticles.BLOOD_SPIT.get(), tip.x, tip.y, tip.z, 0.0, 0.0, 0.0);
        }
    }
}