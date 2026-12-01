package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.particle.ModParticles;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side chain particles: splashes at the flying head, drops from the links, blood bursts from the veins in time with
 * the pulse running along the chain, dripping shackles and a bleeding wound on the chest (or the pierced domain surface).
 */
final class BloodChainClient {
    private BloodChainClient() {}

    static void tick(BloodChainEntity e) {
        Entity target = e.target();
        int shoot = e.getShoot();
        boolean grounded = e.isGrounded();
        if (target == null || shoot <= 0 || (!grounded && e.owner() == null)) {
            return;
        }
        int end = e.getEndTick();
        float age = e.tickCount;
        if (end >= 0 && age - end >= BloodChainEntity.BREAK_TICKS) {
            return;
        }
        boolean breaking = end >= 0;

        Level level = e.level();
        RandomSource rnd = level.getRandom();
        Vec3 a = e.startPoint(1.0F);
        Vec3 b = e.endPoint(1.0F);
        double len = a.distanceTo(b);
        if (len < 0.3) {
            return;
        }
        float u = Mth.clamp(age / shoot, 0.0F, 1.0F);

        // 1) chain head: sharp splashes and mist
        if (age <= shoot) {
            Vec3 head = BloodChainEntity.curvePoint(a, b, u, age, shoot, grounded);
            Vec3 back = a.subtract(b).normalize().scale(0.12);
            for (int i = 0; i < 5; i++) {
                level.addParticle(ModParticles.BLOOD_STREAK.get(), head.x, head.y, head.z,
                        back.x + rnd.nextGaussian() * 0.22, back.y + rnd.nextGaussian() * 0.22,
                        back.z + rnd.nextGaussian() * 0.22);
            }
            level.addParticle(ModParticles.BLOOD_MIST.get(), head.x, head.y, head.z, 0.0, 0.03, 0.0);
        }

        // 2) drops and mist from random links
        for (int i = 0; i < (grounded ? 1 : 2); i++) {
            float s = rnd.nextFloat() * u;
            Vec3 p = BloodChainEntity.curvePoint(a, b, s, age, shoot, grounded);
            level.addParticle(ModParticles.BLOOD_SPIT.get(), p.x, p.y - 0.05, p.z, 0.0, 0.0, 0.0);
            if (rnd.nextFloat() < 0.15F) {
                level.addParticle(ModParticles.BLOOD_MIST.get(), p.x, p.y, p.z, 0.0, 0.03, 0.0);
            }
        }

        // 3) blood bursts from the veins: where the pulse peak is passing now - needles across the chain
        if (e.tickCount % 2 == 0) {
            double reveal = len * u;
            int kMin = (int) Math.ceil((-Mth.HALF_PI - age * BloodChainEntity.PULSE_W) / Mth.TWO_PI);
            for (int k = kMin; k < kMin + 40; k++) {
                double sAbs = (Mth.HALF_PI + Mth.TWO_PI * k + age * BloodChainEntity.PULSE_W)
                        / BloodChainEntity.PULSE_K;
                if (sAbs < 0.0) {
                    continue;
                }
                if (sAbs > reveal) {
                    break;
                }
                float s = (float) (sAbs / len);
                Vec3 p = BloodChainEntity.curvePoint(a, b, s, age, shoot, grounded);
                Vec3 p2 = BloodChainEntity.curvePoint(a, b, Math.min(1.0F, s + 0.01F), age, shoot, grounded);
                Vec3 t = p2.subtract(p);
                t = t.lengthSqr() < 1.0E-8 ? b.subtract(a).normalize() : t.normalize();
                Vec3 n1 = t.cross(new Vec3(0.0, 1.0, 0.0));
                n1 = n1.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : n1.normalize();
                Vec3 n2 = t.cross(n1);
                for (int j = 0; j < 3; j++) {
                    double ang = rnd.nextDouble() * Math.PI * 2.0;
                    double sp = 0.12 + rnd.nextDouble() * 0.2;
                    Vec3 v = n1.scale(Math.cos(ang) * sp).add(n2.scale(Math.sin(ang) * sp));
                    level.addParticle(ModParticles.BLOOD_STREAK.get(), p.x, p.y, p.z, v.x, v.y + 0.04, v.z);
                }
                level.addParticle(ModParticles.BLOOD_MIST.get(), p.x, p.y, p.z, 0.0, 0.04, 0.0);
            }
        }

        // 4) shackles on the target: drops and occasional needles around the circumference
        if (age > shoot) {
            Vec3 waist = e.waistPoint(1.0F);
            double r = BloodChainEntity.ringRadius(target);
            if (e.tickCount % 3 == 0) {
                double ang = rnd.nextDouble() * Math.PI * 2.0;
                level.addParticle(ModParticles.BLOOD_SPIT.get(), waist.x + Math.cos(ang) * r, waist.y - 0.1,
                        waist.z + Math.sin(ang) * r, 0.0, 0.0, 0.0);
            }
            if (e.tickCount % 8 == 0 && !breaking) {
                double ang = rnd.nextDouble() * Math.PI * 2.0;
                level.addParticle(ModParticles.BLOOD_STREAK.get(), waist.x + Math.cos(ang) * r, waist.y, waist.z + Math.sin(ang) * r,
                        Math.cos(ang) * 0.2, 0.08, Math.sin(ang) * 0.2);
            }
        }

        // 5) chain start: the wound on the owner's chest bleeds / the pierced domain surface bubbles
        if (grounded) {
            if (e.tickCount % 6 == 0) {
                level.addParticle(ModParticles.BLOOD_RIPPLE.get(), a.x, a.y + 0.05, a.z, 0.0, 0.0, 0.0);
            }
            if (e.tickCount % 4 == 0) {
                level.addParticle(ModParticles.BLOOD_BUBBLE.get(), a.x + rnd.nextGaussian() * 0.2, a.y + 0.05,
                        a.z + rnd.nextGaussian() * 0.2, 0.0, 0.0, 0.0);
            }
        } else if (e.tickCount % 3 == 0) {
            level.addParticle(ModParticles.BLOOD_SPIT.get(), a.x, a.y - 0.1, a.z, 0.0, 0.0, 0.0);
        }
    }

}
