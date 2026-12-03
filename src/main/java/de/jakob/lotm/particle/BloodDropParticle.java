package de.jakob.lotm.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Blood drop: flies in an arc and falls. The regular one (blood_drop) leaves a splat on the ground,
 * the "spit" (blood_spit) is small and short, and leaves no splat (for the boiling pool).
 */
public class BloodDropParticle extends TextureSheetParticle {
    private final boolean makesSplat;

    protected BloodDropParticle(ClientLevel level, double x, double y, double z,
                                double vx, double vy, double vz, SpriteSet sprites, boolean makesSplat) {
        super(level, x, y, z);
        this.makesSplat = makesSplat;
        this.xd = vx;
        // fast drops (explosion) are thrown upward, slow ones (seepage) just fall
        this.yd = vy + Math.sqrt(vx * vx + vy * vy + vz * vz) * 0.5;
        this.zd = vz;
        this.gravity = 1.0F;
        this.friction = 0.985F;
        this.hasPhysics = true;
        if (makesSplat) {
            this.lifetime = 60 + this.random.nextInt(40);
            this.quadSize = 0.05F + this.random.nextFloat() * 0.06F;
        } else {
            this.lifetime = 14 + this.random.nextInt(10);
            this.quadSize = 0.03F + this.random.nextFloat() * 0.04F;
        }
        float shade = 0.65F + this.random.nextFloat() * 0.35F;
        this.rCol = shade;
        this.gCol = shade;
        this.bCol = shade;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed && this.onGround) {
            if (this.makesSplat && this.random.nextFloat() < 0.85F) {
                this.level.addParticle(ModParticles.BLOOD_SPLAT.get(), this.x, this.y, this.z, 0.0, 0.0, 0.0);
            }
            this.remove();
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double vx, double vy, double vz) {
            return new BloodDropParticle(level, x, y, z, vx, vy, vz, this.sprites, true);
        }
    }

    public static class SpitProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public SpitProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double vx, double vy, double vz) {
            return new BloodDropParticle(level, x, y, z, vx, vy, vz, this.sprites, false);
        }
    }
}
