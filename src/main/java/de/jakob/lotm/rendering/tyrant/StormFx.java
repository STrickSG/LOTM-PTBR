package de.jakob.lotm.rendering.tyrant;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class StormFx extends RenderType {

    public static final RenderType BLEND = create("lotmcraft_storm_blend",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, false,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .createCompositeState(false));

    public static final RenderType ADD = create("lotmcraft_storm_add",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, false,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .createCompositeState(false));

    public static final float[] BOLT_CORE = {0.93f, 0.95f, 1.00f};
    public static final float[] BOLT_GLOW = {0.42f, 0.30f, 1.00f};
    public static final float[] FIELD = {0.45f, 0.72f, 1.00f};
    public static final float[] CLOUD = {0.11f, 0.11f, 0.15f};
    public static final float[] WATER = {0.12f, 0.36f, 0.62f};
    public static final float[] FOAM = {0.82f, 0.92f, 1.00f};

    private StormFx(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                    boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }

    public static void restoreWeatherTarget() {
        if (Minecraft.useShaderTransparency()) WEATHER_TARGET.setupRenderState();
    }

    public static int argb(float r, float g, float b, float a) {
        return (Mth.clamp((int) (a * 255), 0, 255) << 24)
                | (Mth.clamp((int) (r * 255), 0, 255) << 16)
                | (Mth.clamp((int) (g * 255), 0, 255) << 8)
                | Mth.clamp((int) (b * 255), 0, 255);
    }

    public static int argb(float[] rgb, float a) {
        return argb(rgb[0], rgb[1], rgb[2], a);
    }

    public static float hash(float seed) {
        float s = Mth.sin(seed * 12.9898f + 78.233f) * 43758.5453f;
        return s - Mth.floor(s);
    }

    private static float lattice(int x, int y) {
        return hash(x * 57.13f + y * 113.71f);
    }

    public static float smooth(float edge0, float edge1, float x) {
        float t = Mth.clamp((x - edge0) / (edge1 - edge0), 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    public static float noise(float x, float y, int period) {
        int xi = Mth.floor(x), yi = Mth.floor(y);
        float fx = x - xi, fy = y - yi;
        int x0 = period > 0 ? Math.floorMod(xi, period) : xi;
        int x1 = period > 0 ? Math.floorMod(xi + 1, period) : xi + 1;
        float a = lattice(x0, yi), b = lattice(x1, yi), c = lattice(x0, yi + 1), d = lattice(x1, yi + 1);
        float ux = fx * fx * (3 - 2 * fx), uy = fy * fy * (3 - 2 * fy);
        return Mth.lerp(uy, Mth.lerp(ux, a, b), Mth.lerp(ux, c, d));
    }

    public static Vector3f camera(double ox, double oy, double oz) {
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return new Vector3f((float) (cam.x - ox), (float) (cam.y - oy), (float) (cam.z - oz));
    }

    /** Draws blend geometry first and additive geometry second (never interleaved: see ChaosFx.twoPass). */
    public static void twoPass(MultiBufferSource buffers, java.util.function.BiConsumer<VertexConsumer, VertexConsumer> draw) {
        draw.accept(buffers.getBuffer(BLEND), null);
        draw.accept(null, buffers.getBuffer(ADD));
    }

    public static void quad(VertexConsumer c, Matrix4f m,
                            float x0, float y0, float z0, int c0,
                            float x1, float y1, float z1, int c1,
                            float x2, float y2, float z2, int c2,
                            float x3, float y3, float z3, int c3) {
        if (c == null) return;
        c.addVertex(m, x0, y0, z0).setColor(c0);
        c.addVertex(m, x1, y1, z1).setColor(c1);
        c.addVertex(m, x2, y2, z2).setColor(c2);
        c.addVertex(m, x3, y3, z3).setColor(c3);
    }

    public static void ribbon(VertexConsumer c, Matrix4f m, Vector3f[] p, int n, Vector3f cam, float[] width, int[] col) {
        if (c == null || n < 2) return;
        Vector3f prevA = null, prevB = null;
        Vector3f tangent = new Vector3f(), toCam = new Vector3f(), side = new Vector3f();
        for (int i = 0; i < n; i++) {
            Vector3f a = p[Math.max(0, i - 1)], b = p[Math.min(n - 1, i + 1)];
            b.sub(a, tangent);
            cam.sub(p[i], toCam);
            tangent.cross(toCam, side);
            if (side.lengthSquared() < 1.0e-8f) side.set(0, 1, 0);
            side.normalize(width[i] * 0.5f);
            Vector3f l = new Vector3f(p[i]).sub(side), r = new Vector3f(p[i]).add(side);
            if (prevA != null) {
                quad(c, m, prevA.x, prevA.y, prevA.z, col[i - 1], l.x, l.y, l.z, col[i],
                        r.x, r.y, r.z, col[i], prevB.x, prevB.y, prevB.z, col[i - 1]);
            }
            prevA = l;
            prevB = r;
        }
    }

    public static void jag(Vector3f a, Vector3f b, int segs, float amp, float seed, Vector3f[] out) {
        Vector3f dir = new Vector3f(b).sub(a);
        Vector3f u = new Vector3f(dir).cross(Math.abs(dir.y) > 0.9f * dir.length() ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0));
        if (u.lengthSquared() < 1.0e-8f) u.set(1, 0, 0);
        u.normalize();
        Vector3f v = new Vector3f(dir).cross(u);
        if (v.lengthSquared() < 1.0e-8f) v.set(0, 0, 1);
        v.normalize();
        for (int i = 0; i <= segs; i++) {
            float f = i / (float) segs;
            float env = Mth.sin(f * Mth.PI);
            float ou = (hash(seed + i * 3.17f) - 0.5f) * 2f * amp * env;
            float ov = (hash(seed + i * 5.71f + 1.3f) - 0.5f) * 2f * amp * env;
            if (out[i] == null) out[i] = new Vector3f();
            out[i].set(a).lerp(b, f).add(u.x * ou + v.x * ov, u.y * ou + v.y * ov, u.z * ou + v.z * ov);
        }
    }

    public static void bolt(VertexConsumer add, Matrix4f m, Vector3f[] path, int n, Vector3f cam, float width, float intensity) {
        bolt(add, m, path, n, cam, width, intensity, BOLT_GLOW, BOLT_CORE);
    }

    public static void bolt(VertexConsumer add, Matrix4f m, Vector3f[] path, int n, Vector3f cam, float width, float intensity,
                            float[] glowRgb, float[] coreRgb) {
        if (add == null || intensity <= 0.01f || n < 2) return;
        float[] w = new float[n];
        int[] col = new int[n];
        for (int i = 0; i < n; i++) {
            float taper = 1f - 0.6f * i / (float) (n - 1);
            w[i] = width * 5f * taper;
            col[i] = argb(glowRgb, 0.22f * intensity);
        }
        ribbon(add, m, path, n, cam, w, col);
        for (int i = 0; i < n; i++) {
            float taper = 1f - 0.6f * i / (float) (n - 1);
            w[i] = width * taper;
            col[i] = argb(coreRgb, 0.95f * intensity);
        }
        ribbon(add, m, path, n, cam, w, col);
    }

    public static void glowDisc(VertexConsumer c, Matrix4f m, float x, float y, float z, float radius, float[] rgb, float alpha) {
        if (c == null || alpha <= 0.005f) return;
        int seg = 24;
        int mid = argb(rgb, alpha), rim = argb(rgb, 0f);
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            quad(c, m, x, y, z, mid, x, y, z, mid,
                    x + Mth.cos(a1) * radius, y, z + Mth.sin(a1) * radius, rim,
                    x + Mth.cos(a0) * radius, y, z + Mth.sin(a0) * radius, rim);
        }
    }

    public static void glowSprite(VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f cam, float radius, float[] rgb, float alpha) {
        if (c == null || alpha <= 0.005f) return;
        Vector3f view = new Vector3f(cam.x - x, cam.y - y, cam.z - z);
        if (view.lengthSquared() < 1.0e-6f) return;
        view.normalize();
        Vector3f right = new Vector3f(view).cross(0, 1, 0);
        if (right.lengthSquared() < 1.0e-6f) right.set(1, 0, 0);
        right.normalize();
        Vector3f up = new Vector3f(right).cross(view).normalize();
        int seg = 16;
        int mid = argb(rgb, alpha), rim = argb(rgb, 0f);
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            float c0 = Mth.cos(a0) * radius, s0 = Mth.sin(a0) * radius, c1 = Mth.cos(a1) * radius, s1 = Mth.sin(a1) * radius;
            quad(c, m, x, y, z, mid, x, y, z, mid,
                    x + right.x * c1 + up.x * s1, y + right.y * c1 + up.y * s1, z + right.z * c1 + up.z * s1, rim,
                    x + right.x * c0 + up.x * s0, y + right.y * c0 + up.y * s0, z + right.z * c0 + up.z * s0, rim);
        }
    }

    private static Vector3f unit(float seed, Vector3f out) {
        float z = hash(seed) * 2f - 1f;
        float a = hash(seed + 7.7f) * Mth.TWO_PI;
        float r = Mth.sqrt(Math.max(0f, 1f - z * z));
        return out.set(Mth.cos(a) * r, z, Mth.sin(a) * r);
    }

    public static void ballLightning(VertexConsumer add, Matrix4f m, Vector3f cam, float x, float y, float z, float R,
                                     float t, float intensity, float seed, int tendrils, boolean inside) {
        if (add == null || intensity <= 0.01f) return;
        float bucket = Mth.floor(t / 2f);
        float flicker = 0.8f + 0.2f * hash(bucket * 1.37f + seed);
        if (!inside) {
            float breathe = 1f + 0.06f * Mth.sin(t * 0.9f + seed);
            glowSprite(add, m, x, y, z, cam, R * 1.9f * breathe, BOLT_GLOW, 0.16f * intensity * flicker);
            glowSprite(add, m, x, y, z, cam, R * 1.05f * breathe, BOLT_GLOW, 0.38f * intensity * flicker);
            glowSprite(add, m, x, y, z, cam, R * 0.5f, FIELD, 0.55f * intensity);
            glowSprite(add, m, x, y, z, cam, R * 0.22f, BOLT_CORE, 0.95f * intensity);
        }
        Vector3f a = new Vector3f(), b = new Vector3f();
        Vector3f[] path = new Vector3f[11];
        int arcs = inside ? 3 : 6;
        for (int k = 0; k < arcs; k++) {
            float s = bucket * 4.13f + k * 2.71f + seed;
            unit(s, a).mul(R * 0.92f);
            unit(s + 3.3f, b);
            b.lerp(new Vector3f(a).normalize(), 0.45f).normalize().mul(R * 0.92f);
            jag(a, b, 10, R * 0.18f, s * 1.9f, path);
            for (int i = 0; i < 11; i++) path[i].normalize(R * (0.88f + 0.12f * hash(s + i))).add(x, y, z);
            bolt(add, m, path, 11, cam, Math.max(0.025f, R * 0.025f), intensity * (inside ? 0.35f : 0.85f) * flicker);
        }
        for (int k = 0; k < tendrils; k++) {
            float s = bucket * 6.91f + k * 5.17f + seed + 40f;
            if (hash(s + 0.4f) > 0.55f) continue;
            unit(s, a);
            b.set(a).mul(R * (1.7f + 0.8f * hash(s + 1f)));
            a.mul(R * 0.9f);
            jag(a, b, 10, R * 0.22f, s * 1.3f, path);
            for (int i = 0; i < 11; i++) path[i].add(x, y, z);
            bolt(add, m, path, 11, cam, Math.max(0.02f, R * 0.02f), intensity * (inside ? 0.4f : 0.75f));
        }
    }

    public static void cloudDeck(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam,
                                 float y, float R, float t, float alpha, float seed, float flashes) {
        if (alpha <= 0.01f) return;
        int rings = 18, seg = 48;
        float bucket = Mth.floor(t / 5f);
        float flash = 0f;
        float fx = 0, fz = 0;
        if (hash(bucket * 7.31f + seed) < flashes) {
            float local = t - bucket * 5f;
            flash = Math.max(0f, 1f - local / 3f) * (0.6f + 0.4f * hash(bucket + seed * 3));
            float fa = hash(bucket * 2.3f + seed) * Mth.TWO_PI, fr = Mth.sqrt(hash(bucket * 4.1f + seed)) * R * 0.7f;
            fx = Mth.cos(fa) * fr;
            fz = Mth.sin(fa) * fr;
        }
        if (blend != null) {
            for (int layer = 0; layer < 3; layer++) {
                float ly = y + layer * Math.max(1.2f, R * 0.035f);
                float spin = t * 0.0035f * (1f - layer * 0.25f);
                float scale = 6f / Math.max(8f, R);
                float litR = Math.max(10f, R * 0.35f);
                for (int ri = 0; ri < rings; ri++) {
                    float f0 = ri / (float) rings, f1 = (ri + 1) / (float) rings;
                    float r0 = f0 * R, r1 = f1 * R;
                    for (int i = 0; i < seg; i++) {
                        float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
                        int c00 = cloudColor(r0, a0, f0, ly, layer, spin, scale, seed, t, alpha, flash, fx, fz, litR);
                        int c01 = cloudColor(r0, a1, f0, ly, layer, spin, scale, seed, t, alpha, flash, fx, fz, litR);
                        int c11 = cloudColor(r1, a1, f1, ly, layer, spin, scale, seed, t, alpha, flash, fx, fz, litR);
                        int c10 = cloudColor(r1, a0, f1, ly, layer, spin, scale, seed, t, alpha, flash, fx, fz, litR);
                        quad(blend, m, Mth.cos(a0) * r0, ly, Mth.sin(a0) * r0, c00, Mth.cos(a1) * r0, ly, Mth.sin(a1) * r0, c01,
                                Mth.cos(a1) * r1, ly, Mth.sin(a1) * r1, c11, Mth.cos(a0) * r1, ly, Mth.sin(a0) * r1, c10);
                    }
                }
            }
        }
        if (add != null && flash > 0.01f) {
            glowDisc(add, m, fx, y - 0.2f, fz, Math.max(6f, R * 0.22f), BOLT_GLOW, 0.35f * flash * alpha);
            Vector3f[] path = new Vector3f[13];
            float len = Math.max(6f, R * 0.3f);
            float dirA = hash(bucket * 9.7f + seed) * Mth.TWO_PI;
            jag(new Vector3f(fx, y - 0.4f, fz), new Vector3f(fx + Mth.cos(dirA) * len, y - 0.4f, fz + Mth.sin(dirA) * len),
                    12, len * 0.12f, bucket * 13.1f + seed, path);
            bolt(add, m, path, 13, cam, 0.12f + R * 0.002f, flash * alpha);
        }
    }

    private static int cloudColor(float r, float a, float f, float ly, int layer, float spin, float scale, float seed,
                                  float t, float alpha, float flash, float fx, float fz, float litR) {
        float ang = a + spin * (1.6f - f) * 6f + f * 1.4f;
        float x = Mth.cos(ang) * r * scale, z = Mth.sin(ang) * r * scale;
        float n = noise(x + layer * 5.3f + seed, z - t * 0.004f, 0) * 0.65f
                + noise(x * 2.3f - layer * 2.1f, z * 2.3f + seed, 0) * 0.35f;
        float density = smooth(0.30f, 0.78f, n) * (1f - smooth(0.72f, 1f, f)) * (0.55f + 0.45f * (1f - f));
        float lit = 0f;
        if (flash > 0f) {
            float dx = Mth.cos(a) * r - fx, dz = Mth.sin(a) * r - fz;
            lit = flash * Math.max(0f, 1f - Mth.sqrt(dx * dx + dz * dz) / litR);
        }
        float shade = 0.85f + layer * 0.12f;
        return argb(CLOUD[0] * shade + lit * 0.32f, CLOUD[1] * shade + lit * 0.28f, CLOUD[2] * shade + lit * 0.45f,
                alpha * density * (0.62f - layer * 0.12f));
    }
}
