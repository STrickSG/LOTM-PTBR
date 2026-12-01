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

/** Flat splat lying on the ground. Darkens over time (dries) and disappears. */
public class BloodSplatParticle extends TextureSheetParticle {
    private final float baseShade;
    private final float rotation;

    protected BloodSplatParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y + 0.02, z);
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 120 + this.random.nextInt(100);
        this.quadSize = 0.14F + this.random.nextFloat() * 0.24F;
        this.baseShade = 0.8F + this.random.nextFloat() * 0.2F;
        this.rotation = this.random.nextFloat() * Mth.TWO_PI;
        this.rCol = this.baseShade;
        this.gCol = this.baseShade;
        this.bCol = this.baseShade;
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
        float shade = this.baseShade * (1.0F - 0.45F * t);
        this.rCol = shade;
        this.gCol = shade;
        this.bCol = shade;
        this.alpha = Mth.clamp((this.lifetime - this.age) / 30.0F, 0.0F, 1.0F);
    }

    /** We draw a horizontally lying square (not turned toward the camera). */
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float cx = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x());
        float cy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y());
        float cz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z());

        float size = this.getQuadSize(partialTicks);
        float cos = Mth.cos(this.rotation) * size;
        float sin = Mth.sin(this.rotation) * size;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTicks);

        // corners (lx, lz) in local coordinates, rotated by this.rotation
        float[][] corner = {{-1, -1}, {-1, 1}, {1, 1}, {1, -1}};
        float[][] uv = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};

        // both sides, so the splat is visible regardless of face culling
        for (int side = 0; side < 2; side++) {
            for (int k = 0; k < 4; k++) {
                int i = side == 0 ? k : 3 - k;
                float lx = corner[i][0];
                float lz = corner[i][1];
                float px = lx * cos - lz * sin;
                float pz = lx * sin + lz * cos;
                buffer.addVertex(cx + px, cy, cz + pz)
                        .setUv(uv[i][0], uv[i][1])
                        .setColor(this.rCol, this.gCol, this.bCol, this.alpha)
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
            return new BloodSplatParticle(level, x, y, z, this.sprites);
        }
    }
}
