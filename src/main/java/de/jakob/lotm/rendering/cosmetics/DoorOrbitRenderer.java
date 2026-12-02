package de.jakob.lotm.rendering.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Drawn in head pixels around the head pivot, following the head's yaw but not its pitch. */
public final class DoorOrbitRenderer {

    private static final float CENTER_Y = -4.6f;
    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;

    private static final float MOON_ORBIT = 7.6f, MOON_R = 0.85f;
    private static final float GIANT_ORBIT = 9.6f, GIANT_R = 1.45f;
    private static final float OUTER_ORBIT = 12.4f;

    private static final Quaternionf MOON_TILT = new Quaternionf().rotateX(18 * Mth.DEG_TO_RAD);
    private static final Quaternionf GIANT_TILT = new Quaternionf().rotateZ(12 * Mth.DEG_TO_RAD).rotateX(-10 * Mth.DEG_TO_RAD);
    private static final Quaternionf OUTER_TILT = new Quaternionf().rotateZ(-5 * Mth.DEG_TO_RAD).rotateX(6 * Mth.DEG_TO_RAD);
    private static final Quaternionf RING_TILT = new Quaternionf().rotateX(0.42f).rotateZ(0.25f);

    /** Key constellation in billboard pixels (x right, y up): a diamond bow, a shaft and an L-shaped bit. */
    private static final float[][] KEY_STARS = {
            {0f, 3.1f}, {-1.2f, 2.0f}, {0f, 0.9f}, {1.2f, 2.0f},
            {0f, -1.3f}, {0f, -3.2f}, {1.1f, -2.3f}, {1.1f, -3.2f}
    };
    private static final float[] KEY_SIZE = {0.6f, 0.42f, 0.5f, 0.42f, 0.38f, 0.5f, 0.36f, 0.4f};
    private static final int[][] KEY_LINES = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {2, 4}, {4, 5}, {5, 7}, {7, 6}};

    private static final float[] STONE = {0.82f, 0.82f, 0.9f};
    private static final float[] TRIM = {0.95f, 0.78f, 0.36f};
    private static final float[] LEAF = {0.26f, 0.18f, 0.47f};
    private static final float[] PANEL = {0.18f, 0.12f, 0.35f};

    private DoorOrbitRenderer() {
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, ModelPart head, float age) {
        float t = age / 20f;
        pose.pushPose();
        pose.translate(head.x / 16f, head.y / 16f, head.z / 16f);
        pose.mulPose(Axis.YP.rotation(head.yRot));
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        pose.translate(0, CENTER_Y, 0);
        PoseStack.Pose p = pose.last();
        Vector3f right = new Vector3f(), up = new Vector3f();
        CosmeticDraw.cameraAxes(p, right, up);

        VertexConsumer glow = buffers.getBuffer(CosmeticDraw.glow());
        Vector3f moon = orbit(MOON_ORBIT, t / 5.5f * Mth.TWO_PI + 1.0f, MOON_TILT);
        sphere(p, glow, moon, MOON_R, 8, 14, t * 0.4f, false);
        Vector3f giant = orbit(GIANT_ORBIT, t / 9f * Mth.TWO_PI, GIANT_TILT);
        sphere(p, glow, giant, GIANT_R, 10, 18, t * 0.9f, true);
        ring(p, glow, giant);

        float outer = t / 14f * Mth.TWO_PI;
        constellation(p, glow, orbit(OUTER_ORBIT, outer + Mth.PI, OUTER_TILT), right, up, t);
        dust(p, glow, right, up, t);

        Vector3f doorPos = orbit(OUTER_ORBIT, outer, OUTER_TILT);
        pose.pushPose();
        pose.translate(doorPos.x, doorPos.y + Mth.sin(t * 1.7f) * 0.3f, doorPos.z);
        pose.mulPose(Axis.YP.rotation(-Mth.HALF_PI - outer));
        pose.scale(0.92f, 0.92f, 0.92f);
        pose.translate(0, 2.5f, 0);
        door(pose, buffers, t);
        pose.popPose();
        pose.popPose();
    }

    private static Vector3f orbit(float radius, float angle, Quaternionf tilt) {
        return tilt.transform(new Vector3f(Mth.cos(angle) * radius, 0, Mth.sin(angle) * radius));
    }

    private static void sphere(PoseStack.Pose p, VertexConsumer vc, Vector3f c, float r, int lat, int lon, float spin, boolean giant) {
        Vector3f toSun = new Vector3f(c).negate().normalize();
        Vector3f[][] dirs = new Vector3f[lat + 1][lon + 1];
        for (int i = 0; i <= lat; i++) {
            float th = Mth.PI * i / lat;
            for (int j = 0; j <= lon; j++) {
                float ph = Mth.TWO_PI * j / lon;
                dirs[i][j] = new Vector3f(Mth.sin(th) * Mth.cos(ph), -Mth.cos(th), Mth.sin(th) * Mth.sin(ph));
            }
        }
        float[] rgb = new float[3];
        for (int i = 0; i < lat; i++) {
            for (int j = 0; j < lon; j++) {
                Vector3f n = new Vector3f(dirs[i][j]).add(dirs[i + 1][j]).add(dirs[i + 1][j + 1]).add(dirs[i][j + 1]).normalize();
                float longitude = Mth.TWO_PI * (j + 0.5f) / lon + spin;
                if (giant) giantColor(n.y, longitude, rgb);
                else moonColor(i, j, n.y, rgb);
                float shade = 0.22f + 0.78f * Math.max(0f, n.dot(toSun));
                int argb = CosmeticDraw.argb(rgb[0] * shade, rgb[1] * shade, rgb[2] * shade, 1f);
                Vector3f a = new Vector3f(dirs[i][j]).mul(r).add(c);
                Vector3f b = new Vector3f(dirs[i + 1][j]).mul(r).add(c);
                Vector3f d = new Vector3f(dirs[i + 1][j + 1]).mul(r).add(c);
                Vector3f e = new Vector3f(dirs[i][j + 1]).mul(r).add(c);
                CosmeticDraw.quad(p, vc, a, b, d, e, n, argb, LIGHT, OVERLAY);
            }
        }
    }

    private static void giantColor(float y, float longitude, float[] out) {
        float band = Mth.sin(y * 9f + 0.6f * Mth.sin(longitude * 2f + y * 3f));
        float f = 0.5f + 0.5f * band;
        out[0] = Mth.lerp(f, 0.18f, 0.55f);
        out[1] = Mth.lerp(f, 0.36f, 0.78f);
        out[2] = Mth.lerp(f, 0.72f, 0.96f);
        if (Math.abs(y - 0.25f) < 0.12f) {
            out[0] *= 0.7f;
            out[1] *= 0.72f;
            out[2] *= 0.85f;
        }
        float dl = Mth.wrapDegrees(longitude * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        if ((dl * dl) / (0.45f * 0.45f) + ((y + 0.3f) * (y + 0.3f)) / (0.13f * 0.13f) < 1f) {
            out[0] = 0.88f;
            out[1] = 0.93f;
            out[2] = 1f;
        }
    }

    private static void moonColor(int i, int j, float y, float[] out) {
        float n = (CosmeticDraw.hash(i * 3.7f, j * 1.9f) - 0.5f) * 0.08f;
        boolean crater = CosmeticDraw.hash(i * 7.1f + 0.3f, j * 2.3f + 0.7f) < 0.18f;
        out[0] = (crater ? 0.58f : 0.86f) + n;
        out[1] = (crater ? 0.34f : 0.56f) + n;
        out[2] = (crater ? 0.2f : 0.31f) + n;
        if (y < -0.85f) {
            out[0] = Mth.lerp(0.5f, out[0], 0.95f);
            out[1] = Mth.lerp(0.5f, out[1], 0.9f);
            out[2] = Mth.lerp(0.5f, out[2], 0.85f);
        }
    }

    private static void ring(PoseStack.Pose p, VertexConsumer vc, Vector3f c) {
        annulus(p, vc, c, GIANT_R * 1.35f, GIANT_R * 1.62f, CosmeticDraw.argb(0.95f, 0.86f, 0.64f, 0.85f));
        annulus(p, vc, c, GIANT_R * 1.7f, GIANT_R * 1.95f, CosmeticDraw.argb(0.86f, 0.78f, 0.6f, 0.55f));
    }

    private static void annulus(PoseStack.Pose p, VertexConsumer vc, Vector3f c, float r0, float r1, int argb) {
        int segments = 32;
        Vector3f n = RING_TILT.transform(new Vector3f(0, 1, 0));
        for (int s = 0; s < segments; s++) {
            float a0 = Mth.TWO_PI * s / segments, a1 = Mth.TWO_PI * (s + 1) / segments;
            Vector3f i0 = RING_TILT.transform(new Vector3f(Mth.cos(a0) * r0, 0, Mth.sin(a0) * r0)).add(c);
            Vector3f o0 = RING_TILT.transform(new Vector3f(Mth.cos(a0) * r1, 0, Mth.sin(a0) * r1)).add(c);
            Vector3f o1 = RING_TILT.transform(new Vector3f(Mth.cos(a1) * r1, 0, Mth.sin(a1) * r1)).add(c);
            Vector3f i1 = RING_TILT.transform(new Vector3f(Mth.cos(a1) * r0, 0, Mth.sin(a1) * r0)).add(c);
            CosmeticDraw.quad(p, vc, i0, o0, o1, i1, n, argb, LIGHT, OVERLAY);
        }
    }

    private static void constellation(PoseStack.Pose p, VertexConsumer vc, Vector3f c, Vector3f right, Vector3f up, float t) {
        float sway = 0.15f * Mth.sin(t * 0.4f);
        float cs = Mth.cos(sway), sn = Mth.sin(sway);
        Vector3f[] pts = new Vector3f[KEY_STARS.length];
        for (int i = 0; i < KEY_STARS.length; i++) {
            float x = KEY_STARS[i][0] * cs - KEY_STARS[i][1] * sn;
            float y = KEY_STARS[i][0] * sn + KEY_STARS[i][1] * cs;
            pts[i] = new Vector3f(c).add(right.x * x + up.x * y, right.y * x + up.y * y, right.z * x + up.z * y);
        }
        Vector3f n = new Vector3f(right).cross(up).normalize();
        int line = CosmeticDraw.argb(0.62f, 0.8f, 1f, 0.32f + 0.1f * Mth.sin(t * 0.8f));
        for (int[] l : KEY_LINES) {
            Vector3f a = pts[l[0]], b = pts[l[1]];
            Vector3f dir = new Vector3f(b).sub(a);
            float len = dir.length();
            dir.div(len);
            Vector3f from = new Vector3f(a).add(new Vector3f(dir).mul(KEY_SIZE[l[0]] * 0.55f));
            Vector3f to = new Vector3f(b).sub(new Vector3f(dir).mul(KEY_SIZE[l[1]] * 0.55f));
            Vector3f w = new Vector3f(dir).cross(n).normalize().mul(0.07f);
            CosmeticDraw.quad(p, vc, new Vector3f(from).sub(w), new Vector3f(to).sub(w), new Vector3f(to).add(w), new Vector3f(from).add(w),
                    n, line, LIGHT, OVERLAY);
        }
        for (int i = 0; i < pts.length; i++) {
            float size = KEY_SIZE[i] * (0.8f + 0.25f * Mth.sin(t * 3.1f + i * 1.9f));
            int argb = i == 0 ? CosmeticDraw.argb(1f, 0.88f, 0.6f, 0.95f) : CosmeticDraw.argb(0.8f, 0.9f, 1f, 0.92f);
            CosmeticDraw.star(p, vc, pts[i], right, up, size, argb, CosmeticDraw.argb(1f, 1f, 1f, 1f), LIGHT, OVERLAY);
        }
    }

    private static void dust(PoseStack.Pose p, VertexConsumer vc, Vector3f right, Vector3f up, float t) {
        for (int i = 0; i < 10; i++) {
            float angle = CosmeticDraw.hash(i * 3.3f) * Mth.TWO_PI + t * 0.1f;
            float radius = 8.5f + CosmeticDraw.hash(i * 5.1f) * 5.5f;
            float y = (CosmeticDraw.hash(i * 7.7f) - 0.5f) * 5f;
            float tw = 0.5f + 0.5f * Mth.sin(t * (1.5f + CosmeticDraw.hash(i)) + i * 2.1f);
            if (tw < 0.15f) continue;
            Vector3f c = new Vector3f(Mth.cos(angle) * radius, y, Mth.sin(angle) * radius);
            CosmeticDraw.star(p, vc, c, right, up, 0.16f + 0.14f * tw, CosmeticDraw.argb(0.75f, 0.85f, 1f, 0.75f * tw),
                    CosmeticDraw.argb(1f, 1f, 1f, 0.9f * tw), LIGHT, OVERLAY);
        }
    }

    /** Little arched door, origin at the bottom centre, front towards -z, swinging open every few seconds. */
    private static void door(PoseStack pose, MultiBufferSource buffers, float t) {
        PoseStack.Pose p = pose.last();
        VertexConsumer solid = buffers.getBuffer(CosmeticDraw.solid());
        int stone = CosmeticDraw.argb(STONE, 1f), trim = CosmeticDraw.argb(TRIM, 1f);
        CosmeticDraw.box(p, solid, -1.5f, -4.0f, -0.35f, -1.1f, 0f, 0.35f, stone, LIGHT, OVERLAY);
        CosmeticDraw.box(p, solid, 1.1f, -4.0f, -0.35f, 1.5f, 0f, 0.35f, stone, LIGHT, OVERLAY);
        CosmeticDraw.box(p, solid, -1.5f, -4.4f, -0.35f, -0.7f, -4.0f, 0.35f, stone, LIGHT, OVERLAY);
        CosmeticDraw.box(p, solid, 0.7f, -4.4f, -0.35f, 1.5f, -4.0f, 0.35f, stone, LIGHT, OVERLAY);
        CosmeticDraw.box(p, solid, -0.7f, -4.75f, -0.35f, 0.7f, -4.4f, 0.35f, stone, LIGHT, OVERLAY);
        CosmeticDraw.box(p, solid, -0.25f, -5.05f, -0.4f, 0.25f, -4.65f, 0.4f, trim, LIGHT, OVERLAY);
        CosmeticDraw.box(p, solid, -1.65f, 0f, -0.45f, 1.65f, 0.3f, 0.45f, stone, LIGHT, OVERLAY);
        CosmeticDraw.box(p, solid, -1.58f, -0.5f, -0.4f, -1.02f, 0f, 0.4f, trim, LIGHT, OVERLAY);
        CosmeticDraw.box(p, solid, 1.02f, -0.5f, -0.4f, 1.58f, 0f, 0.4f, trim, LIGHT, OVERLAY);

        float cycle = CosmeticDraw.frac(t / 7f + 0.3f) * 7f;
        float open = CosmeticDraw.smooth(0f, 0.5f, cycle) * (1f - CosmeticDraw.smooth(1.9f, 2.5f, cycle));
        pose.pushPose();
        pose.translate(-1.1f, 0, 0);
        pose.mulPose(Axis.YP.rotation(open * 75f * Mth.DEG_TO_RAD));
        pose.translate(1.1f, 0, 0);
        PoseStack.Pose leaf = pose.last();
        int leafColor = CosmeticDraw.argb(LEAF, 1f), panel = CosmeticDraw.argb(PANEL, 1f);
        CosmeticDraw.box(leaf, solid, -1.08f, -4.0f, -0.12f, 1.08f, -0.02f, 0.12f, leafColor, LIGHT, OVERLAY);
        CosmeticDraw.box(leaf, solid, -0.68f, -4.38f, -0.12f, 0.68f, -4.0f, 0.12f, leafColor, LIGHT, OVERLAY);
        for (int face = -1; face <= 1; face += 2) {
            float z0 = face < 0 ? -0.17f : 0.12f, z1 = face < 0 ? -0.12f : 0.17f;
            CosmeticDraw.box(leaf, solid, -0.85f, -3.7f, z0, -0.12f, -2.3f, z1, panel, LIGHT, OVERLAY);
            CosmeticDraw.box(leaf, solid, 0.12f, -3.7f, z0, 0.85f, -2.3f, z1, panel, LIGHT, OVERLAY);
            CosmeticDraw.box(leaf, solid, -0.85f, -1.9f, z0, -0.12f, -0.35f, z1, panel, LIGHT, OVERLAY);
            CosmeticDraw.box(leaf, solid, 0.12f, -1.9f, z0, 0.85f, -0.35f, z1, panel, LIGHT, OVERLAY);
            CosmeticDraw.box(leaf, solid, 0.68f, -1.6f, z0 + (face < 0 ? -0.02f : 0.04f), 0.8f, -1.35f, z1 + (face < 0 ? -0.04f : 0.02f),
                    CosmeticDraw.argb(0.05f, 0.04f, 0.08f, 1f), LIGHT, OVERLAY);
        }
        CosmeticDraw.cube(leaf, solid, 0.74f, -2.0f, 0f, 0.13f, 0.13f, 0.26f, trim, LIGHT, OVERLAY);
        pose.popPose();

        // fetched last: requesting another buffer ends the solid one, so the two must not be interleaved
        portal(p, buffers.getBuffer(CosmeticDraw.glow()), t);
    }

    private static void portal(PoseStack.Pose p, VertexConsumer vc, float t) {
        int top = CosmeticDraw.argb(0.36f, 0.24f, 0.78f, 0.97f), bottom = CosmeticDraw.argb(0.05f, 0.08f, 0.3f, 0.97f);
        float x0 = -1.1f, x1 = 1.1f, y0 = -4.0f, y1 = 0f;
        CosmeticDraw.vertex(p, vc, x0, y1, 0, bottom, 0, 1, LIGHT, OVERLAY, 0, 0, -1);
        CosmeticDraw.vertex(p, vc, x1, y1, 0, bottom, 1, 1, LIGHT, OVERLAY, 0, 0, -1);
        CosmeticDraw.vertex(p, vc, x1, y0, 0, top, 1, 0, LIGHT, OVERLAY, 0, 0, -1);
        CosmeticDraw.vertex(p, vc, x0, y0, 0, top, 0, 0, LIGHT, OVERLAY, 0, 0, -1);
        CosmeticDraw.quad(p, vc, -0.7f, -4.0f, 0, 0.7f, -4.0f, 0, 0.7f, -4.4f, 0, -0.7f, -4.4f, 0, 0, 0, -1, top, LIGHT, OVERLAY);
        Vector3f right = new Vector3f(1, 0, 0), up = new Vector3f(0, -1, 0);
        float[][] stars = {{-0.5f, -3.1f}, {0.45f, -2.2f}, {-0.2f, -1.0f}, {0.55f, -3.7f}};
        for (int i = 0; i < stars.length; i++) {
            float tw = 0.6f + 0.4f * Mth.sin(t * 2.4f + i * 1.7f);
            for (int face = -1; face <= 1; face += 2) {
                Vector3f c = new Vector3f(stars[i][0], stars[i][1], face * 0.02f);
                CosmeticDraw.star(p, vc, c, right, up, 0.28f * tw, CosmeticDraw.argb(0.8f, 0.9f, 1f, 0.9f),
                        CosmeticDraw.argb(1f, 1f, 1f, 1f), LIGHT, OVERLAY);
            }
        }
    }
}
