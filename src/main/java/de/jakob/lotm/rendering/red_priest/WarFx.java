package de.jakob.lotm.rendering.red_priest;

import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Shared look of the Red Priest's code-drawn visuals: crimson war marks, ember light, cold steel and shattering glass.
 * Draws with StormFx's BLEND/ADD position-colour types (blend first, additive second, never interleaved).
 */
public final class WarFx {

    public static final float[] CRIMSON = {0.80f, 0.10f, 0.07f};
    public static final float[] BLOOD = {0.42f, 0.03f, 0.03f};
    public static final float[] EMBER = {1.00f, 0.46f, 0.14f};
    public static final float[] EMBER_PALE = {1.00f, 0.80f, 0.55f};
    public static final float[] STEEL = {0.74f, 0.76f, 0.80f};
    public static final float[] GLASS = {0.84f, 0.88f, 0.95f};
    public static final float[] GLASS_EDGE = {1.00f, 0.97f, 0.95f};
    public static final float[] SKY = {0.86f, 0.92f, 1.00f};
    public static final float[] DAWN_GOLD = {1.00f, 0.86f, 0.56f};

    private WarFx() {
    }

    public static int argb(float[] rgb, float alpha) {
        return StormFx.argb(rgb, Mth.clamp(alpha, 0f, 1f));
    }

    public static float[] lerp(float[] a, float[] b, float t) {
        return new float[]{Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2])};
    }

    public static void ring(VertexConsumer c, Matrix4f m, Vector3f center, Vector3f u, Vector3f v,
                            float radius, float width, int in, int out, int segments) {
        if (c == null || radius <= 0) return;
        float r0 = Math.max(0, radius - width * 0.5f), r1 = radius + width * 0.5f;
        for (int i = 0; i < segments; i++) {
            float a0 = Mth.TWO_PI * i / segments, a1 = Mth.TWO_PI * (i + 1) / segments;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            Vector3f p00 = point(center, u, v, c0 * r0, s0 * r0), p01 = point(center, u, v, c0 * r1, s0 * r1);
            Vector3f p11 = point(center, u, v, c1 * r1, s1 * r1), p10 = point(center, u, v, c1 * r0, s1 * r0);
            StormFx.quad(c, m, p00.x, p00.y, p00.z, in, p01.x, p01.y, p01.z, out, p11.x, p11.y, p11.z, out, p10.x, p10.y, p10.z, in);
        }
    }

    public static void softRing(VertexConsumer c, Matrix4f m, Vector3f center, Vector3f u, Vector3f v,
                                float radius, float width, float[] rgb, float alpha, int segments) {
        int core = argb(rgb, alpha), clear = argb(rgb, 0);
        ring(c, m, center, u, v, radius - width * 0.25f, width * 0.5f, clear, core, segments);
        ring(c, m, center, u, v, radius + width * 0.25f, width * 0.5f, core, clear, segments);
    }

    public static void disc(VertexConsumer c, Matrix4f m, Vector3f center, Vector3f u, Vector3f v,
                            float radius, int mid, int edge, int segments) {
        if (c == null || radius <= 0) return;
        for (int i = 0; i < segments; i++) {
            float a0 = Mth.TWO_PI * i / segments, a1 = Mth.TWO_PI * (i + 1) / segments;
            Vector3f p0 = point(center, u, v, Mth.cos(a0) * radius, Mth.sin(a0) * radius);
            Vector3f p1 = point(center, u, v, Mth.cos(a1) * radius, Mth.sin(a1) * radius);
            StormFx.quad(c, m, center.x, center.y, center.z, mid, p0.x, p0.y, p0.z, edge, p1.x, p1.y, p1.z, edge, center.x, center.y, center.z, mid);
        }
    }

    public static void line(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f side, int colA, int colB) {
        if (c == null) return;
        StormFx.quad(c, m, a.x - side.x, a.y - side.y, a.z - side.z, colA, a.x + side.x, a.y + side.y, a.z + side.z, colA,
                b.x + side.x, b.y + side.y, b.z + side.z, colB, b.x - side.x, b.y - side.y, b.z - side.z, colB);
    }

    public static void facingLine(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f cam, float width, int colA, int colB) {
        Vector3f dir = new Vector3f(b).sub(a);
        Vector3f toCam = new Vector3f(cam).sub(a);
        Vector3f side = dir.cross(toCam, new Vector3f());
        if (side.lengthSquared() < 1.0e-10f) return;
        side.normalize(width * 0.5f);
        line(c, m, a, b, side, colA, colB);
    }

    public static Vector3f point(Vector3f center, Vector3f u, Vector3f v, float x, float y) {
        return new Vector3f(center).add(u.x * x + v.x * y, u.y * x + v.y * y, u.z * x + v.z * y);
    }

    public static float hash(float seed) {
        return StormFx.hash(seed);
    }

    public static float smooth(float e0, float e1, float x) {
        return StormFx.smooth(e0, e1, x);
    }
}
