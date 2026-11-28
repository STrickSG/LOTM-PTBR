package de.jakob.lotm.rendering.twilight;

import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Bodies of light are alpha-blended (so they stay gold against a bright sky); only small cores and motes are additive. */
public final class DawnFx {

    public static final float[] DAWN = {1.00f, 0.86f, 0.58f};
    public static final float[] DAWN_PALE = {1.00f, 0.95f, 0.82f};
    public static final float[] DAWN_CORE = {1.00f, 0.99f, 0.94f};
    public static final float[] DAWN_ROSE = {1.00f, 0.72f, 0.55f};
    public static final float[] TWILIGHT = {1.00f, 0.42f, 0.14f};
    public static final float[] TWILIGHT_DEEP = {0.78f, 0.18f, 0.12f};
    public static final float[] TWILIGHT_GOLD = {1.00f, 0.66f, 0.30f};
    public static final float[] ASH = {0.55f, 0.50f, 0.46f};

    private DawnFx() {
    }

    public static int argb(float[] rgb, float a) {
        return StormFx.argb(rgb, a);
    }

    public static float[] lerp(float[] a, float[] b, float t) {
        return new float[]{Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2])};
    }

    public static void groundRing(VertexConsumer c, Matrix4f m, float y, float radius, float width, float[] rgb, float alpha, int seg) {
        if (c == null || alpha <= 0.005f) return;
        float in = Math.max(0, radius - width), out = radius + width;
        int edge = argb(rgb, 0f), mid = argb(rgb, alpha);
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            StormFx.quad(c, m, c0 * in, y, s0 * in, edge, c1 * in, y, s1 * in, edge, c1 * radius, y, s1 * radius, mid, c0 * radius, y, s0 * radius, mid);
            StormFx.quad(c, m, c0 * radius, y, s0 * radius, mid, c1 * radius, y, s1 * radius, mid, c1 * out, y, s1 * out, edge, c0 * out, y, s0 * out, edge);
        }
    }

    /** Vertical curtain around a circle: alpha fades from `alpha` at the bottom to 0 at `height`. */
    public static void curtain(VertexConsumer c, Matrix4f m, float radius, float y0, float height, float[] rgb, float alpha, int seg) {
        if (c == null || alpha <= 0.005f) return;
        int lo = argb(rgb, alpha), hi = argb(rgb, 0f);
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            float x0 = Mth.cos(a0) * radius, z0 = Mth.sin(a0) * radius, x1 = Mth.cos(a1) * radius, z1 = Mth.sin(a1) * radius;
            StormFx.quad(c, m, x0, y0, z0, lo, x1, y0, z1, lo, x1, y0 + height, z1, hi, x0, y0 + height, z0, hi);
        }
    }

    public static void mote(VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f cam, float r, float[] rgb, float alpha) {
        StormFx.glowSprite(c, m, x, y, z, cam, r, rgb, alpha);
    }

    public static void streak(VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f cam, float len, float width, float[] rgb, float alpha) {
        if (c == null || alpha <= 0.005f) return;
        Vector3f view = new Vector3f(cam.x - x, 0, cam.z - z);
        if (view.lengthSquared() < 1.0e-6f) view.set(0, 0, 1);
        view.normalize();
        float sx = -view.z * width * 0.5f, sz = view.x * width * 0.5f;
        int head = argb(rgb, alpha), tail = argb(rgb, 0f);
        StormFx.quad(c, m, x - sx, y, z - sz, head, x + sx, y, z + sz, head, x + sx, y + len, z + sz, tail, x - sx, y + len, z - sz, tail);
    }

    public static void wall(VertexConsumer blend, VertexConsumer add, Matrix4f m, float x0, float z0, float x1, float z1,
                            float y0, float height, float t, float alpha, float[] rgb, float seed) {
        if (alpha <= 0.005f) return;
        float dx = x1 - x0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dz * dz);
        int cols = Math.max(2, (int) (len * 1.5f));
        for (int i = 0; i < cols; i++) {
            float f0 = i / (float) cols, f1 = (i + 1) / (float) cols;
            float ax = x0 + dx * f0, az = z0 + dz * f0, bx = x0 + dx * f1, bz = z0 + dz * f1;
            float end0 = edgeFade(f0), end1 = edgeFade(f1);
            float sh0 = 0.75f + 0.25f * StormFx.noise(f0 * len * 0.8f + t * 0.05f, seed + t * 0.02f, 0);
            float sh1 = 0.75f + 0.25f * StormFx.noise(f1 * len * 0.8f + t * 0.05f, seed + t * 0.02f, 0);
            float h0 = height * (0.85f + 0.15f * sh0), h1 = height * (0.85f + 0.15f * sh1);
            if (blend != null) {
                StormFx.quad(blend, m, ax, y0, az, argb(rgb, 0.32f * alpha * end0 * sh0), bx, y0, bz, argb(rgb, 0.32f * alpha * end1 * sh1),
                        bx, y0 + h1, bz, argb(rgb, 0f), ax, y0 + h0, az, argb(rgb, 0f));
            }
            if (add != null) {
                StormFx.quad(add, m, ax, y0, az, argb(DAWN_PALE, 0.45f * alpha * end0), bx, y0, bz, argb(DAWN_PALE, 0.45f * alpha * end1),
                        bx, y0 + 0.35f, bz, argb(DAWN_PALE, 0f), ax, y0 + 0.35f, az, argb(DAWN_PALE, 0f));
                float band = Mth.clamp((sh0 - 0.88f) * 6f, 0f, 1f);
                if (band > 0.01f) {
                    StormFx.quad(add, m, ax, y0, az, argb(rgb, 0.25f * band * alpha * end0), bx, y0, bz, argb(rgb, 0.25f * band * alpha * end1),
                            bx, y0 + h1 * 0.9f, bz, argb(rgb, 0f), ax, y0 + h0 * 0.9f, az, argb(rgb, 0f));
                }
            }
        }
    }

    private static float edgeFade(float f) {
        return StormFx.smooth(0f, 0.12f, f) * StormFx.smooth(1f, 0.88f, f);
    }
}
