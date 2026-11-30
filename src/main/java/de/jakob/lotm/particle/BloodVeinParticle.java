package de.jakob.lotm.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Veins on the ground: quickly "sprout" in radial branches from the centre, hold and fade. */
public class BloodVeinParticle extends TextureSheetParticle {
    private final float maxSize;
    private final float rotation;

    protected BloodVeinParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y + 0.03, z);
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 80 + this.random.nextInt(50);
        this.maxSize = 0.7F + this.random.nextFloat() * 0.8F;
        this.rotation = this.random.nextFloat() * Mth.TWO_PI;
        this.quadSize = 0.1F;
        this.alpha = 0.0F;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        float grow = Mth.clamp(this.age / 14.0F, 0.0F, 1.0F);
        float ease = 1.0F - (1.0F - grow) * (1.0F - grow) * (1.0F - grow);
        this.quadSize = this.maxSize * (0.2F + 0.8F * ease);
        float in = Mth.clamp(this.age / 6.0F, 0.0F, 1.0F);
        float out = Mth.clamp((this.lifetime - this.age) / 30.0F, 0.0F, 1.0F);
        this.alpha = in * out;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float cx = (float) (this.x - cam.x());
        float cy = (float) (this.y - cam.y());
        float cz = (float) (this.z - cam.z());
        float size = this.getQuadSize(partialTicks);
        float cos = Mth.cos(this.rotation) * size;
        float sin = Mth.sin(this.rotation) * size;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTicks);

        float[][] corner = {{-1, -1}, {-1, 1}, {1, 1}, {1, -1}};
        float[][] uv = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
        for (int side = 0; side < 2; side++) {
            for (int k = 0; k < 4; k++) {
                int i = side == 0 ? k : 3 - k;
                float lx = corner[i][0];
                float lz = corner[i][1];
                buffer.addVertex(cx + lx * cos - lz * sin, cy, cz + lx * sin + lz * cos)
                        .setUv(uv[i][0], uv[i][1])
                        .setColor(1.0F, 1.0F, 1.0F, this.alpha)
                        .setLight(light);
            }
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
            return new BloodVeinParticle(level, x, y, z, this.sprites);
        }
    }
}
