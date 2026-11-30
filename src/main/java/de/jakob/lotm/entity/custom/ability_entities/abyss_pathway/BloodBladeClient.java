package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.particle.ModParticles;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Client-side blade particles: blood runs down the edges, drips from the tip, bubbles and hovers at the base. */
final class BloodBladeClient {
    private BloodBladeClient() {}

    static void tick(BloodBladeEntity e) {
        float age = e.tickCount;
        float h = e.height(age);
        if (h < 0.3F) {
            return;
        }
        float g = h / BloodBladeEntity.HEIGHT;
        Level level = e.level();
        RandomSource rnd = level.getRandom();

        // drops run down the edges
        if (e.tickCount % 2 == 0) {
            float s = 0.2F + rnd.nextFloat() * 0.7F;
            float side = rnd.nextBoolean() ? 1.0F : -1.0F;
            Vec3 p = e.worldPoint(s, g, side * BloodBladeEntity.halfWidth(s) * g);
            level.addParticle(ModParticles.BLOOD_SPIT.get(), p.x, p.y, p.z, 0.0, 0.0, 0.0);
        }
        // heavy drop from the tip (leaves a splat on the ground)
        if (e.tickCount % 10 == 0) {
            Vec3 tip = e.worldPoint(0.97F, g, 0.0F);
            level.addParticle(ModParticles.BLOOD_DROP.get(), tip.x, tip.y, tip.z, 0.0, -0.02, 0.0);
        }
        // at the base: ripples, bubbles and steam
        Vec3 base = e.position();
        if (e.tickCount % 6 == 0) {
            level.addParticle(ModParticles.BLOOD_RIPPLE.get(), base.x + rnd.nextGaussian() * 0.25, base.y + 0.05,
                    base.z + rnd.nextGaussian() * 0.25, 0.0, 0.0, 0.0);
        }
        if (e.tickCount % 3 == 0) {
            level.addParticle(ModParticles.BLOOD_MIST.get(), base.x + rnd.nextGaussian() * 0.2, base.y + 0.1,
                    base.z + rnd.nextGaussian() * 0.2, 0.0, 0.04, 0.0);
        }
    }
}
