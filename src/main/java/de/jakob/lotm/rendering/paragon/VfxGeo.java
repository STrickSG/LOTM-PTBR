package de.jakob.lotm.rendering.paragon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Geometry for effects: 4-ray stars, ribbons, shells, billboards.
 * All coordinates are local (relative to the origin of the current effect, see VfxCtx.begin).
 */
final class VfxGeo {
    static final float TAU = HoloShapes.TAU;
    static final float PI = (float) Math.PI;

    // camera directions in the world and the camera position relative to the current origin
    static float lx, ly, lz, ux, uy, uz;
    static float cx, cy, cz;

    private VfxGeo() {}

    static void setCamera(Camera camera) {
        Vector3f l = camera.getLeftVector();
        Vector3f u = camera.getUpVector();
        lx = l.x; ly = l.y; lz = l.z;
        ux = u.x; uy = u.y; uz = u.z;
    }

    static void setOrigin(Vec3 cam, Vec3 origin) {
        cx = (float) (cam.x - origin.x);
        cy = (float) (cam.y - origin.y);
        cz = (float) (cam.z - origin.z);
    }

    /** A deterministic "random" 0..1 by number. */
    static float rnd(int seed) {
        int h = seed * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return (h & 0xFFFFFF) / 16777216f;
    }

    /** A point in the plane facing the camera. */
    static void bb(VertexConsumer vc, Matrix4f m, float x, float y, float z, float px, float py,
                   int r, int g, int b, int a) {
        HoloShapes.vert(vc, m, x + lx * px + ux * py, y + ly * px + uy * py, z + lz * px + uz * py, r, g, b, a);
    }

    /** A four-ray glint star. rot - rotation in the screen plane. */
    static void sparkle(VertexConsumer vc, Matrix4f m, float x, float y, float z, float size, float rot,
                        int r, int g, int b, int a) {
        float ri = size * 0.2f;
        int aIn = (int) (a * 0.55f);
        for (int k = 0; k < 4; k++) {
            float t = rot + k * (TAU / 4f);
            float ta = t - TAU / 8f, tb = t + TAU / 8f;
            bb(vc, m, x, y, z, 0, 0, r, g, b, a);
            bb(vc, m, x, y, z, Mth.cos(ta) * ri, Mth.sin(ta) * ri, r, g, b, aIn);
            bb(vc, m, x, y, z, Mth.cos(t) * size, Mth.sin(t) * size, r, g, b, 0);
            bb(vc, m, x, y, z, Mth.cos(tb) * ri, Mth.sin(tb) * ri, r, g, b, aIn);
        }
    }

    /** A billboard disc with a gradient from the center to the edge. */
    static void discBB(VertexConsumer vc, Matrix4f m, float x, float y, float z, float radius,
                       int r0, int g0, int b0, int a0, int r1, int g1, int b1, int a1, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = TAU * i / seg, t1 = TAU * (i + 1) / seg;
            bb(vc, m, x, y, z, 0, 0, r0, g0, b0, a0);
            bb(vc, m, x, y, z, Mth.cos(t0) * radius, Mth.sin(t0) * radius, r1, g1, b1, a1);
            bb(vc, m, x, y, z, Mth.cos(t1) * radius, Mth.sin(t1) * radius, r1, g1, b1, a1);
            bb(vc, m, x, y, z, 0, 0, r0, g0, b0, a0);
        }
    }

    /** Soft glow: bright center, transparent edge. */
    static void glow(VertexConsumer vc, Matrix4f m, float x, float y, float z, float radius,
                     int r, int g, int b, int a) {
        discBB(vc, m, x, y, z, radius, r, g, b, a, r, g, b, 0, 12);
    }

    /** A billboard ring with an alpha gradient. */
    static void annulusBB(VertexConsumer vc, Matrix4f m, float x, float y, float z, float rIn, float rOut,
                          int r, int g, int b, int aIn, int aOut, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = TAU * i / seg, t1 = TAU * (i + 1) / seg;
            float c0 = Mth.cos(t0), s0 = Mth.sin(t0), c1 = Mth.cos(t1), s1 = Mth.sin(t1);
            bb(vc, m, x, y, z, c0 * rIn, s0 * rIn, r, g, b, aIn);
            bb(vc, m, x, y, z, c1 * rIn, s1 * rIn, r, g, b, aIn);
            bb(vc, m, x, y, z, c1 * rOut, s1 * rOut, r, g, b, aOut);
            bb(vc, m, x, y, z, c0 * rOut, s0 * rOut, r, g, b, aOut);
        }
    }

    /** A spike ray from the disc outward (for sun rays). */
    static void spike(VertexConsumer vc, Matrix4f m, float x, float y, float z, float baseR, float tipR,
                      float ang, float halfAng, int r, int g, int b, int aBase) {
        bb(vc, m, x, y, z, Mth.cos(ang - halfAng) * baseR, Mth.sin(ang - halfAng) * baseR, r, g, b, aBase);
        bb(vc, m, x, y, z, Mth.cos(ang) * tipR, Mth.sin(ang) * tipR, r, g, b, 0);
        bb(vc, m, x, y, z, Mth.cos(ang) * tipR, Mth.sin(ang) * tipR, r, g, b, 0);
        bb(vc, m, x, y, z, Mth.cos(ang + halfAng) * baseR, Mth.sin(ang + halfAng) * baseR, r, g, b, aBase);
    }

    /** An arc loop in the screen plane (prominence): leaves the circle rBase and returns. */
    static void arcBB(VertexConsumer vc, Matrix4f m, float x, float y, float z, float rBase, float h,
                      float a0, float da, float width, int r, int g, int b, int alpha, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = (float) i / seg, t1 = (float) (i + 1) / seg;
            float ang0 = a0 + da * t0, ang1 = a0 + da * t1;
            float e0 = Mth.sin(PI * t0), e1 = Mth.sin(PI * t1);
            float rho0 = rBase + h * (float) Math.pow(e0, 0.8), rho1 = rBase + h * (float) Math.pow(e1, 0.8);
            float w0 = width * (0.35f + 0.65f * e0), w1 = width * (0.35f + 0.65f * e1);
            int al0 = (int) (alpha * (0.25f + 0.75f * e0)), al1 = (int) (alpha * (0.25f + 0.75f * e1));
            bb(vc, m, x, y, z, Mth.cos(ang0) * (rho0 - w0), Mth.sin(ang0) * (rho0 - w0), r, g, b, al0);
            bb(vc, m, x, y, z, Mth.cos(ang0) * (rho0 + w0), Mth.sin(ang0) * (rho0 + w0), r, g, b, al0);
            bb(vc, m, x, y, z, Mth.cos(ang1) * (rho1 + w1), Mth.sin(ang1) * (rho1 + w1), r, g, b, al1);
            bb(vc, m, x, y, z, Mth.cos(ang1) * (rho1 - w1), Mth.sin(ang1) * (rho1 - w1), r, g, b, al1);
        }
    }

    /** A "streak" ribbon in a spiral around a vertical axis: a crescent, as in the star pillar. */
    static void swoosh(VertexConsumer vc, Matrix4f m, float radius, float y0, float pitch, float a0, float arc,
                       float maxW, int r, int g, int b, int alpha, int segs) {
        for (int i = 0; i < segs; i++) {
            float t0 = (float) i / segs, t1 = (float) (i + 1) / segs;
            float th0 = a0 + arc * t0, th1 = a0 + arc * t1;
            float e0 = Mth.sin(PI * t0), e1 = Mth.sin(PI * t1);
            float w0 = maxW * (float) Math.pow(e0, 0.9), w1 = maxW * (float) Math.pow(e1, 0.9);
            float yc0 = y0 + pitch * t0, yc1 = y0 + pitch * t1;
            float x0 = Mth.cos(th0) * radius, z0 = Mth.sin(th0) * radius;
            float x1 = Mth.cos(th1) * radius, z1 = Mth.sin(th1) * radius;
            int al0 = (int) (alpha * e0), al1 = (int) (alpha * e1);
            HoloShapes.vert(vc, m, x0, yc0 + w0, z0, r, g, b, al0);
            HoloShapes.vert(vc, m, x1, yc1 + w1, z1, r, g, b, al1);
            HoloShapes.vert(vc, m, x1, yc1 - w1, z1, r, g, b, al1);
            HoloShapes.vert(vc, m, x0, yc0 - w0, z0, r, g, b, al0);
        }
    }

    /** A segment ribbon turned to face the camera. */
    static void streak(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
                       float w0, float w1, int r, int g, int b, int a0, int a1) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float mx = (x0 + x1) / 2f - cx, my = (y0 + y1) / 2f - cy, mz = (z0 + z1) / 2f - cz;
        float px = dy * mz - dz * my, py = dz * mx - dx * mz, pz = dx * my - dy * mx;
        float len = Mth.sqrt(px * px + py * py + pz * pz);
        if (len < 1e-5f) {
            return;
        }
        px /= len; py /= len; pz /= len;
        HoloShapes.vert(vc, m, x0 + px * w0, y0 + py * w0, z0 + pz * w0, r, g, b, a0);
        HoloShapes.vert(vc, m, x1 + px * w1, y1 + py * w1, z1 + pz * w1, r, g, b, a1);
        HoloShapes.vert(vc, m, x1 - px * w1, y1 - py * w1, z1 - pz * w1, r, g, b, a1);
        HoloShapes.vert(vc, m, x0 - px * w0, y0 - py * w0, z0 - pz * w0, r, g, b, a0);
    }

    /**
     * A shell (an ellipsoid or part of it) with a "Fresnel" glow at the edge: toward the silhouette edge the alpha grows.
     * facets - faces of different brightness; aBorder > 0 draws light face edges (glass dome).
     */
    static void shell(VertexConsumer vc, Matrix4f m, float x, float y, float z, float rx, float ry, float rz,
                      float latFrom, float latTo, int latSeg, int lonSeg, int r, int g, int b,
                      int aBase, int aEdge, int aBorder, boolean facets, float time, int seed) {
        int rows = latSeg + 1, cols = lonSeg + 1;
        float[][] px = new float[rows][cols], py = new float[rows][cols], pz = new float[rows][cols];
        int[][] pa = new int[rows][cols];
        for (int i = 0; i < rows; i++) {
            float lat = latFrom + (latTo - latFrom) * i / latSeg;
            float cl = Mth.cos(lat), sl = Mth.sin(lat);
            for (int j = 0; j < cols; j++) {
                float lon = TAU * j / lonSeg;
                float ux_ = cl * Mth.cos(lon), uy_ = sl, uz_ = cl * Mth.sin(lon);
                px[i][j] = x + rx * ux_;
                py[i][j] = y + ry * uy_;
                pz[i][j] = z + rz * uz_;
                float nx = ux_ / rx, ny = uy_ / ry, nz = uz_ / rz;
                float nl = Mth.sqrt(nx * nx + ny * ny + nz * nz);
                float vx = cx - px[i][j], vy = cy - py[i][j], vz = cz - pz[i][j];
                float vl = Mth.sqrt(vx * vx + vy * vy + vz * vz);
                float d = (nl < 1e-5f || vl < 1e-5f) ? 0f : Math.abs((nx * vx + ny * vy + nz * vz) / (nl * vl));
                float e = 1f - d;
                pa[i][j] = aBase + (int) (aEdge * e * e);
            }
        }
        for (int i = 0; i < latSeg; i++) {
            for (int j = 0; j < lonSeg; j++) {
                float h = rnd(seed + i * 57 + j);
                float f = facets ? 0.55f + 0.45f * h : 1f;
                HoloShapes.vert(vc, m, px[i][j], py[i][j], pz[i][j], r, g, b, (int) (pa[i][j] * f));
                HoloShapes.vert(vc, m, px[i][j + 1], py[i][j + 1], pz[i][j + 1], r, g, b, (int) (pa[i][j + 1] * f));
                HoloShapes.vert(vc, m, px[i + 1][j + 1], py[i + 1][j + 1], pz[i + 1][j + 1], r, g, b,
                        (int) (pa[i + 1][j + 1] * f));
                HoloShapes.vert(vc, m, px[i + 1][j], py[i + 1][j], pz[i + 1][j], r, g, b, (int) (pa[i + 1][j] * f));
                if (aBorder > 0) {
                    float[] qx = {px[i][j], px[i][j + 1], px[i + 1][j + 1], px[i + 1][j]};
                    float[] qy = {py[i][j], py[i][j + 1], py[i + 1][j + 1], py[i + 1][j]};
                    float[] qz = {pz[i][j], pz[i][j + 1], pz[i + 1][j + 1], pz[i + 1][j]};
                    float mx = (qx[0] + qx[1] + qx[2] + qx[3]) / 4f, my = (qy[0] + qy[1] + qy[2] + qy[3]) / 4f,
                            mz = (qz[0] + qz[1] + qz[2] + qz[3]) / 4f;
                    float[] ix = new float[4], iy = new float[4], iz = new float[4];
                    for (int k = 0; k < 4; k++) {
                        ix[k] = qx[k] + (mx - qx[k]) * 0.1f;
                        iy[k] = qy[k] + (my - qy[k]) * 0.1f;
                        iz[k] = qz[k] + (mz - qz[k]) * 0.1f;
                    }
                    float shimmer = 0.7f + 0.3f * Mth.sin(time * 3.5f + h * TAU);
                    int ab = (int) (aBorder * (0.6f + 0.4f * h) * shimmer);
                    for (int k = 0; k < 4; k++) {
                        int k2 = (k + 1) % 4;
                        HoloShapes.vert(vc, m, qx[k], qy[k], qz[k], r, g, b, ab);
                        HoloShapes.vert(vc, m, qx[k2], qy[k2], qz[k2], r, g, b, ab);
                        HoloShapes.vert(vc, m, ix[k2], iy[k2], iz[k2], r, g, b, 0);
                        HoloShapes.vert(vc, m, ix[k], iy[k], iz[k], r, g, b, 0);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ extra geometry

    static void tri(VertexConsumer vc, Matrix4f m, int r, int g, int b, int a,
                    float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
        HoloShapes.quad(vc, m, r, g, b, a, x1, y1, z1, x2, y2, z2, x3, y3, z3, x3, y3, z3);
    }

    private static void sq(VertexConsumer vc, Matrix4f m, int r, int g, int b, float f,
                           float x1, float y1, float z1, float x2, float y2, float z2,
                           float x3, float y3, float z3, float x4, float y4, float z4) {
        HoloShapes.quad(vc, m, (int) (r * f), (int) (g * f), (int) (b * f), 255,
                x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4);
    }

    /** An opaque box with "lighting": the top is lighter, the bottom darker. */
    static void shadedBox(VertexConsumer vc, Matrix4f m, int r, int g, int b,
                          float x0, float y0, float z0, float x1, float y1, float z1) {
        sq(vc, m, r, g, b, 1.00f, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        sq(vc, m, r, g, b, 0.55f, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        sq(vc, m, r, g, b, 0.85f, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        sq(vc, m, r, g, b, 0.65f, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        sq(vc, m, r, g, b, 0.75f, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        sq(vc, m, r, g, b, 0.70f, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
    }

    /** A vertical cylindrical wall (opaque, with simple lighting by angle). */
    static void cylY(VertexConsumer vc, Matrix4f m, int r, int g, int b, float rad, float y0, float y1, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = TAU * i / seg, t1 = TAU * (i + 1) / seg;
            float f = 0.62f + 0.38f * Mth.cos((t0 + t1) / 2f - 0.8f);
            sq(vc, m, r, g, b, f, Mth.cos(t0) * rad, y0, Mth.sin(t0) * rad, Mth.cos(t1) * rad, y0, Mth.sin(t1) * rad,
                    Mth.cos(t1) * rad, y1, Mth.sin(t1) * rad, Mth.cos(t0) * rad, y1, Mth.sin(t0) * rad);
        }
    }

    /** A ribbon lying on the XZ plane (crack, stream) between two points. */
    static void flatLineXZ(VertexConsumer vc, Matrix4f m, float x0, float z0, float x1, float z1, float y, float w,
                           int r, int g, int b, int a0, int a1) {
        float dx = x1 - x0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dz * dz);
        if (len < 1e-5f) {
            return;
        }
        float px = -dz / len * w, pz = dx / len * w;
        HoloShapes.vert(vc, m, x0 + px, y, z0 + pz, r, g, b, a0);
        HoloShapes.vert(vc, m, x1 + px, y, z1 + pz, r, g, b, a1);
        HoloShapes.vert(vc, m, x1 - px, y, z1 - pz, r, g, b, a1);
        HoloShapes.vert(vc, m, x0 - px, y, z0 - pz, r, g, b, a0);
    }

    /** A spiral ribbon in the screen plane (a funnel arm). */
    static void spiralBB(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r0, float r1, float a0,
                         float turns, float w0, float w1, int r, int g, int b, int alpha, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = (float) i / seg, t1 = (float) (i + 1) / seg;
            float ang0 = a0 + turns * TAU * t0, ang1 = a0 + turns * TAU * t1;
            float rho0 = r0 + (r1 - r0) * t0, rho1 = r0 + (r1 - r0) * t1;
            float wd0 = w0 + (w1 - w0) * t0, wd1 = w0 + (w1 - w0) * t1;
            bb(vc, m, x, y, z, Mth.cos(ang0) * (rho0 - wd0), Mth.sin(ang0) * (rho0 - wd0), r, g, b, alpha);
            bb(vc, m, x, y, z, Mth.cos(ang0) * (rho0 + wd0), Mth.sin(ang0) * (rho0 + wd0), r, g, b, alpha);
            bb(vc, m, x, y, z, Mth.cos(ang1) * (rho1 + wd1), Mth.sin(ang1) * (rho1 + wd1), r, g, b, alpha);
            bb(vc, m, x, y, z, Mth.cos(ang1) * (rho1 - wd1), Mth.sin(ang1) * (rho1 - wd1), r, g, b, alpha);
        }
    }

    /** A sector of a billboard ring (for the kaleidoscope). */
    static void sectorBB(VertexConsumer vc, Matrix4f m, float x, float y, float z, float rIn, float rOut,
                         float a0, float a1, int r, int g, int b, int aIn, int aOut, int seg) {
        for (int i = 0; i < seg; i++) {
            float t0 = a0 + (a1 - a0) * i / seg, t1 = a0 + (a1 - a0) * (i + 1) / seg;
            float c0 = Mth.cos(t0), s0 = Mth.sin(t0), c1 = Mth.cos(t1), s1 = Mth.sin(t1);
            bb(vc, m, x, y, z, c0 * rIn, s0 * rIn, r, g, b, aIn);
            bb(vc, m, x, y, z, c1 * rIn, s1 * rIn, r, g, b, aIn);
            bb(vc, m, x, y, z, c1 * rOut, s1 * rOut, r, g, b, aOut);
            bb(vc, m, x, y, z, c0 * rOut, s0 * rOut, r, g, b, aOut);
        }
    }

    /** Color from HSV (h, s, v in 0..1) -> {r,g,b} 0..255. */
    static int[] hsv(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        float c = v * s, hh = h * 6f;
        float x = c * (1f - Math.abs(hh % 2f - 1f));
        float rr = 0, gg = 0, bl = 0;
        if (hh < 1) { rr = c; gg = x; }
        else if (hh < 2) { rr = x; gg = c; }
        else if (hh < 3) { gg = c; bl = x; }
        else if (hh < 4) { gg = x; bl = c; }
        else if (hh < 5) { rr = x; bl = c; }
        else { rr = c; bl = x; }
        float mm = v - c;
        return new int[]{(int) ((rr + mm) * 255), (int) ((gg + mm) * 255), (int) ((bl + mm) * 255)};
    }

    /** A chevron ("arrow") on a cylindrical wall of radius R: dir=+1 tip up, -1 down. */
    static void chevronWall(VertexConsumer vc, Matrix4f m, float R, float theta, float y, float dir, float sz,
                            int r, int g, int b, int a) {
        float px = R * Mth.cos(theta), pz = R * Mth.sin(theta);
        float tx = -Mth.sin(theta), tz = Mth.cos(theta);
        float t = sz * 0.28f * dir;
        float lx = px - tx * sz, lz = pz - tz * sz, rx = px + tx * sz, rz = pz + tz * sz;
        float by = y - dir * sz * 0.5f, ay = y + dir * sz * 0.5f;
        HoloShapes.quad(vc, m, r, g, b, a, lx, by, lz, px, ay, pz, px, ay - t, pz, lx, by - t, lz);
        HoloShapes.quad(vc, m, r, g, b, a, px, ay, pz, rx, by, rz, rx, by - t, rz, px, ay - t, pz);
    }

    /** A line (stroke) in the screen plane: (x0,y0)-(x1,y1) are offsets from the center (x,y,z) along the camera's "left/up". */
    static void lineBB(VertexConsumer vc, Matrix4f m, float x, float y, float z, float x0, float y0, float x1, float y1,
                       float w, int r, int g, int b, int a) {
        float dx = x1 - x0, dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (len < 1e-6f) {
            return;
        }
        float px = -dy / len * w, py = dx / len * w;
        bb(vc, m, x, y, z, x0 + px, y0 + py, r, g, b, a);
        bb(vc, m, x, y, z, x1 + px, y1 + py, r, g, b, a);
        bb(vc, m, x, y, z, x1 - px, y1 - py, r, g, b, a);
        bb(vc, m, x, y, z, x0 - px, y0 - py, r, g, b, a);
    }
}
