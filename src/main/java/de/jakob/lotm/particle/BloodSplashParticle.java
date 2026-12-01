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
 * Splash sheet: a vertical wide fan of spray standing across the direction of travel.
 * Quickly grows upward and outward, opens outward (like a splash crown) and fades.
 * The direction is set by the horizontal part of the initial velocity.
 */
public class BloodSplashParticle extends TextureSheetParticle {
    private final float yaw;
    private final float maxWidth;
    private final float maxHeight;
    private final float tilt;
    private final float shade;

    protected BloodSplashParticle(ClientLevel level, double x, double y, double z,
                                  double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.yaw = (float) Math.atan2(vx, vz);
        this.xd = vx * 0.3;
        this.zd = vz * 0.3;
        this.yd = vy * 0.09;
        this.gravity = 0.12F;
        this.friction = 0.93F;
        this.hasPhysics = false;
        this.lifetime = 24 + this.random.nextInt(12);
        this.maxWidth = 1.6F + this.random.nextFloat() * 1.6F;
        this.maxHeight = 1.0F + this.random.nextFloat() * 1.1F;
        this.tilt = 0.25F + this.random.nextFloat() * 0.35F;
        this.shade = 0.8F + this.random.nextFloat() * 0.2F;
        this.rCol = this.shade;
        this.gCol = this.shade;
        this.bCol = this.shade;
        this.pickSprite(sprites);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float cx = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x());
        float cy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y());
        float cz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z());

        float t = Mth.clamp((this.age + partialTicks) / (float) this.lifetime, 0.0F, 1.0F);
        float grow = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);          // opens quickly, then slows down
        float width = this.maxWidth * (0.35F + 0.65F * grow);
        float height = this.maxHeight * (0.25F + 0.75F * grow);
        float fade = t < 0.55F ? 1.0F : 1.0F - (t - 0.55F) / 0.45F;
        float a = Mth.clamp(fade, 0.0F, 1.0F) * 0.95F;

        // radial direction and tangent
        float rx = Mth.sin(this.yaw);
        float rz = Mth.cos(this.yaw);
        float tx = rz;
        float tz = -rx;
        float hwBottom = width * 0.5F;
        float hwTop = hwBottom * 1.25F;       // the fan is wider at the top
        float topOut = this.tilt * height;    // the top leans outward

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTicks);

        float[][] pos = {
                {cx - tx * hwBottom, cy, cz - tz * hwBottom},
                {cx + tx * hwBottom, cy, cz + tz * hwBottom},
                {cx + tx * hwTop + rx * topOut, cy + height, cz + tz * hwTop + rz * topOut},
                {cx - tx * hwTop + rx * topOut, cy + height, cz - tz * hwTop + rz * topOut}
        };
        float[][] uv = {{u0, v1}, {u1, v1}, {u1, v0}, {u0, v0}};

        // both sides, so the sheet is visible from any side
        for (int side = 0; side < 2; side++) {
            for (int k = 0; k < 4; k++) {
                int i = side == 0 ? k : 3 - k;
                buffer.addVertex(pos[i][0], pos[i][1], pos[i][2])
                        .setUv(uv[i][0], uv[i][1])
                        .setColor(this.rCol, this.gCol, this.bCol, a)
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
            return new BloodSplashParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
