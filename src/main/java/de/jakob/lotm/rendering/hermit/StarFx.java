package de.jakob.lotm.rendering.hermit;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class StarFx extends RenderType {

    public static final RenderType ADD = StormFx.ADD;
    public static final RenderType BLEND = StormFx.BLEND;

    public static final RenderType XRAY_ADD = create("lotmcraft_hermit_xray_add",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .createCompositeState(false));

    public static final float[] STARLIGHT = {0.80f, 0.90f, 1.00f};
    public static final float[] STAR_CORE = {1.00f, 1.00f, 1.00f};
    public static final float[] STAR_BLUE = {0.45f, 0.62f, 1.00f};
    public static final float[] VIOLET = {0.61f, 0.36f, 0.94f};
    public static final float[] PALE_VIOLET = {0.82f, 0.72f, 1.00f};
    public static final float[] AMBER = {1.00f, 0.78f, 0.36f};
    public static final float[] AMBER_DEEP = {0.95f, 0.55f, 0.15f};
    public static final float[] NIGHT = {0.06f, 0.08f, 0.22f};

    private StarFx(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort,
                   Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    public static void restoreWeatherTarget() {
        if (net.minecraft.client.Minecraft.useShaderTransparency()) WEATHER_TARGET.setupRenderState();
    }

    public static int argb(float[] rgb, float a) {
        return StormFx.argb(rgb, a);
    }

    private static Vector3f[] basis(float x, float y, float z, Vector3f cam) {
        Vector3f view = new Vector3f(cam.x - x, cam.y - y, cam.z - z);
        if (view.lengthSquared() < 1.0e-6f) view.set(0, 0, 1);
        view.normalize();
        Vector3f right = new Vector3f(view).cross(0, 1, 0);
        if (right.lengthSquared() < 1.0e-6f) right.set(1, 0, 0);
        right.normalize();
        Vector3f up = new Vector3f(right).cross(view).normalize();
        return new Vector3f[]{right, up};
    }

    public static void star(VertexConsumer add, Matrix4f m, float x, float y, float z, Vector3f cam, float size,
                            float[] rgb, float alpha, float spin) {
        if (add == null || alpha <= 0.01f) return;
        StormFx.glowSprite(add, m, x, y, z, cam, size * 0.9f, rgb, 0.35f * alpha);
        StormFx.glowSprite(add, m, x, y, z, cam, size * 0.35f, STAR_CORE, 0.9f * alpha);
        Vector3f[] b = basis(x, y, z, cam);
        float c = Mth.cos(spin), s = Mth.sin(spin);
        Vector3f a1 = new Vector3f(b[0]).mul(c).add(new Vector3f(b[1]).mul(s));
        Vector3f a2 = new Vector3f(b[0]).mul(-s).add(new Vector3f(b[1]).mul(c));
        spike(add, m, x, y, z, a1, a2, size, size * 0.09f, rgb, alpha);
        spike(add, m, x, y, z, a2, a1, size * 0.8f, size * 0.08f, rgb, alpha);
    }

    private static void spike(VertexConsumer c, Matrix4f m, float x, float y, float z, Vector3f axis, Vector3f side,
                              float length, float width, float[] rgb, float alpha) {
        int mid = argb(STAR_CORE, alpha), tip = argb(rgb, 0f);
        float ax = axis.x * length, ay = axis.y * length, az = axis.z * length;
        float sx = side.x * width, sy = side.y * width, sz = side.z * width;
        StormFx.quad(c, m, x, y, z, mid, x + sx, y + sy, z + sz, mid, x + ax, y + ay, z + az, tip, x - sx, y - sy, z - sz, mid);
        StormFx.quad(c, m, x, y, z, mid, x - sx, y - sy, z - sz, mid, x - ax, y - ay, z - az, tip, x + sx, y + sy, z + sz, mid);
    }

    public static void trail(VertexConsumer add, Matrix4f m, Vector3f[] points, int n, Vector3f cam, float width, float[] rgb, float alpha) {
        if (add == null || n < 2) return;
        float[] w = new float[n];
        int[] col = new int[n];
        for (int i = 0; i < n; i++) {
            float f = i / (float) (n - 1);
            w[i] = width * f;
            col[i] = argb(rgb, alpha * f * f);
        }
        StormFx.ribbon(add, m, points, n, cam, w, col);
    }

    public static void line(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f cam, float width, int colA, int colB) {
        if (c == null) return;
        Vector3f dir = new Vector3f(b).sub(a);
        Vector3f mid = new Vector3f(a).add(b).mul(0.5f);
        Vector3f toCam = new Vector3f(cam).sub(mid);
        Vector3f side = dir.cross(toCam, new Vector3f());
        if (side.lengthSquared() < 1.0e-8f) return;
        side.normalize(width * 0.5f);
        StormFx.quad(c, m, a.x - side.x, a.y - side.y, a.z - side.z, colA, a.x + side.x, a.y + side.y, a.z + side.z, colA,
                b.x + side.x, b.y + side.y, b.z + side.z, colB, b.x - side.x, b.y - side.y, b.z - side.z, colB);
    }

    public static float twinkle(float time, int seed) {
        float a = Mth.sin(time * 0.31f + seed * 1.7f) * 0.5f + 0.5f;
        float b = Mth.sin(time * 0.83f + seed * 3.1f) * 0.5f + 0.5f;
        return 0.75f + 0.25f * (a * 0.6f + b * 0.4f);
    }
}
