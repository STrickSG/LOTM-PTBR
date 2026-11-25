package de.jakob.lotm.rendering.demoness;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ChaosFx extends RenderType {

    public static final RenderType BLEND = create("lotmcraft_chaos_blend",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, false,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .createCompositeState(false));

    public static final RenderType ADD = create("lotmcraft_chaos_add",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, false,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .createCompositeState(false));

    public static final int MATERIALS = 7;
    private static final float[][] MATERIAL_RGB = {
            {0.80f, 0.78f, 0.94f},
            {0.60f, 0.80f, 1.00f},
            {0.10f, 0.03f, 0.17f},
            {0.40f, 0.40f, 0.38f},
            {0.42f, 0.52f, 0.16f},
            {0.58f, 0.06f, 0.16f},
            {0.92f, 0.46f, 0.72f}
    };
    private static final boolean[] MATERIAL_GLINT = {true, true, false, false, false, false, true};

    public static final float VOID_R = 0.035f, VOID_G = 0.008f, VOID_B = 0.065f;
    public static final float SMOKE_R = 0.12f, SMOKE_G = 0.035f, SMOKE_B = 0.19f;

    private ChaosFx(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                    boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }

    public static void sheen(float t, float[] out) {
        float r = 0.5f + 0.5f * Mth.cos(Mth.TWO_PI * (t + 0.80f));
        float g = 0.5f + 0.5f * Mth.cos(Mth.TWO_PI * (t + 0.90f));
        float b = 0.5f + 0.5f * Mth.cos(Mth.TWO_PI * (0.5f * t + 0.30f));
        out[0] = r * 0.7f + 0.55f * 0.3f;
        out[1] = g * 0.6f + 0.28f * 0.4f;
        out[2] = b * 0.6f + 0.90f * 0.4f;
    }

    public static int argb(float r, float g, float b, float a) {
        return (Mth.clamp((int) (a * 255), 0, 255) << 24)
                | (Mth.clamp((int) (r * 255), 0, 255) << 16)
                | (Mth.clamp((int) (g * 255), 0, 255) << 8)
                | Mth.clamp((int) (b * 255), 0, 255);
    }

    public static int sheenColor(float t, float alpha) {
        float[] c = new float[3];
        sheen(t, c);
        return argb(c[0], c[1], c[2], alpha);
    }

    public static float hash(float seed) {
        float s = Mth.sin(seed * 12.9898f + 78.233f) * 43758.5453f;
        return s - Mth.floor(s);
    }

    public static float smooth(float edge0, float edge1, float x) {
        float t = Mth.clamp((x - edge0) / (edge1 - edge0), 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    /**
     * Draws with both render types in two passes: {@code draw} is called once with only the blend consumer and once
     * with only the additive one (the other is null; {@link #quad} skips null consumers). The shared buffer ends a
     * batch as soon as another custom type is requested, so the two must never be written interleaved.
     */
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

    public static void strip(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f sideA, Vector3f sideB, int colA, int colB) {
        quad(c, m,
                a.x - sideA.x, a.y - sideA.y, a.z - sideA.z, colA,
                b.x - sideB.x, b.y - sideB.y, b.z - sideB.z, colB,
                b.x + sideB.x, b.y + sideB.y, b.z + sideB.z, colB,
                a.x + sideA.x, a.y + sideA.y, a.z + sideA.z, colA);
    }

    private static final float[][] KITE = {{0f, 1f}, {0.42f, 0.05f}, {0.05f, -0.75f}, {-0.38f, 0.12f}};

    public static void shard(VertexConsumer blend, VertexConsumer add, Matrix4f m, float x, float y, float z, float size,
                             Quaternionf spin, int material, float alpha, float glintPhase, float seed) {
        if (alpha <= 0.01f || size <= 0.001f) return;
        float[] rgb = MATERIAL_RGB[Math.floorMod(material, MATERIALS)];
        float stretch = 0.75f + hash(seed + 3.1f) * 0.6f;
        Vector3f[] p = new Vector3f[4];
        for (int i = 0; i < 4; i++) {
            float jitter = 0.8f + hash(seed + i * 1.7f) * 0.4f;
            p[i] = new Vector3f(KITE[i][0] * size * jitter, KITE[i][1] * size * stretch * jitter, 0);
            spin.transform(p[i]);
            p[i].add(x, y, z);
        }
        float edge = material == 2 ? 1.6f : 1.15f;
        int body = argb(rgb[0], rgb[1], rgb[2], alpha * 0.92f);
        int tip = argb(Math.min(1, rgb[0] * edge + (material == 2 ? 0.25f : 0)), Math.min(1, rgb[1] * edge),
                Math.min(1, rgb[2] * edge + (material == 2 ? 0.35f : 0)), alpha * 0.92f);
        quad(blend, m, p[0].x, p[0].y, p[0].z, tip, p[1].x, p[1].y, p[1].z, body,
                p[2].x, p[2].y, p[2].z, body, p[3].x, p[3].y, p[3].z, body);
        if (MATERIAL_GLINT[Math.floorMod(material, MATERIALS)]) {
            float glint = Mth.sin(glintPhase);
            if (glint > 0.82f) {
                float g = (glint - 0.82f) / 0.18f * alpha;
                int col = argb(0.9f * g, 0.85f * g, g, 1f);
                quad(add, m, p[0].x, p[0].y, p[0].z, col, p[1].x, p[1].y, p[1].z, col,
                        p[2].x, p[2].y, p[2].z, col, p[3].x, p[3].y, p[3].z, col);
            }
        }
    }

    public static Quaternionf tumble(float seed, float time) {
        Vector3f axis = new Vector3f(hash(seed + 11) - 0.5f, hash(seed + 12) - 0.5f, hash(seed + 13) - 0.5f);
        if (axis.lengthSquared() < 1.0e-4f) axis.set(0, 1, 0);
        axis.normalize();
        return new Quaternionf().rotationAxis(hash(seed + 14) * Mth.TWO_PI + time * (0.05f + hash(seed + 15) * 0.12f), axis);
    }

    public static int material(float seed) {
        float h = hash(seed + 21);
        if (h < 0.26f) return 0;
        if (h < 0.50f) return 2;
        if (h < 0.62f) return 1;
        if (h < 0.74f) return 3;
        if (h < 0.83f) return 4;
        if (h < 0.92f) return 5;
        return 6;
    }
}
