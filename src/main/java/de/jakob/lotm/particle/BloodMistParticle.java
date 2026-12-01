package de.jakob.lotm.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Soft puff: blood mist (red, fades quickly) or soot (dark, hangs longer and rises slowly). */
public class BloodMistParticle extends TextureSheetParticle {
    private final float baseAlpha;
    private final boolean soot;

    protected BloodMistParticle(ClientLevel level, double x, double y, double z,
                                double vx, double vy, double vz, SpriteSet sprites, boolean soot) {
        super(level, x, y, z);
        this.soot = soot;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        if (soot) {
            this.xd = vx;
            this.yd = vy + 0.006;
            this.zd = vz;
            this.friction = 0.95F;
            this.lifetime = 40 + this.random.nextInt(30);
            this.quadSize = 0.22F + this.random.nextFloat() * 0.3F;
            this.baseAlpha = 0.55F + this.random.nextFloat() * 0.25F;
            this.rCol = 1.0F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
        } else {
            this.xd = vx * 0.6;
            this.yd = vy * 0.6 + 0.01;
            this.zd = vz * 0.6;
            this.friction = 0.92F;
            this.lifetime = 30 + this.random.nextInt(20);
            this.quadSize = 0.35F + this.random.nextFloat() * 0.35F;
            this.baseAlpha = 0.45F + this.random.nextFloat() * 0.2F;
            float shade = 0.7F + this.random.nextFloat() * 0.3F;
            this.rCol = shade;
            this.gCol = shade;
            this.bCol = shade;
        }
        this.alpha = this.baseAlpha;
        this.roll = this.random.nextFloat() * 6.2831855F;
        this.oRoll = this.roll;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float t = (float) this.age / (float) this.lifetime;
        this.alpha = this.baseAlpha * (1.0F - t) * (1.0F - t);
        this.quadSize *= this.soot ? 1.02F : 1.04F;
        this.oRoll = this.roll;
        this.roll += this.soot ? 0.01F : 0.02F;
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
            return new BloodMistParticle(level, x, y, z, vx, vy, vz, this.sprites, false);
        }
    }

    public static class SootProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public SootProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double vx, double vy, double vz) {
            return new BloodMistParticle(level, x, y, z, vx, vy, vz, this.sprites, true);
        }
    }
}
