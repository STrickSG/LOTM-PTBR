package de.jakob.lotm.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Boiling blood bubble: swells, rises slightly and pops (ripple + splashes). */
public class BloodBubbleParticle extends TextureSheetParticle {
    private final float maxSize;

    protected BloodBubbleParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = 0.0;
        this.yd = 0.004 + this.random.nextFloat() * 0.012;
        this.zd = 0.0;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 10 + this.random.nextInt(16);
        this.maxSize = 0.12F + this.random.nextFloat() * 0.16F;
        this.quadSize = 0.02F;
        this.alpha = 0.95F;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            pop();
            this.remove();
            return;
        }
        this.y += this.yd;
        float t = (float) this.age / (float) this.lifetime;
        this.quadSize = this.maxSize * (0.25F + 0.75F * Mth.sqrt(t));
    }

    private void pop() {
        this.level.addParticle(ModParticles.BLOOD_RIPPLE.get(), this.x, this.y - 0.02, this.z, 0.0, 0.0, 0.0);
        int n = 1 + this.random.nextInt(3);
        for (int i = 0; i < n; i++) {
            this.level.addParticle(ModParticles.BLOOD_SPIT.get(), this.x, this.y, this.z,
                    this.random.nextGaussian() * 0.03, 0.10 + this.random.nextDouble() * 0.10,
                    this.random.nextGaussian() * 0.03);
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
            return new BloodBubbleParticle(level, x, y, z, this.sprites);
        }
    }
}
