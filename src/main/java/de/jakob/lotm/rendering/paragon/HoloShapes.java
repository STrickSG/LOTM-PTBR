package de.jakob.lotm.rendering.paragon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Simple geometry for the hologram: rings, cylinders, boxes. All colored with alpha. */
final class HoloShapes {
    static final float TAU = (float) (Math.PI * 2.0);

    private HoloShapes() {}

    static void vert(VertexConsumer vc, Matrix4f m, float x, float y, float z, int r, int g, int b, int a) {
        vc.addVertex(m, x, y, z).setColor(r, g, b, Mth.clamp(a, 0, 255));
    }

    static void quad(VertexConsumer vc, Matrix4f m, int r, int g, int b, int a,
                     float x1, float y1, float z1, float x2, float y2, float z2,
                     float x3, float y3, float z3, float x4, float y4, float z4) {
        vert(vc, m, x1, y1, z1, r, g, b, a);
        vert(vc, m, x2, y2, z2, r, g, b, a);
        vert(vc, m, x3, y3, z3, r, g, b, a);
        vert(vc, m, x4, y4, z4, r, g, b, a);
    }

    /** Ring/sector in the XY plane. rIn = 0 gives a disc. */
    static void ringXY(VertexConsumer vc, Matrix4f m, int r, int g, int b, float cx, float cy, float z,
                       float rIn, float rOut, float a0, float a1, int alpha, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = a0 + (a1 - a0) * i / seg;
            float t1 = a0 + (a1 - a0) * (i + 1) / seg;
            float c0 = Mth.cos(t0), s0 = Mth.sin(t0), c1 = Mth.cos(t1), s1 = Mth.sin(t1);
            quad(vc, m, r, g, b, alpha,
                    cx + c0 * rOut, cy + s0 * rOut, z, cx + c1 * rOut, cy + s1 * rOut, z,
                    cx + c1 * rIn, cy + s1 * rIn, z, cx + c0 * rIn, cy + s0 * rIn, z);
        }
    }

    /** Ring/sector in the horizontal XZ plane at height y. */
    static void ringXZ(VertexConsumer vc, Matrix4f m, int r, int g, int b, float cx, float y, float cz,
                       float rIn, float rOut, float a0, float a1, int alpha, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = a0 + (a1 - a0) * i / seg;
            float t1 = a0 + (a1 - a0) * (i + 1) / seg;
            float c0 = Mth.cos(t0), s0 = Mth.sin(t0), c1 = Mth.cos(t1), s1 = Mth.sin(t1);
            quad(vc, m, r, g, b, alpha,
                    cx + c0 * rOut, y, cz + s0 * rOut, cx + c1 * rOut, y, cz + s1 * rOut,
                    cx + c1 * rIn, y, cz + s1 * rIn, cx + c0 * rIn, y, cz + s0 * rIn);
        }
    }

    /** Side wall of a cylinder along the Z axis (for the thickness of the magnifier rim). */
    static void wallZ(VertexConsumer vc, Matrix4f m, int r, int g, int b, float radius,
                      float zFront, float zBack, int alpha, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = TAU * i / seg, t1 = TAU * (i + 1) / seg;
            float x0 = Mth.cos(t0) * radius, y0 = Mth.sin(t0) * radius;
            float x1 = Mth.cos(t1) * radius, y1 = Mth.sin(t1) * radius;
            quad(vc, m, r, g, b, alpha, x0, y0, zFront, x1, y1, zFront, x1, y1, zBack, x0, y0, zBack);
        }
    }

    /** A vertical light cone/cylinder with a transparency gradient. */
    static void beam(VertexConsumer vc, Matrix4f m, int r, int g, int b, float y0, float y1,
                     float rad0, float rad1, int alpha0, int alpha1, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = TAU * i / seg, t1 = TAU * (i + 1) / seg;
            float c0 = Mth.cos(t0), s0 = Mth.sin(t0), c1 = Mth.cos(t1), s1 = Mth.sin(t1);
            vert(vc, m, c0 * rad0, y0, s0 * rad0, r, g, b, alpha0);
            vert(vc, m, c1 * rad0, y0, s1 * rad0, r, g, b, alpha0);
            vert(vc, m, c1 * rad1, y1, s1 * rad1, r, g, b, alpha1);
            vert(vc, m, c0 * rad1, y1, s0 * rad1, r, g, b, alpha1);
        }
    }

    static void box(VertexConsumer vc, Matrix4f m, int r, int g, int b, int a,
                    float x0, float y0, float z0, float x1, float y1, float z1) {
        quad(vc, m, r, g, b, a, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1); // front
        quad(vc, m, r, g, b, a, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0); // back
        quad(vc, m, r, g, b, a, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0); // left
        quad(vc, m, r, g, b, a, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1); // right
        quad(vc, m, r, g, b, a, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0); // top
        quad(vc, m, r, g, b, a, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1); // bottom
    }

    /** The magnifier in local coordinates: lens center at (0,0), the handle goes down along -Y. */
    static void lens(VertexConsumer vc, Matrix4f m, float a) {
        float rOut = 0.30f, rIn = 0.255f, zf = 0.025f, zb = -0.025f;
        int rim = (int) (235 * a);
        // rim
        ringXY(vc, m, 190, 245, 255, 0, 0, zf, rIn, rOut, 0, TAU, rim, 32);
        ringXY(vc, m, 150, 225, 245, 0, 0, zb, rIn, rOut, 0, TAU, (int) (rim * 0.8f), 32);
        wallZ(vc, m, 170, 235, 250, rOut, zf, zb, (int) (rim * 0.7f), 32);
        wallZ(vc, m, 120, 200, 230, rIn, zf, zb, (int) (rim * 0.6f), 32);
        // glass and glint
        ringXY(vc, m, 120, 220, 255, 0, 0, 0, 0, rIn, 0, TAU, (int) (34 * a), 28);
        quad(vc, m, 255, 255, 255, (int) (95 * a),
                -0.19f, 0.07f, 0.01f, -0.08f, 0.18f, 0.01f, -0.04f, 0.14f, 0.01f, -0.15f, 0.03f, 0.01f);
        // handle and cuff
        box(vc, m, 150, 225, 245, (int) (210 * a), -0.03f, -rOut - 0.30f, -0.02f, 0.03f, -rOut + 0.005f, 0.02f);
        box(vc, m, 215, 250, 255, (int) (235 * a), -0.042f, -rOut - 0.02f, -0.03f, 0.042f, -rOut + 0.03f, 0.03f);
    }
}
