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

/** Flat ripple ring on the blood surface: expands and fades. */
public class BloodRippleParticle extends TextureSheetParticle {
    private final float maxSize;

    protected BloodRippleParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 12 + this.random.nextInt(8);
        this.maxSize = 0.45F + this.random.nextFloat() * 0.45F;
        this.quadSize = 0.05F;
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
        float t = (float) this.age / (float) this.lifetime;
        float ease = 1.0F - (1.0F - t) * (1.0F - t);
        this.quadSize = this.maxSize * (0.15F + 0.85F * ease);
        this.alpha = (1.0F - t) * 0.85F;
    }

    /** A square lying horizontally. */
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float cx = (float) (this.x - cam.x());
        float cy = (float) (this.y - cam.y());
        float cz = (float) (this.z - cam.z());
        float size = this.getQuadSize(partialTicks);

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
                buffer.addVertex(cx + corner[i][0] * size, cy, cz + corner[i][1] * size)
                        .setUv(uv[i][0], uv[i][1])
                        .setColor(1.0F, 1.0F, 1.0F, Mth.clamp(this.alpha, 0.0F, 1.0F))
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
            return new BloodRippleParticle(level, x, y, z, this.sprites);
        }
    }
}
