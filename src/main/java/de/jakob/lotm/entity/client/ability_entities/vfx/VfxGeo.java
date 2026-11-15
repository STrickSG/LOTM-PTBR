package de.jakob.lotm.entity.client.ability_entities.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public final class VfxGeo {

    private VfxGeo() {
    }

    public static int argb(float a, float r, float g, float b) {
        return (to255(a) << 24) | (to255(r) << 16) | (to255(g) << 8) | to255(b);
    }

    public static int withAlpha(int rgb, float alpha) {
        return (to255(alpha) << 24) | (rgb & 0xFFFFFF);
    }

    private static int to255(float v) {
        return Mth.clamp((int) (v * 255.0F), 0, 255);
    }

    private static void v(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, int color) {
        c.addVertex(p, x, y, z).setColor(color);
    }

    public static void disc(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz,
                            float ux, float uy, float uz, float vx, float vy, float vz,
                            float radius, int centerColor, int edgeColor, int segments) {
        float step = Mth.TWO_PI / segments;
        for (int i = 0; i < segments; i++) {
            float a0 = i * step;
            float a1 = a0 + step;
            float c0 = Mth.cos(a0) * radius, s0 = Mth.sin(a0) * radius;
            float c1 = Mth.cos(a1) * radius, s1 = Mth.sin(a1) * radius;
            v(c, p, cx, cy, cz, centerColor);
            v(c, p, cx + ux * c0 + vx * s0, cy + uy * c0 + vy * s0, cz + uz * c0 + vz * s0, edgeColor);
            v(c, p, cx + ux * c1 + vx * s1, cy + uy * c1 + vy * s1, cz + uz * c1 + vz * s1, edgeColor);
            v(c, p, cx, cy, cz, centerColor);
        }
    }

    public static void flatDisc(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz,
                                float radius, int centerColor, int edgeColor, int segments) {
        disc(c, p, cx, cy, cz, 1, 0, 0, 0, 0, 1, radius, centerColor, edgeColor, segments);
    }

    public static void glow(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float radius,
                            int centerColor, Vector3f left, Vector3f up) {
        disc(c, p, x, y, z, up.x, up.y, up.z, left.x, left.y, left.z, radius, centerColor, centerColor & 0xFFFFFF, 16);
    }

    public static void arc(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz,
                           float ux, float uy, float uz, float vx, float vy, float vz,
                           float radius, float width, float start, float sweep, int color, int segments) {
        int clear = color & 0xFFFFFF;
        float rIn = Math.max(0, radius - width);
        float rOut = radius + width;
        float step = sweep / segments;
        for (int i = 0; i < segments; i++) {
            float a0 = start + i * step;
            float a1 = a0 + step;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float dx0 = ux * c0 + vx * s0, dy0 = uy * c0 + vy * s0, dz0 = uz * c0 + vz * s0;
            float dx1 = ux * c1 + vx * s1, dy1 = uy * c1 + vy * s1, dz1 = uz * c1 + vz * s1;
            v(c, p, cx + dx0 * rIn, cy + dy0 * rIn, cz + dz0 * rIn, clear);
            v(c, p, cx + dx0 * radius, cy + dy0 * radius, cz + dz0 * radius, color);
            v(c, p, cx + dx1 * radius, cy + dy1 * radius, cz + dz1 * radius, color);
            v(c, p, cx + dx1 * rIn, cy + dy1 * rIn, cz + dz1 * rIn, clear);
            v(c, p, cx + dx0 * radius, cy + dy0 * radius, cz + dz0 * radius, color);
            v(c, p, cx + dx0 * rOut, cy + dy0 * rOut, cz + dz0 * rOut, clear);
            v(c, p, cx + dx1 * rOut, cy + dy1 * rOut, cz + dz1 * rOut, clear);
            v(c, p, cx + dx1 * radius, cy + dy1 * radius, cz + dz1 * radius, color);
        }
    }

    public static void flatRing(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz,
                                float radius, float width, int color, int segments) {
        arc(c, p, cx, cy, cz, 1, 0, 0, 0, 0, 1, radius, width, 0, Mth.TWO_PI, color, segments);
    }

    public static void flatArc(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz,
                               float radius, float width, float start, float sweep, int color, int segments) {
        arc(c, p, cx, cy, cz, 1, 0, 0, 0, 0, 1, radius, width, start, sweep, color, segments);
    }

    public static void flatLine(VertexConsumer c, PoseStack.Pose p, float y, float x0, float z0, float x1, float z1,
                                float width, int color) {
        float dx = x1 - x0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dz * dz);
        if (len < 1e-5F) return;
        float nx = -dz / len * width, nz = dx / len * width;
        int clear = color & 0xFFFFFF;
        v(c, p, x0, y, z0, color);
        v(c, p, x0 + nx, y, z0 + nz, clear);
        v(c, p, x1 + nx, y, z1 + nz, clear);
        v(c, p, x1, y, z1, color);
        v(c, p, x0, y, z0, color);
        v(c, p, x1, y, z1, color);
        v(c, p, x1 - nx, y, z1 - nz, clear);
        v(c, p, x0 - nx, y, z0 - nz, clear);
    }

    public static void beam(VertexConsumer c, PoseStack.Pose p,
                            float ax, float ay, float az, float bx, float by, float bz,
                            float widthA, float widthB, int colorA, int colorB, Vector3f look) {
        float tx = bx - ax, ty = by - ay, tz = bz - az;
        float wx = ty * look.z - tz * look.y;
        float wy = tz * look.x - tx * look.z;
        float wz = tx * look.y - ty * look.x;
        float m = Mth.sqrt(wx * wx + wy * wy + wz * wz);
        if (m < 1e-5F) return;
        wx /= m;
        wy /= m;
        wz /= m;
        int clearA = colorA & 0xFFFFFF;
        int clearB = colorB & 0xFFFFFF;
        for (int side = -1; side <= 1; side += 2) {
            float sxA = wx * widthA * side, syA = wy * widthA * side, szA = wz * widthA * side;
            float sxB = wx * widthB * side, syB = wy * widthB * side, szB = wz * widthB * side;
            if (side < 0) {
                v(c, p, ax, ay, az, colorA);
                v(c, p, ax + sxA, ay + syA, az + szA, clearA);
                v(c, p, bx + sxB, by + syB, bz + szB, clearB);
                v(c, p, bx, by, bz, colorB);
            } else {
                v(c, p, ax, ay, az, colorA);
                v(c, p, bx, by, bz, colorB);
                v(c, p, bx + sxB, by + syB, bz + szB, clearB);
                v(c, p, ax + sxA, ay + syA, az + szA, clearA);
            }
        }
    }

    public static void star(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float size, float thickness,
                            float rotation, int color, Vector3f left, Vector3f up, Vector3f look) {
        for (int i = 0; i < 2; i++) {
            float a = rotation + i * Mth.HALF_PI;
            float ca = Mth.cos(a), sa = Mth.sin(a);
            float dx = left.x * ca + up.x * sa, dy = left.y * ca + up.y * sa, dz = left.z * ca + up.z * sa;
            beam(c, p, x - dx * size, y - dy * size, z - dz * size, x, y, z,
                    0, thickness, color & 0xFFFFFF, color, look);
            beam(c, p, x, y, z, x + dx * size, y + dy * size, z + dz * size,
                    thickness, 0, color, color & 0xFFFFFF, look);
        }
    }
}
