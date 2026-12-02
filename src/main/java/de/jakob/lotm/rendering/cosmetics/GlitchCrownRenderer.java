package de.jakob.lotm.rendering.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Drawn in head model pixels (y down, -z = face). The Sun Halo ring bottom sits at eye + 0.3 blocks, about 1.8 model
 * px above the head; this band sits one block-pixel higher.
 */
public final class GlitchCrownRenderer {

    /** Bottom of the band in head pixels (head top is -8). */
    private static final float BASE_Y = -9.85f;
    private static final float RADIUS = 7.6f;
    private static final float BAND_HALF_W = 0.38f;
    private static final float BAND_HALF_H = 0.32f;
    private static final int SEGMENTS = 36;
    private static final float[] SPIKE_HEIGHT = {5.2f, 2.0f, 3.7f, 1.6f, 2.9f, 1.5f, 2.9f, 1.6f, 3.7f, 2.0f};
    private static final int BITS = 16;
    private static final int OUTER_SLOTS = 48;

    private static final float[][] PALETTE = {
            {0.28f, 0.96f, 1.00f},
            {0.20f, 0.66f, 1.00f},
            {0.27f, 0.38f, 1.00f},
            {0.52f, 0.30f, 1.00f},
            {0.76f, 0.34f, 1.00f},
            {0.40f, 0.30f, 1.00f}
    };
    private static final float[] GHOST_CYAN = {0.25f, 1.00f, 1.00f};
    private static final float[] GHOST_MAGENTA = {1.00f, 0.25f, 0.90f};

    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;

    private GlitchCrownRenderer() {
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, ModelPart head, float age) {
        float t = age / 20f;
        float seed = (player.getUUID().getLeastSignificantBits() & 0xFFFF) / 977f;
        int slot = Mth.floor(t * 12f);
        float glitch = glitch(t, slot, seed);
        VertexConsumer vc = buffers.getBuffer(CosmeticDraw.glow());

        pose.pushPose();
        head.translateAndRotate(pose);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        pose.translate(0, BASE_Y - BAND_HALF_H + Mth.sin(t * 1.9f) * 0.22f, 0);

        if (glitch > 0) {
            float dx = 0.55f * glitch, dz = 0.25f * glitch;
            pose.pushPose();
            pose.translate(dx, -0.1f * glitch, dz);
            band(pose, vc, t, seed, slot, glitch, GHOST_CYAN, 0.42f);
            spikes(pose, vc, t, seed, slot, glitch, GHOST_CYAN, 0.42f);
            pose.popPose();
            pose.pushPose();
            pose.translate(-dx, 0.1f * glitch, -dz);
            band(pose, vc, t, seed, slot, glitch, GHOST_MAGENTA, 0.42f);
            spikes(pose, vc, t, seed, slot, glitch, GHOST_MAGENTA, 0.42f);
            pose.popPose();
        }
        band(pose, vc, t, seed, slot, glitch, null, 0.93f);
        spikes(pose, vc, t, seed, slot, glitch, null, 0.95f);
        outerRing(pose, vc, t, seed);
        bits(pose, vc, t, seed);
        motes(pose, vc, t);
        if (glitch > 0) streaks(pose, vc, seed, slot, glitch);
        // same buffer as the pixels: switching buffers here would flush the crown early and let other entities cover it
        halo(pose.last(), vc, t, glitch);
        pose.popPose();
    }

    private static float[] ringPoint(float angle, float r, float y) {
        return new float[]{-Mth.sin(angle) * r, y, -Mth.cos(angle) * r};
    }

    /** Alphas stay at or above 0.1 because the emissive shader discards anything fainter. */
    private static void halo(PoseStack.Pose p, VertexConsumer vc, float t, float glitch) {
        float near = Math.min(0.3f, (0.15f + 0.03f * Mth.sin(t * 1.7f)) * (1f + 0.5f * glitch));
        float far = 0.105f;
        float[] c = new float[3];
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = Mth.TWO_PI * i / SEGMENTS, a1 = Mth.TWO_PI * (i + 1) / SEGMENTS;
            palette((float) i / SEGMENTS + t * 0.07f, c);
            int n = CosmeticDraw.argb(c, near), f = CosmeticDraw.argb(c, far);
            band(p, vc, a0, a1, RADIUS - 1.0f, RADIUS - BAND_HALF_W, 0, 0, n);
            band(p, vc, a0, a1, RADIUS + BAND_HALF_W, RADIUS + 1.1f, 0, 0, n);
            band(p, vc, a0, a1, RADIUS - 1.7f, RADIUS - 1.0f, 0, 0, f);
            band(p, vc, a0, a1, RADIUS + 1.1f, RADIUS + 1.9f, 0, 0, f);
            band(p, vc, a0, a1, RADIUS, RADIUS, -BAND_HALF_H - 0.9f, -BAND_HALF_H, n);
            band(p, vc, a0, a1, RADIUS, RADIUS, BAND_HALF_H, BAND_HALF_H + 0.6f, n);
            band(p, vc, a0, a1, RADIUS, RADIUS, -BAND_HALF_H - 1.6f, -BAND_HALF_H - 0.9f, f);
        }
        Vector3f right = new Vector3f(), up = new Vector3f();
        CosmeticDraw.cameraAxes(p, right, up);
        for (int k = 0; k < SPIKE_HEIGHT.length; k++) {
            if (SPIKE_HEIGHT[k] < 2.8f) continue;
            float h = SPIKE_HEIGHT[k] * (1f + 0.06f * Mth.sin(t * 2.2f + k * 1.3f));
            float[] tip = ringPoint(Mth.TWO_PI * k / SPIKE_HEIGHT.length, RADIUS + h * 0.08f, -BAND_HALF_H - h * 0.9f);
            palette((float) k / SPIKE_HEIGHT.length + t * 0.07f + 0.08f, c);
            Vector3f centre = new Vector3f(tip[0], tip[1], tip[2]);
            CosmeticDraw.billboard(p, vc, centre, right, up, 0.65f, 0.65f, CosmeticDraw.argb(c, near), LIGHT, OVERLAY);
            CosmeticDraw.billboard(p, vc, centre, right, up, 1.1f, 1.1f, CosmeticDraw.argb(c, far), LIGHT, OVERLAY);
        }
    }

    /** Ring strip between radii r0..r1 (flat) or heights y0..y1 (upright when r0 == r1) for one segment. */
    private static void band(PoseStack.Pose p, VertexConsumer vc, float a0, float a1, float r0, float r1, float y0, float y1, int argb) {
        float[] p0 = ringPoint(a0, r0, y0), p1 = ringPoint(a0, r1, y1), p2 = ringPoint(a1, r1, y1), p3 = ringPoint(a1, r0, y0);
        CosmeticDraw.quad(p, vc, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], p2[0], p2[1], p2[2], p3[0], p3[1], p3[2],
                0, -1, 0, argb, LIGHT, OVERLAY);
    }

    /** 0 = calm, 1 = full glitch burst. Bursts of ~0.25 s in about a third of 1.6 s windows, plus rare single-frame twitches. */
    private static float glitch(float t, int slot, float seed) {
        int window = Mth.floor(t / 1.6f);
        if (CosmeticDraw.hash(window * 3.1f + seed) < 0.36f) {
            float start = CosmeticDraw.hash(window * 5.7f + seed) * 1.25f;
            float local = t - window * 1.6f;
            if (local >= start && local < start + 0.26f && CosmeticDraw.hash(slot * 1.37f + seed) < 0.75f) return 1f;
        }
        return CosmeticDraw.hash(slot * 2.71f + seed * 1.9f) < 0.035f ? 0.5f : 0f;
    }

    private static void palette(float h, float[] out) {
        float x = CosmeticDraw.frac(h) * PALETTE.length;
        int i = Mth.floor(x);
        float f = CosmeticDraw.smooth(0f, 1f, x - i);
        float[] a = PALETTE[i % PALETTE.length], b = PALETTE[(i + 1) % PALETTE.length];
        out[0] = Mth.lerp(f, a[0], b[0]);
        out[1] = Mth.lerp(f, a[1], b[1]);
        out[2] = Mth.lerp(f, a[2], b[2]);
    }

    private static int color(float h, float whiten, float darken, float alpha, float[] tint) {
        float[] c = new float[3];
        if (tint != null) {
            c[0] = tint[0];
            c[1] = tint[1];
            c[2] = tint[2];
        } else {
            palette(h, c);
        }
        for (int k = 0; k < 3; k++) c[k] = Mth.lerp(whiten, c[k], k == 0 ? 0.88f : 1f) * darken;
        return CosmeticDraw.argb(c, alpha);
    }

    private static void band(PoseStack pose, VertexConsumer vc, float t, float seed, int slot, float glitch, float[] tint, float alpha) {
        float step = Mth.TWO_PI / SEGMENTS;
        float scan = t * 1.4f;
        float halfChord = RADIUS * Mth.sin(step * 0.5f) * 0.86f;
        for (int i = 0; i < SEGMENTS; i++) {
            if (CosmeticDraw.hash(i + seed * 3f, Mth.floor(t * 1.3f + CosmeticDraw.hash(i) * 5f)) < 0.1f) continue;
            float angle = step * i;
            float dr = 0, dy = 0;
            if (glitch > 0) {
                int group = i / 4;
                if (CosmeticDraw.hash(group + seed, slot) < 0.45f) {
                    dr = (CosmeticDraw.hash(group * 1.7f, slot) - 0.5f) * 2.4f * glitch;
                    dy = (CosmeticDraw.hash(group * 2.3f, slot) - 0.5f) * 1.3f * glitch;
                }
            }
            float scanBoost = (float) Math.pow(Math.max(0, Mth.cos(angle - scan)), 24);
            float thick = 0.8f + 0.45f * CosmeticDraw.hash(i * 4.3f + seed);
            int argb = color((float) i / SEGMENTS + t * 0.07f, scanBoost * 0.65f, 1f, alpha, tint);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(angle));
            CosmeticDraw.cube(pose.last(), vc, 0, dy, -(RADIUS + dr), halfChord, BAND_HALF_H * thick, BAND_HALF_W, argb, LIGHT, OVERLAY);
            pose.popPose();
        }
    }

    private static void spikes(PoseStack pose, VertexConsumer vc, float t, float seed, int slot, float glitch, float[] tint, float alpha) {
        for (int k = 0; k < SPIKE_HEIGHT.length; k++) {
            float h = SPIKE_HEIGHT[k] * (1f + 0.06f * Mth.sin(t * 2.2f + k * 1.3f));
            float jitter = 0;
            if (glitch > 0) {
                float g = CosmeticDraw.hash(k + seed * 5f, slot);
                if (g < 0.22f) h *= 1f + 0.65f * glitch;
                else if (g < 0.34f) h *= 1f - 0.5f * glitch;
                else if (g < 0.48f) jitter = (CosmeticDraw.hash(k * 3.3f, slot) - 0.5f) * 1.6f * glitch;
            }
            float hue = (float) k / SPIKE_HEIGHT.length + t * 0.07f;
            float y0 = -BAND_HALF_H;
            float y1 = y0 - h * 0.45f;
            float y2 = y1 - h * 0.33f;
            float y3 = y2 - h * 0.22f;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(Mth.TWO_PI * k / SPIKE_HEIGHT.length));
            pose.translate(jitter, 0, -RADIUS);
            pose.mulPose(Axis.XP.rotation(0.08f));
            PoseStack.Pose p = pose.last();
            CosmeticDraw.box(p, vc, -0.55f, y1, -0.55f, 0.55f, BAND_HALF_H, 0.55f, color(hue, 0f, 0.78f, alpha, tint), LIGHT, OVERLAY);
            CosmeticDraw.box(p, vc, -0.36f, y2, -0.36f, 0.36f, y1, 0.36f, color(hue + 0.04f, 0.25f, 1f, alpha, tint), LIGHT, OVERLAY);
            CosmeticDraw.box(p, vc, -0.18f, y3, -0.18f, 0.18f, y2, 0.18f, color(hue + 0.08f, 0.6f, 1f, alpha, tint), LIGHT, OVERLAY);
            if (h > 2.6f && tint == null) {
                float fy = y3 - 0.7f - 0.3f * (0.5f + 0.5f * Mth.sin(t * 2.6f + k));
                float s = 0.17f;
                CosmeticDraw.cube(p, vc, 0, fy, 0, s, s, s, color(hue + 0.1f, 0.7f, 1f, alpha * 0.9f, null), LIGHT, OVERLAY);
            }
            pose.popPose();
        }
    }

    private static void outerRing(PoseStack pose, VertexConsumer vc, float t, float seed) {
        float step = Mth.TWO_PI / OUTER_SLOTS;
        float spin = -t * 0.35f;
        float r = RADIUS + 1.3f;
        for (int j = 0; j < OUTER_SLOTS; j++) {
            if (CosmeticDraw.hash(j + seed * 7f, Mth.floor(t * 2f + j * 0.13f)) >= 0.36f) continue;
            float len = 0.25f + 0.4f * CosmeticDraw.hash(j * 2.9f + seed);
            int argb = color((float) j / OUTER_SLOTS - t * 0.05f + 0.3f, 0.15f, 1f, 0.55f, null);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(spin + step * j));
            CosmeticDraw.cube(pose.last(), vc, 0, 0.1f, -r, len, 0.14f, 0.14f, argb, LIGHT, OVERLAY);
            pose.popPose();
        }
    }

    private static void bits(PoseStack pose, VertexConsumer vc, float t, float seed) {
        PoseStack.Pose p = pose.last();
        for (int j = 0; j < BITS; j++) {
            float period = 1.8f + CosmeticDraw.hash(j + seed) * 1.6f;
            float tt = t / period + CosmeticDraw.hash(j * 3.1f + seed);
            int cycle = Mth.floor(tt);
            float u = tt - cycle;
            float uq = Mth.floor(u * 9f) / 9f;
            float angle = CosmeticDraw.hash(j, cycle) * Mth.TWO_PI;
            float r = RADIUS + (CosmeticDraw.hash(j * 1.3f, cycle) - 0.5f) * 2.4f + uq * 0.9f;
            float y = -BAND_HALF_H - (1.6f + 3.6f * CosmeticDraw.hash(j * 2.9f, cycle)) * uq;
            float alpha = CosmeticDraw.smooth(0f, 0.1f, u) * (1f - CosmeticDraw.smooth(0.55f, 1f, u));
            if (alpha < 0.05f) continue;
            float s = 0.16f + 0.18f * CosmeticDraw.hash(j * 5.1f, cycle);
            int argb = color(CosmeticDraw.hash(j * 7.7f, cycle), 0.2f, 1f, alpha * 0.9f, null);
            CosmeticDraw.cube(p, vc, Mth.sin(angle) * r, y, -Mth.cos(angle) * r, s, s, s, argb, LIGHT, OVERLAY);
        }
    }

    private static void motes(PoseStack pose, VertexConsumer vc, float t) {
        for (int m = 0; m < 2; m++) {
            float dir = m == 0 ? 1f : -1f;
            float head = dir * t * 1.5f + m * Mth.PI;
            for (int k = 0; k < 6; k++) {
                float angle = head - dir * k * 0.085f;
                float s = 0.26f - k * 0.03f;
                float alpha = 0.95f - k * 0.15f;
                int argb = k == 0 ? CosmeticDraw.argb(0.85f, 1f, 1f, alpha) : color(m * 0.5f + k * 0.06f, 0.2f, 1f, alpha, null);
                pose.pushPose();
                pose.mulPose(Axis.YP.rotation(angle));
                CosmeticDraw.cube(pose.last(), vc, 0, -BAND_HALF_H - 0.32f, -RADIUS, s, s, s, argb, LIGHT, OVERLAY);
                pose.popPose();
            }
        }
    }

    private static void streaks(PoseStack pose, VertexConsumer vc, float seed, int slot, float glitch) {
        int count = 3 + (int) (CosmeticDraw.hash(slot + seed) * 4f);
        for (int s = 0; s < count; s++) {
            float angle = CosmeticDraw.hash(slot * 1.1f + s, seed) * Mth.TWO_PI;
            float y = (CosmeticDraw.hash(slot * 2.2f + s, seed) - 0.7f) * 3.2f;
            float len = (0.8f + 2.2f * CosmeticDraw.hash(slot * 3.3f + s, seed)) * glitch;
            float shift = (CosmeticDraw.hash(slot * 4.4f + s, seed) - 0.5f) * 3f;
            float r = RADIUS + 0.4f + 1.4f * CosmeticDraw.hash(slot * 5.5f + s, seed);
            int argb = switch (s % 3) {
                case 0 -> CosmeticDraw.argb(0.3f, 1f, 1f, 0.8f);
                case 1 -> CosmeticDraw.argb(0.95f, 0.35f, 1f, 0.75f);
                default -> CosmeticDraw.argb(0.9f, 0.95f, 1f, 0.85f);
            };
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(angle));
            CosmeticDraw.cube(pose.last(), vc, shift, y, -r, len, 0.09f, 0.09f, argb, LIGHT, OVERLAY);
            pose.popPose();
        }
    }
}
