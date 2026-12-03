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

/**
 * Streak: an elongated spray whose length depends on speed (a tail like motion blur),
 * flies in an arc and leaves a splat on the ground. Non-standard blood "needles" instead of round drops.
 */
public class BloodStreakParticle extends TextureSheetParticle {
    private final float width;

    protected BloodStreakParticle(ClientLevel level, double x, double y, double z,
                                  double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = 0.7F;
        this.friction = 0.99F;
        this.hasPhysics = true;
        this.lifetime = 22 + this.random.nextInt(18);
        this.width = 0.035F + this.random.nextFloat() * 0.04F;
        this.quadSize = this.width;
        float shade = 0.75F + this.random.nextFloat() * 0.25F;
        this.rCol = shade;
        this.gCol = shade;
        this.bCol = shade;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed && this.onGround) {
            if (this.random.nextFloat() < 0.6F) {
                this.level.addParticle(ModParticles.BLOOD_SPLAT.get(), this.x, this.y, this.z, 0.0, 0.0, 0.0);
            }
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float cx = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x());
        float cy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y());
        float cz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z());

        float vx = (float) this.xd;
        float vy = (float) this.yd;
        float vz = (float) this.zd;
        float speed = Mth.sqrt(vx * vx + vy * vy + vz * vz);
        float dx = 0.0F;
        float dy = 1.0F;
        float dz = 0.0F;
        if (speed > 1.0E-3F) {
            dx = vx / speed;
            dy = vy / speed;
            dz = vz / speed;
        }
        float len = Mth.clamp(0.10F + speed * 2.4F, 0.10F, 1.7F);

        // "right" = direction of motion x view toward the particle: the quad always faces the camera
        float rx = dy * cz - dz * cy;
        float ry = dz * cx - dx * cz;
        float rz = dx * cy - dy * cx;
        float rl = Mth.sqrt(rx * rx + ry * ry + rz * rz);
        if (rl < 1.0E-4F) {
            rx = 1.0F;
            ry = 0.0F;
            rz = 0.0F;
            rl = 1.0F;
        }
        rx = rx / rl * this.width;
        ry = ry / rl * this.width;
        rz = rz / rl * this.width;

        float hx = cx + dx * len * 0.5F;
        float hy = cy + dy * len * 0.5F;
        float hz = cz + dz * len * 0.5F;
        float tx = cx - dx * len * 0.5F;
        float ty = cy - dy * len * 0.5F;
        float tz = cz - dz * len * 0.5F;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTicks);
        float a = Mth.clamp((this.lifetime - this.age) / 8.0F, 0.0F, 1.0F);

        buffer.addVertex(hx - rx, hy - ry, hz - rz).setUv(u0, v0).setColor(this.rCol, this.gCol, this.bCol, a).setLight(light);
        buffer.addVertex(hx + rx, hy + ry, hz + rz).setUv(u1, v0).setColor(this.rCol, this.gCol, this.bCol, a).setLight(light);
        buffer.addVertex(tx + rx, ty + ry, tz + rz).setUv(u1, v1).setColor(this.rCol, this.gCol, this.bCol, a).setLight(light);
        buffer.addVertex(tx - rx, ty - ry, tz - rz).setUv(u0, v1).setColor(this.rCol, this.gCol, this.bCol, a).setLight(light);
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
            return new BloodStreakParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
