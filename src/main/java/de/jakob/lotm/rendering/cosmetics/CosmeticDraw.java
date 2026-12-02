package de.jakob.lotm.rendering.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/** Coordinates are whatever the current pose uses (usually model pixels). */
public final class CosmeticDraw {

    public static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    private CosmeticDraw() {
    }

    public static RenderType solid() {
        return RenderType.entityCutoutNoCull(WHITE);
    }

    public static RenderType glass() {
        return RenderType.entityTranslucent(WHITE);
    }

    /** Unlit, alpha-blended: glowing pixels that keep their colour in the dark and against a bright sky. */
    public static RenderType glow() {
        return RenderType.entityTranslucentEmissive(WHITE);
    }

    public static int argb(float r, float g, float b, float a) {
        return (Mth.clamp((int) (a * 255f), 0, 255) << 24)
                | (Mth.clamp((int) (r * 255f), 0, 255) << 16)
                | (Mth.clamp((int) (g * 255f), 0, 255) << 8)
                | Mth.clamp((int) (b * 255f), 0, 255);
    }

    public static int argb(float[] rgb, float a) {
        return argb(rgb[0], rgb[1], rgb[2], a);
    }

    public static int scale(int argb, float k) {
        int a = argb >>> 24;
        int r = Mth.clamp((int) (((argb >> 16) & 255) * k), 0, 255);
        int g = Mth.clamp((int) (((argb >> 8) & 255) * k), 0, 255);
        int b = Mth.clamp((int) ((argb & 255) * k), 0, 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static float hash(float seed) {
        float s = Mth.sin(seed * 12.9898f + 78.233f) * 43758.5453f;
        return s - Mth.floor(s);
    }

    public static float hash(float a, float b) {
        return hash(a * 37.719f + b * 11.137f);
    }

    public static float frac(float v) {
        return v - Mth.floor(v);
    }

    public static float smooth(float edge0, float edge1, float x) {
        float t = Mth.clamp((x - edge0) / (edge1 - edge0), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    public static void vertex(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, int argb, float u, float v,
                              int light, int overlay, float nx, float ny, float nz) {
        vc.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    public static void quad(PoseStack.Pose pose, VertexConsumer vc,
                            float ax, float ay, float az, float bx, float by, float bz,
                            float cx, float cy, float cz, float dx, float dy, float dz,
                            float nx, float ny, float nz, int argb, int light, int overlay) {
        vertex(pose, vc, ax, ay, az, argb, 0, 0, light, overlay, nx, ny, nz);
        vertex(pose, vc, bx, by, bz, argb, 1, 0, light, overlay, nx, ny, nz);
        vertex(pose, vc, cx, cy, cz, argb, 1, 1, light, overlay, nx, ny, nz);
        vertex(pose, vc, dx, dy, dz, argb, 0, 1, light, overlay, nx, ny, nz);
    }

    public static void quad(PoseStack.Pose pose, VertexConsumer vc, Vector3f a, Vector3f b, Vector3f c, Vector3f d,
                            Vector3f n, int argb, int light, int overlay) {
        quad(pose, vc, a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, d.x, d.y, d.z, n.x, n.y, n.z, argb, light, overlay);
    }

    public static void box(PoseStack.Pose pose, VertexConsumer vc, float x1, float y1, float z1, float x2, float y2, float z2,
                           int argb, int light, int overlay) {
        quad(pose, vc, x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1, 0, 0, -1, argb, light, overlay);
        quad(pose, vc, x2, y1, z2, x1, y1, z2, x1, y2, z2, x2, y2, z2, 0, 0, 1, argb, light, overlay);
        quad(pose, vc, x1, y1, z2, x1, y1, z1, x1, y2, z1, x1, y2, z2, -1, 0, 0, argb, light, overlay);
        quad(pose, vc, x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1, 1, 0, 0, argb, light, overlay);
        quad(pose, vc, x1, y1, z2, x2, y1, z2, x2, y1, z1, x1, y1, z1, 0, -1, 0, argb, light, overlay);
        quad(pose, vc, x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2, 0, 1, 0, argb, light, overlay);
    }

    public static void cube(PoseStack.Pose pose, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz,
                            int argb, int light, int overlay) {
        box(pose, vc, cx - hx, cy - hy, cz - hz, cx + hx, cy + hy, cz + hz, argb, light, overlay);
    }

    /**
     * Box around {@code c} with orthonormal axes {@code a}, {@code b}, {@code n} and half extents {@code ha}, {@code hb},
     * {@code hn}.
     */
    public static void obox(PoseStack.Pose pose, VertexConsumer vc, Vector3f c, Vector3f a, float ha, Vector3f b, float hb,
                            Vector3f n, float hn, int argb, int light, int overlay) {
        Vector3f[] p = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            float sa = (i & 1) == 0 ? -ha : ha;
            float sb = (i & 2) == 0 ? -hb : hb;
            float sn = (i & 4) == 0 ? -hn : hn;
            p[i] = new Vector3f(c).add(a.x * sa + b.x * sb + n.x * sn, a.y * sa + b.y * sb + n.y * sn, a.z * sa + b.z * sb + n.z * sn);
        }
        Vector3f na = new Vector3f(a).negate(), nb = new Vector3f(b).negate(), nn = new Vector3f(n).negate();
        quad(pose, vc, p[0], p[2], p[3], p[1], nn, argb, light, overlay);
        quad(pose, vc, p[4], p[5], p[7], p[6], n, argb, light, overlay);
        quad(pose, vc, p[0], p[4], p[6], p[2], na, argb, light, overlay);
        quad(pose, vc, p[1], p[3], p[7], p[5], a, argb, light, overlay);
        quad(pose, vc, p[0], p[1], p[5], p[4], nb, argb, light, overlay);
        quad(pose, vc, p[2], p[6], p[7], p[3], b, argb, light, overlay);
    }

    /** A thin oriented bar from {@code from} to {@code to}; {@code side} picks the width direction (made orthogonal). */
    public static void bar(PoseStack.Pose pose, VertexConsumer vc, Vector3f from, Vector3f to, Vector3f side, float halfWidth,
                           float halfDepth, int argb, int light, int overlay) {
        Vector3f axis = new Vector3f(to).sub(from);
        float len = axis.length();
        if (len < 1e-4f) return;
        axis.div(len);
        Vector3f b = new Vector3f(side).sub(new Vector3f(axis).mul(side.dot(axis)));
        if (b.lengthSquared() < 1e-6f) b.set(Math.abs(axis.y) < 0.9f ? 0 : 1, Math.abs(axis.y) < 0.9f ? 1 : 0, 0).cross(axis);
        b.normalize();
        Vector3f n = new Vector3f(axis).cross(b).normalize();
        Vector3f c = new Vector3f(from).add(to).mul(0.5f);
        obox(pose, vc, c, axis, len * 0.5f, b, halfWidth, n, halfDepth, argb, light, overlay);
    }

    /**
     * Camera right and up directions expressed in the current pose's local space (unit length), for billboards drawn
     * inside a model. Falls back to the local x/−y axes when there is no camera.
     */
    public static void cameraAxes(PoseStack.Pose pose, Vector3f right, Vector3f up) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = camera.getLeftVector();
        Vector3f worldUp = camera.getUpVector();
        Matrix3f inverse = new Matrix3f();
        pose.pose().get3x3(inverse);
        if (Math.abs(inverse.determinant()) < 1e-12f) {
            right.set(1, 0, 0);
            up.set(0, -1, 0);
            return;
        }
        inverse.invert();
        inverse.transform(-left.x, -left.y, -left.z, right).normalize();
        inverse.transform(worldUp.x, worldUp.y, worldUp.z, up).normalize();
    }

    public static void billboard(PoseStack.Pose pose, VertexConsumer vc, Vector3f c, Vector3f right, Vector3f up, float hw, float hh,
                                 int argb, int light, int overlay) {
        Vector3f n = new Vector3f(right).cross(up).normalize();
        quad(pose, vc,
                c.x - right.x * hw - up.x * hh, c.y - right.y * hw - up.y * hh, c.z - right.z * hw - up.z * hh,
                c.x + right.x * hw - up.x * hh, c.y + right.y * hw - up.y * hh, c.z + right.z * hw - up.z * hh,
                c.x + right.x * hw + up.x * hh, c.y + right.y * hw + up.y * hh, c.z + right.z * hw + up.z * hh,
                c.x - right.x * hw + up.x * hh, c.y - right.y * hw + up.y * hh, c.z - right.z * hw + up.z * hh,
                n.x, n.y, n.z, argb, light, overlay);
    }

    public static void star(PoseStack.Pose pose, VertexConsumer vc, Vector3f c, Vector3f right, Vector3f up, float size,
                            int argb, int coreArgb, int light, int overlay) {
        Vector3f n = new Vector3f(right).cross(up).normalize();
        float thin = size * 0.16f;
        diamond(pose, vc, c, right, up, thin, size, n, argb, light, overlay);
        diamond(pose, vc, c, right, up, size, thin, n, argb, light, overlay);
        float core = size * 0.3f;
        diamond(pose, vc, c, right, up, core, core, n, coreArgb, light, overlay);
    }

    private static void diamond(PoseStack.Pose pose, VertexConsumer vc, Vector3f c, Vector3f right, Vector3f up, float hw, float hh,
                                Vector3f n, int argb, int light, int overlay) {
        quad(pose, vc,
                c.x - right.x * hw, c.y - right.y * hw, c.z - right.z * hw,
                c.x - up.x * hh, c.y - up.y * hh, c.z - up.z * hh,
                c.x + right.x * hw, c.y + right.y * hw, c.z + right.z * hw,
                c.x + up.x * hh, c.y + up.y * hh, c.z + up.z * hh,
                n.x, n.y, n.z, argb, light, overlay);
    }

    /**
     * Fine chain of alternating flat/edge links along a quadratic curve from {@code from} through the pull of
     * {@code control} to {@code to}. {@code outward} is the direction the flat links face.
     */
    public static void chain(PoseStack.Pose p, VertexConsumer vc, Vector3f from, Vector3f to, Vector3f control, Vector3f outward,
                             float linkLen, float halfWidth, float halfThick, float[] rgb, int light, int overlay) {
        int samples = 48;
        Vector3f[] pts = new Vector3f[samples + 1];
        float[] dist = new float[samples + 1];
        for (int i = 0; i <= samples; i++) {
            float u = (float) i / samples, w = 1 - u;
            pts[i] = new Vector3f(from).mul(w * w).add(new Vector3f(control).mul(2 * u * w)).add(new Vector3f(to).mul(u * u));
            if (i > 0) dist[i] = dist[i - 1] + pts[i].distance(pts[i - 1]);
        }
        float total = dist[samples];
        int links = Math.max(2, (int) (total / linkLen));
        int j = 1;
        for (int l = 0; l < links; l++) {
            float s = (l + 0.5f) * total / links;
            while (j < samples && dist[j] < s) j++;
            float f = (s - dist[j - 1]) / Math.max(1e-5f, dist[j] - dist[j - 1]);
            Vector3f c = new Vector3f(pts[j - 1]).lerp(pts[j], f);
            Vector3f tangent = new Vector3f(pts[j]).sub(pts[j - 1]).normalize();
            Vector3f flat = new Vector3f(outward).sub(new Vector3f(tangent).mul(outward.dot(tangent)));
            if (flat.lengthSquared() < 1e-6f) flat.set(0, 1, 0).cross(tangent);
            flat.normalize();
            Vector3f edge = new Vector3f(tangent).cross(flat).normalize();
            Vector3f across = l % 2 == 0 ? edge : flat;
            Vector3f facing = l % 2 == 0 ? flat : edge;
            float k = l % 2 == 0 ? 1f : 0.82f;
            obox(p, vc, c, tangent, total / links * 0.62f, across, halfWidth, facing, halfThick,
                    argb(rgb[0] * k, rgb[1] * k, rgb[2] * k, 1f), light, overlay);
        }
    }
}
