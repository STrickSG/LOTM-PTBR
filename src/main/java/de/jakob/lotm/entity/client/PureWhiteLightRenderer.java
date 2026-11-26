package de.jakob.lotm.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.sun_pathway.PureWhiteLightEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class PureWhiteLightRenderer extends EntityRenderer<PureWhiteLightEntity> {

    private static final ResourceLocation BLOOM = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/light/bloom.png");
    private static final ResourceLocation SOLID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/light/solid.png");
    private static final ResourceLocation MOTE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/light/mote.png");

    private static final int RINGS = 26, SEGMENTS = 44;
    private static final int RAYS = 18, MOTES = 34, DRIPS = 8;
    private static final float[] WARM = {1f, 0.95f, 0.82f};
    private static final float[] WHITE = {1f, 1f, 1f};
    private static final float[] PEARL = {0.86f, 0.95f, 1f};

    public PureWhiteLightRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(PureWhiteLightEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(PureWhiteLightEntity entity) {
        return BLOOM;
    }

    @Override
    public void render(PureWhiteLightEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = (entity.tickCount + partialTick) / 20f;
        Vec3 cam = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTick));
        Vector3f eye = new Vector3f((float) cam.x, (float) cam.y, (float) cam.z);
        long seed = entity.getUUID().getLeastSignificantBits();
        if (entity.mode() == PureWhiteLightEntity.WAVE) renderWave(entity, time, eye, seed, pose, buffers);
        else renderMass(entity.size(), time, eye, seed, pose, buffers);
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private void renderMass(float r, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        float pulse = 0.92f + 0.08f * Mth.sin(t * 2.1f);
        Matrix4f m = pose.last().pose();
        VertexConsumer geo = buffers.getBuffer(RenderType.eyes(SOLID));

        rays(geo, m, r, t, eye, seed);
        drips(geo, m, r, t, eye, seed);
        shell(geo, m, r * 0.55f, t * 1.6f, eye, 0.03f, false, WHITE, 0.32f, 0.12f);
        shell(geo, m, r * 0.84f, t * 1.2f, eye, 0.045f, true, WARM, 0.02f, 0.3f);
        shell(geo, m, r, t, eye, 0.06f, true, WARM, 0.03f, 0.85f);

        VertexConsumer sprite = buffers.getBuffer(RenderType.eyes(BLOOM));
        billboard(sprite, pose, 0, 0, 0, r * 2.9f, WARM, 0.25f * pulse);
        billboard(sprite, pose, 0, 0, 0, r * 1.2f, WHITE, 0.4f * pulse);
        motes(buffers.getBuffer(RenderType.eyes(MOTE)), pose, r, t, seed);
    }

    private static float ripple(float theta, float phi, float t) {
        return 0.5f * Mth.sin(phi * 3 + t * 1.9f) + 0.35f * Mth.sin(theta * 5 - t * 1.4f + phi)
                + 0.25f * Mth.sin(phi * 7 - theta * 3 + t * 2.7f);
    }

    private static void shell(VertexConsumer vc, Matrix4f m, float radius, float t, Vector3f eye, float wobble, boolean rim,
                              float[] rgb, float base, float edge) {
        Vector3f[][] p = new Vector3f[RINGS + 1][SEGMENTS + 1];
        float[][] a = new float[RINGS + 1][SEGMENTS + 1];
        float[][][] col = new float[RINGS + 1][SEGMENTS + 1][];
        for (int i = 0; i <= RINGS; i++) {
            float theta = Mth.PI * i / RINGS;
            for (int j = 0; j <= SEGMENTS; j++) {
                float phi = Mth.TWO_PI * j / SEGMENTS;
                float rr = radius * (1 + wobble * ripple(theta, phi, t));
                float sx = Mth.sin(theta) * Mth.cos(phi), sy = Mth.cos(theta), sz = Mth.sin(theta) * Mth.sin(phi);
                float y = rr * sy * 0.82f;
                if (sy < 0) y -= radius * 0.14f * sy * sy;
                Vector3f pos = new Vector3f(rr * sx, y, rr * sz);
                Vector3f n = new Vector3f(sx, sy, sz).normalize();
                Vector3f v = new Vector3f(eye).sub(pos).normalize();
                float facing = Math.abs(n.dot(v));
                float fres = 1 - facing;
                float band = (float) Math.pow(Math.max(0, Mth.sin(theta * 9 - t * 2.2f + Mth.sin(phi * 2 + t) * 1.5f)), 10);
                float alpha = rim ? base + edge * fres * fres * fres + 0.18f * band
                                  : base * facing * facing + edge * (1 - fres);
                p[i][j] = pos;
                a[i][j] = Mth.clamp(alpha, 0, 1);
                float mix = rim ? 0.5f + 0.5f * Mth.sin(phi * 2 + theta * 3 + t * 0.8f) : 0f;
                col[i][j] = new float[]{Mth.lerp(mix, rgb[0], PEARL[0]), Mth.lerp(mix, rgb[1], PEARL[1]), Mth.lerp(mix, rgb[2], PEARL[2])};
            }
        }
        for (int i = 0; i < RINGS; i++) {
            for (int j = 0; j < SEGMENTS; j++) {
                v(vc, m, p[i][j], col[i][j], a[i][j]);
                v(vc, m, p[i + 1][j], col[i + 1][j], a[i + 1][j]);
                v(vc, m, p[i + 1][j + 1], col[i + 1][j + 1], a[i + 1][j + 1]);
                v(vc, m, p[i][j + 1], col[i][j + 1], a[i][j + 1]);
            }
        }
    }

    private static void rays(VertexConsumer vc, Matrix4f m, float r, float t, Vector3f eye, long seed) {
        java.util.Random rnd = new java.util.Random(seed);
        Quaternionf spin = new Quaternionf().rotationY(t * 0.12f);
        for (int k = 0; k < RAYS; k++) {
            Vector3f dir = new Vector3f(rnd.nextFloat() * 2 - 1, (rnd.nextFloat() * 2 - 1) * 0.7f, rnd.nextFloat() * 2 - 1).normalize();
            spin.transform(dir);
            float flicker = 0.6f + 0.4f * Mth.sin(t * (1.1f + rnd.nextFloat()) + k * 1.7f);
            float len = r * (1.5f + rnd.nextFloat() * 1.1f);
            float width = r * (0.05f + rnd.nextFloat() * 0.07f);
            Vector3f start = new Vector3f(dir).mul(r * 0.3f), end = new Vector3f(dir).mul(len);
            Vector3f side = new Vector3f(dir).cross(new Vector3f(eye).sub(start)).normalize().mul(width);
            float aBase = 0.22f * flicker;
            v(vc, m, new Vector3f(start).add(side), WARM, aBase);
            v(vc, m, new Vector3f(start).sub(side), WARM, aBase);
            v(vc, m, end, WARM, 0f);
            v(vc, m, end, WARM, 0f);
            v(vc, m, new Vector3f(start).sub(side), WARM, aBase);
            v(vc, m, new Vector3f(start).add(side), WARM, aBase);
            v(vc, m, end, WARM, 0f);
            v(vc, m, end, WARM, 0f);
        }
    }

    private static void drips(VertexConsumer vc, Matrix4f m, float r, float t, Vector3f eye, long seed) {
        java.util.Random rnd = new java.util.Random(seed ^ 0x5DEECE66DL);
        for (int k = 0; k < DRIPS; k++) {
            float ang = rnd.nextFloat() * Mth.TWO_PI, off = rnd.nextFloat() * 0.55f * r;
            float x = Mth.cos(ang) * off, z = Mth.sin(ang) * off;
            float top = -0.8f * r * Mth.sqrt(Math.max(0, 1 - (off / r) * (off / r))) - 0.05f * r;
            float cycle = (t * (0.35f + rnd.nextFloat() * 0.3f) + rnd.nextFloat()) % 1f;
            float len = r * (0.25f + 0.55f * cycle);
            float alpha = 0.45f * Mth.sin(cycle * Mth.PI);
            float sway = 0.08f * r * Mth.sin(t * 1.7f + k);
            int segs = 6;
            for (int s = 0; s < segs; s++) {
                float u0 = s / (float) segs, u1 = (s + 1) / (float) segs;
                Vector3f a = new Vector3f(x + sway * u0 * u0, top - len * u0, z);
                Vector3f b = new Vector3f(x + sway * u1 * u1, top - len * u1, z);
                Vector3f side = new Vector3f(0, -1, 0).cross(new Vector3f(eye).sub(a)).normalize();
                float w0 = r * 0.06f * (1 - u0 * 0.85f), w1 = r * 0.06f * (1 - u1 * 0.85f);
                float a0 = alpha * (1 - u0 * 0.7f), a1 = alpha * (1 - u1 * 0.7f);
                v(vc, m, new Vector3f(a).add(new Vector3f(side).mul(w0)), WHITE, a0);
                v(vc, m, new Vector3f(a).sub(new Vector3f(side).mul(w0)), WHITE, a0);
                v(vc, m, new Vector3f(b).sub(new Vector3f(side).mul(w1)), WHITE, a1);
                v(vc, m, new Vector3f(b).add(new Vector3f(side).mul(w1)), WHITE, a1);
            }
        }
    }

    private void motes(VertexConsumer vc, PoseStack pose, float r, float t, long seed) {
        java.util.Random rnd = new java.util.Random(seed * 31 + 7);
        for (int k = 0; k < MOTES; k++) {
            float orbit = r * (1.05f + rnd.nextFloat() * 0.75f);
            float speed = (0.15f + rnd.nextFloat() * 0.35f) * (rnd.nextBoolean() ? 1 : -1);
            float tilt = (rnd.nextFloat() - 0.5f) * 1.4f, phase = rnd.nextFloat() * Mth.TWO_PI;
            float a = phase + t * speed;
            float x = Mth.cos(a) * orbit, z = Mth.sin(a) * orbit;
            float y = z * Mth.sin(tilt) + 0.15f * r * Mth.sin(t * 0.9f + k);
            z *= Mth.cos(tilt);
            float twinkle = 0.5f + 0.5f * Mth.sin(t * (3 + rnd.nextFloat() * 4) + k);
            billboard(vc, pose, x, y, z, Math.max(0.12f, r * 0.06f) * (0.7f + 0.6f * twinkle), WHITE, 0.9f * twinkle);
        }
    }

    private static final float[][] PROFILE = {
            {-1.10f, 0.00f}, {-0.80f, 0.12f}, {-0.50f, 0.38f}, {-0.22f, 0.72f}, {0.02f, 0.96f},
            {0.26f, 1.00f}, {0.46f, 0.86f}, {0.58f, 0.62f}, {0.56f, 0.40f}, {0.44f, 0.28f}};

    private static float[] profile(float u) {
        float f = u * (PROFILE.length - 1);
        int i = Math.min(PROFILE.length - 2, (int) f);
        float l = f - i;
        int i0 = Math.max(0, i - 1), i3 = Math.min(PROFILE.length - 1, i + 2);
        float[] out = new float[2];
        for (int c = 0; c < 2; c++) {
            float p0 = PROFILE[i0][c], p1 = PROFILE[i][c], p2 = PROFILE[i + 1][c], p3 = PROFILE[i3][c];
            out[c] = 0.5f * (2 * p1 + (-p0 + p2) * l + (2 * p0 - 5 * p1 + 4 * p2 - p3) * l * l + (-p0 + 3 * p1 - 3 * p2 + p3) * l * l * l);
        }
        return out;
    }

    private void renderWave(PureWhiteLightEntity entity, float t, Vector3f eye, long seed, PoseStack pose, MultiBufferSource buffers) {
        float size = entity.size();
        Vec3 motion = entity.getDeltaMovement();
        float heading = (float) Math.atan2(motion.x, motion.z);
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationY(heading));
        Vector3f localEye = new Quaternionf().rotationY(-heading).transform(new Vector3f(eye));
        float halfWidth = size * 1.5f, height = size * 0.95f, depth = size * 0.9f;
        Matrix4f m = pose.last().pose();
        VertexConsumer geo = buffers.getBuffer(RenderType.eyes(SOLID));

        int U = 26, S = 36;
        Vector3f[][] p = new Vector3f[U + 1][S + 1];
        for (int i = 0; i <= U; i++) {
            float u = i / (float) U;
            float[] pr = profile(u);
            for (int j = 0; j <= S; j++) {
                float s = j / (float) S * 2 - 1;
                float env = (float) Math.pow(Math.cos(s * Mth.HALF_PI), 0.55);
                float swell = 1 + 0.06f * Mth.sin(s * 7 + t * 4) + 0.04f * Mth.sin(s * 13 - t * 6 + u * 3);
                p[i][j] = new Vector3f(s * halfWidth, pr[1] * height * env * swell, pr[0] * depth * (0.55f + 0.45f * env));
            }
        }
        for (int i = 0; i < U; i++) {
            float u = (i + 0.5f) / U;
            float crest = (float) Math.exp(-Math.pow((u - 0.52f) / 0.12f, 2));
            for (int j = 0; j < S; j++) {
                Vector3f a = p[i][j], b = p[i + 1][j], c = p[i + 1][j + 1], d = p[i][j + 1];
                Vector3f n = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a)).normalize();
                Vector3f view = new Vector3f(localEye).sub(a).normalize();
                float fres = 1 - Math.abs(n.dot(view));
                float s = (j + 0.5f) / S * 2 - 1;
                float edgeFade = 1 - (float) Math.pow(Math.abs(s), 6);
                float baseFade = Mth.clamp(u * 4, 0, 1);
                float alpha = (0.07f + 0.5f * fres * fres + 0.3f * crest) * edgeFade * baseFade;
                float[] rgb = crest > 0.4f ? WHITE : WARM;
                quad2(geo, m, a, b, c, d, rgb, alpha);
            }
        }
        wake(geo, m, halfWidth, depth, t);
        spray(buffers.getBuffer(RenderType.eyes(MOTE)), pose, halfWidth, height, depth, t, seed);

        VertexConsumer sprite = buffers.getBuffer(RenderType.eyes(BLOOM));
        billboard(sprite, pose, 0, height * 0.6f, 0, size * 2.6f, WARM, 0.32f);
        billboard(sprite, pose, 0, height * 0.85f, depth * 0.2f, size * 1.2f, WHITE, 0.35f);
        pose.popPose();
    }

    private static void wake(VertexConsumer vc, Matrix4f m, float halfWidth, float depth, float t) {
        int S = 16, L = 8;
        for (int i = 0; i < L; i++) {
            float z0 = -depth * (1.1f + i * 0.35f), z1 = -depth * (1.1f + (i + 1) * 0.35f);
            float a0 = 0.32f * (1 - i / (float) L), a1 = 0.32f * (1 - (i + 1) / (float) L);
            for (int j = 0; j < S; j++) {
                float s0 = j / (float) S * 2 - 1, s1 = (j + 1) / (float) S * 2 - 1;
                float w0 = (float) Math.pow(Math.cos(s0 * Mth.HALF_PI), 0.7), w1 = (float) Math.pow(Math.cos(s1 * Mth.HALF_PI), 0.7);
                float y = 0.05f + 0.05f * Mth.sin(t * 5 + i + j);
                quad2(vc, m, new Vector3f(s0 * halfWidth, y, z0), new Vector3f(s0 * halfWidth, y, z1),
                        new Vector3f(s1 * halfWidth, y, z1), new Vector3f(s1 * halfWidth, y, z0), WARM, Math.min(a0 * w0, a0 * w1));
            }
        }
    }

    private void spray(VertexConsumer vc, PoseStack pose, float halfWidth, float height, float depth, float t, long seed) {
        java.util.Random rnd = new java.util.Random(seed * 17 + 3);
        for (int k = 0; k < 70; k++) {
            float s = rnd.nextFloat() * 2 - 1;
            float env = (float) Math.pow(Math.cos(s * Mth.HALF_PI), 0.55);
            float cycle = (t * (0.9f + rnd.nextFloat()) + rnd.nextFloat()) % 1f;
            float x = s * halfWidth;
            float y = height * env * (0.95f + 0.5f * cycle - 0.6f * cycle * cycle);
            float z = depth * (0.25f - 0.9f * cycle);
            float bright = Mth.sin(cycle * Mth.PI);
            billboard(vc, pose, x, y, z, Math.max(0.1f, halfWidth * 0.025f) * (1.2f - cycle * 0.6f), WHITE, 0.85f * bright);
        }
    }

    private static void v(VertexConsumer vc, Matrix4f m, Vector3f p, float[] rgb, float a) {
        vc.addVertex(m, p.x, p.y, p.z).setColor(rgb[0] * a, rgb[1] * a, rgb[2] * a, 1f).setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
    }

    private static void quad2(VertexConsumer vc, Matrix4f m, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float[] rgb, float alpha) {
        v(vc, m, a, rgb, alpha); v(vc, m, b, rgb, alpha); v(vc, m, c, rgb, alpha); v(vc, m, d, rgb, alpha);
        v(vc, m, d, rgb, alpha); v(vc, m, c, rgb, alpha); v(vc, m, b, rgb, alpha); v(vc, m, a, rgb, alpha);
    }

    /** Camera-facing additive sprite; brightness is premultiplied into the colour because eyes blends ONE, ONE. */
    private void billboard(VertexConsumer vc, PoseStack pose, float x, float y, float z, float size, float[] rgb, float brightness) {
        if (brightness <= 0.01f) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        float h = size / 2, r = rgb[0] * brightness, g = rgb[1] * brightness, b = rgb[2] * brightness;
        sv(vc, last, m, -h, -h, 0, 1, r, g, b);
        sv(vc, last, m, h, -h, 1, 1, r, g, b);
        sv(vc, last, m, h, h, 1, 0, r, g, b);
        sv(vc, last, m, -h, h, 0, 0, r, g, b);
        pose.popPose();
    }

    private static void sv(VertexConsumer vc, PoseStack.Pose last, Matrix4f m, float x, float y, float u, float v, float r, float g, float b) {
        vc.addVertex(m, x, y, 0).setColor(r, g, b, 1f).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0).setNormal(last, 0, 0, 1);
    }
}
