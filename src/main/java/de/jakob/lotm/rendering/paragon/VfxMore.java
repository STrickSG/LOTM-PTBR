package de.jakob.lotm.rendering.paragon;

import de.jakob.lotm.LOTMCraft;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import static de.jakob.lotm.rendering.paragon.VfxEffects.PI;
import static de.jakob.lotm.rendering.paragon.VfxEffects.TAU;
import static de.jakob.lotm.rendering.paragon.VfxEffects.ease;
import static de.jakob.lotm.rendering.paragon.VfxEffects.fio;
import static de.jakob.lotm.rendering.paragon.VfxGeo.rnd;
import static de.jakob.lotm.rendering.paragon.VfxMagic.c01;
import static de.jakob.lotm.rendering.paragon.VfxMagic.easeIn;
import static de.jakob.lotm.rendering.paragon.VfxMagic.easeOut;
import static de.jakob.lotm.rendering.paragon.VfxText.argb;

/** Third batch of effects: fall, transport, fortress, seal, learning, maze, int, dist_inf, cor_know. */
final class VfxMore {
    private VfxMore() {}

    // ================================================================== /fall
    /** A fireball at the aim point shrinks to a point for 2 seconds and turns into a 5x5 pillar of fire. */
    static final class Fall extends VfxEffects.Effect {
        private static final float BALL_END = 2.0f;
        private static final float PILLAR_AT = 2.15f;
        private static final float H = 36f;
        private static final float RAD = 7.5f; // pillar 15x15 blocks (3 times wider)

        private final Vec3 hit;
        private final Vec3 normal;

        Fall(long start, Vec3 hit, Vec3 normal) {
            super(start, 5.6f);
            this.hit = hit;
            this.normal = normal.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : normal.normalize();
        }

        private float pillarFade(float s) {
            return c01((s - PILLAR_AT) / 0.3f) * (1f - easeIn((s - 4.7f) / 0.9f));
        }

        @Override
        void renderAlpha(VfxCtx c, float s) {
            if (s < PILLAR_AT) {
                return;
            }
            float f = pillarFade(s);
            Matrix4f m = c.begin(hit);
            for (int i = 0; i < 30; i++) { // smoke around the pillar
                float ph = ((s - PILLAR_AT) * 0.35f + rnd(i + 50)) % 1f;
                float ang = rnd(i + 60) * TAU + s * 0.3f;
                float rr = RAD * (0.8f + 0.8f * rnd(i + 70));
                VfxGeo.discBB(c.vc, m, Mth.cos(ang) * rr, ph * H * 0.9f, Mth.sin(ang) * rr, 3.5f + 4f * ph,
                        70, 55, 48, (int) (55 * f * Mth.sin(PI * ph)), 70, 55, 48, 0, 12);
            }
            c.end();
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            VertexConsumer vc = c.vc;
            if (s < BALL_END + 0.4f) {
                drawBall(c, vc, s);
            }
            if (s >= PILLAR_AT) {
                drawPillar(c, vc, s);
            }
        }

        private void drawBall(VfxCtx c, VertexConsumer vc, float s) {
            Matrix4f m = c.begin(hit.add(normal.scale(2.2)));
            float u = c01(s / BALL_END);
            float e = u * u * (3f - 2f * u);
            float R = Mth.lerp(e, 3.2f, 0.1f);
            float out = s <= BALL_END ? 1f : c01(1f - (s - BALL_END) / 0.4f);
            int a = (int) (255 * out);
            float pulse = 1f + 0.05f * Mth.sin(s * 11f);
            // multilayer halo: red, orange, gold
            VfxGeo.glow(vc, m, 0, 0, 0, R * 6f + 0.5f, 255, 70, 10, (int) ((34 + 30 * u) * out));
            VfxGeo.glow(vc, m, 0, 0, 0, R * 3.6f * pulse + 0.4f, 255, 120, 25, (int) ((80 + 60 * u) * out));
            VfxGeo.glow(vc, m, 0, 0, 0, R * 2.2f * pulse, 255, 190, 80, (int) (120 * out));
            // long corona rays: two groups rotate in different directions, the length breathes
            for (int i = 0; i < 40; i++) {
                float ang = TAU * i / 40f + s * (i % 2 == 0 ? 0.35f : -0.5f);
                float len = R * (1.2f + 2.2f * rnd(i + 70)) * (0.75f + 0.25f * Mth.sin(s * 7f + i * 1.7f));
                VfxGeo.spike(vc, m, 0, 0, 0, R * 0.95f, R + len, ang, 0.05f + 0.05f * rnd(i), 255, (int) (150 + 90 * rnd(i + 71)),
                        (int) (40 + 60 * rnd(i + 72)), (int) (150 * out));
            }
            for (int i = 0; i < 14; i++) { // thin white rays
                float ang = TAU * i / 14f + s * 0.15f + rnd(i + 80);
                VfxGeo.spike(vc, m, 0, 0, 0, R, R * (3.5f + 1.5f * rnd(i + 81)), ang, 0.02f, 255, 245, 210, (int) (90 * out));
            }
            // prominences: plasma arcs above the surface
            for (int i = 0; i < 8; i++) {
                float a0 = TAU * i / 8f + rnd(i + 300) * 0.6f + s * 0.25f * (i % 2 == 0 ? 1f : -1f);
                float span = 0.45f + 0.3f * rnd(i + 310);
                float hgt = R * (0.45f + 0.5f * (0.5f + 0.5f * Mth.sin(s * 3f + i * 2f)));
                float px = 0f, py = 0f;
                for (int k = 0; k <= 14; k++) {
                    float t = k / 14f, ang = a0 + span * t, rr = R * 0.97f + hgt * Mth.sin(PI * t);
                    float x = Mth.cos(ang) * rr, y = Mth.sin(ang) * rr;
                    if (k > 0) {
                        float wd = R * 0.07f * (0.4f + Mth.sin(PI * t));
                        int al = (int) (190 * out * (0.6f + 0.4f * Mth.sin(s * 6f + i + t * 5f)));
                        VfxGeo.lineBB(vc, m, 0, 0, 0, px, py, x, y, wd, 255, (int) (110 + 110 * t), 40, al);
                        VfxGeo.lineBB(vc, m, 0, 0, 0, px, py, x, y, wd * 0.35f, 255, 240, 190, (int) (al * 0.8f));
                    }
                    px = x;
                    py = y;
                }
            }
            // disc and rotating surface
            VfxGeo.discBB(vc, m, 0, 0, 0, R, 255, 250, 215, a, 255, 150, 40, a, 32);
            for (int i = 0; i < 26; i++) {
                float lon = rnd(i + 400) * TAU + s * (0.5f + 0.4f * rnd(i + 401)), lat = (rnd(i + 402) - 0.5f) * 2.4f;
                float depth = Mth.cos(lat) * Mth.cos(lon);
                if (depth < 0.15f) {
                    continue;
                }
                float px = R * 0.93f * Mth.cos(lat) * Mth.sin(lon), py = R * 0.93f * Mth.sin(lat);
                float size = R * (0.1f + 0.16f * rnd(i + 403)) * depth;
                int al = (int) (110 * depth * out);
                if (i % 2 == 0) {
                    VfxGeo.discBB(vc, m, px, py, 0, size, 255, 245, 190, al, 255, 245, 190, 0, 12);
                } else {
                    VfxGeo.discBB(vc, m, px, py, 0, size, 255, 110, 20, al, 255, 110, 20, 0, 12);
                }
            }
            VfxGeo.annulusBB(vc, m, 0, 0, 0, R * 0.8f, R, 255, 190, 70, 0, (int) (190 * out), 32);
            VfxGeo.annulusBB(vc, m, 0, 0, 0, R, R * 1.12f, 255, 170, 50, (int) (150 * out), 0, 32);
            for (int q = 0; q < 2; q++) { // spreading pulses
                float ph = (s * 0.8f + q * 0.5f) % 1f, rr = R * (1.05f + 1.8f * ph);
                VfxGeo.annulusBB(vc, m, 0, 0, 0, rr, rr + R * 0.08f, 255, 200, 110, (int) (120 * (1f - ph) * out), 0, 40);
            }
            VfxGeo.sparkle(vc, m, 0, 0, 0, R * 1.1f + 0.3f, s * 0.4f, 255, 245, 210, (int) (170 * out));
            VfxGeo.sparkle(vc, m, 0, 0, 0, R * 0.7f + 0.2f, -s * 0.3f, 255, 255, 255, (int) (200 * out));
            VfxGeo.lineBB(vc, m, 0, 0, 0, -R * 5f, 0, R * 5f, 0, R * 0.03f + 0.01f, 255, 210, 140, (int) (70 * out));
            for (int i = 0; i < 36; i++) { // sparks are pulled into the ball
                float ph = (s * 1.3f * (0.8f + 0.4f * rnd(i + 90)) + rnd(i + 91)) % 1f;
                float th = rnd(i + 92) * TAU, pp = (float) Math.acos(2f * rnd(i + 93) - 1f);
                float dist = (1f - ph) * 8f * (1.2f - 0.5f * u) + R;
                float dx = Mth.sin(pp) * Mth.cos(th), dy = Mth.cos(pp), dz = Mth.sin(pp) * Mth.sin(th);
                VfxGeo.streak(vc, m, dx * dist, dy * dist, dz * dist, dx * dist * 0.88f, dy * dist * 0.88f,
                        dz * dist * 0.88f, 0.03f, 0.008f, 255, 190, 80, (int) (190 * out * Mth.sin(PI * ph)), 0);
            }
            if (s >= BALL_END - 0.2f) { // bright point before the explosion
                float k = c01((s - (BALL_END - 0.2f)) / 0.6f);
                float pk = Mth.sin(PI * k);
                VfxGeo.glow(vc, m, 0, 0, 0, 0.6f + 1.6f * pk, 255, 250, 230, (int) (240 * (1f - k * 0.6f)));
                VfxGeo.sparkle(vc, m, 0, 0, 0, 0.2f + 1.4f * pk, s * 4f, 255, 255, 255, 255);
            }
            c.end();
        }

        private void drawPillar(VfxCtx c, VertexConsumer vc, float s) {
            float t = s - PILLAR_AT;
            float f = pillarFade(s);
            float h = H * easeOut(c01(t / 0.5f));
            Matrix4f m = c.begin(hit);
            HoloShapes.beam(vc, m, 255, 250, 200, 0, h, 3.3f, 2.85f, (int) (95 * f), (int) (45 * f), 24);
            HoloShapes.beam(vc, m, 255, 170, 50, 0, h, 5.7f, 4.8f, (int) (70 * f), (int) (30 * f), 28);
            HoloShapes.beam(vc, m, 255, 80, 20, 0, h, RAD, RAD * 0.9f, (int) (60 * f), (int) (16 * f), 32);
            for (int i = 0; i < 320; i++) { // tongues of fire run upward
                float rr = RAD * 0.95f * Mth.sqrt(rnd(i * 5 + 1));
                float ang = rnd(i * 5 + 2) * TAU + t * (0.5f + 0.4f * rnd(i * 5 + 3));
                float sp = 0.9f + 1.7f * rnd(i * 5 + 4);
                float len = 3f + 6f * rnd(i * 5 + 5);
                float ph = (t * sp + rnd(i * 5 + 6)) % 1f;
                float yHead = Math.min(ph * (h + len) - len * 0.5f, h);
                float yTail = Math.max(0f, yHead - len);
                if (yHead <= 0f) {
                    continue;
                }
                float k = rr / RAD;
                float x = Mth.cos(ang) * rr, z = Mth.sin(ang) * rr;
                VfxGeo.streak(vc, m, x, yTail, z, x, yHead, z, 0.02f, 0.3f + 0.6f * (1f - k),
                        255, (int) (240 - 150 * k), (int) (170 - 145 * k), 0, (int) (170 * f * Mth.sin(PI * ph)));
            }
            HoloShapes.beam(vc, m, 255, 160, 50, 0.05f, 0.05f, 0, 14f, (int) (130 * f), 0, 40);
            if (t < 1.0f) { // shock rings at the base
                float rr = RAD + 14f * easeOut(t);
                HoloShapes.ringXZ(vc, m, 255, 200, 100, 0, 0.08f, 0, rr - 1.0f, rr, 0, TAU, (int) (230 * (1f - t)), 64);
            }
            for (int i = 0; i < 90; i++) { // sparks
                float ph = (t * 0.7f + rnd(i + 300)) % 1f;
                float ang = rnd(i + 340) * TAU;
                float rr = RAD * 1.2f * rnd(i + 380);
                VfxGeo.sparkle(vc, m, Mth.cos(ang) * rr, ph * h, Mth.sin(ang) * rr, 0.22f + 0.36f * rnd(i + 420),
                        t * 2f + i, 255, 200, 100, (int) (220 * f * Mth.sin(PI * ph)));
            }
            VfxGeo.glow(vc, m, 0, h, 0, 11f, 255, 150, 60, (int) (70 * f));
            VfxGeo.glow(vc, m, 0, 0.5f, 0, 12f, 255, 120, 40, (int) (50 * f));
            c.end();
        }
    }

    // ================================================================== /transport
    /**
     * A 10x10 dome that exactly copies the landscape: at the moment of appearance a screenshot of the frame is taken and the dome is drawn with this
     * screenshot (from the point the player was looking from), so it blends with the background. Then it cracks and falls in translucent pieces.
     */
    static final class Transport extends VfxEffects.Effect {
        static final float RX = 9f, RY = 9f; // round dome of radius 9
        static final int LAT = 10, LON = 32, CELLS = LAT * LON;

        private final Vec3 center;
        private boolean captured, failed;
        private DynamicTexture tex;
        private ResourceLocation loc;
        private final float[] corner = new float[CELLS * 12]; // 4 corners xyz (local)
        private final float[] uv = new float[CELLS * 8];
        private final boolean[] ok = new boolean[CELLS];
        private final float[] delay = new float[CELLS];

        Transport(long start, Vec3 center) {
            super(start, 7.8f);
            this.center = center;
        }

        private void capture(VfxCtx c) {
            captured = true;
            try {
                NativeImage img = Screenshot.takeScreenshot(c.mc.getMainRenderTarget());
                tex = new DynamicTexture(img);
                loc = c.mc.getTextureManager().register("lotmcraft_paragon_transport", tex);
            } catch (Throwable t) {
                failed = true;
                return;
            }
            Matrix4f vp = new Matrix4f(c.projection).mul(c.modelView);
            int cols = LON + 1;
            float[] gx = new float[(LAT + 1) * cols], gy = new float[(LAT + 1) * cols], gz = new float[(LAT + 1) * cols];
            for (int i = 0; i <= LAT; i++) {
                for (int j = 0; j <= LON; j++) {
                    int jj = j % LON;
                    float jl = (i == 0 || i == LAT) ? 0f : (rnd(i * 97 + jj * 13 + 1) - 0.5f) * 0.55f * (PI / 2f / LAT);
                    float jn = (i == LAT) ? 0f : (rnd(i * 57 + jj * 31 + 2) - 0.5f) * 0.55f * (TAU / LON);
                    float lat = (PI / 2f) * i / LAT + jl;
                    float lon = TAU * jj / LON + jn;
                    gx[i * cols + j] = RX * Mth.cos(lat) * Mth.cos(lon);
                    gy[i * cols + j] = RY * Mth.sin(lat);
                    gz[i * cols + j] = RX * Mth.cos(lat) * Mth.sin(lon);
                }
            }
            for (int i = 0; i < LAT; i++) {
                for (int j = 0; j < LON; j++) {
                    int idx = i * LON + j;
                    int[] ids = {i * cols + j, i * cols + j + 1, (i + 1) * cols + j + 1, (i + 1) * cols + j};
                    boolean good = true;
                    for (int k = 0; k < 4; k++) {
                        float x = gx[ids[k]], y = gy[ids[k]], z = gz[ids[k]];
                        corner[idx * 12 + k * 3] = x;
                        corner[idx * 12 + k * 3 + 1] = y;
                        corner[idx * 12 + k * 3 + 2] = z;
                        Vector4f v = new Vector4f((float) (center.x + x - c.cam.x), (float) (center.y + y - c.cam.y),
                                (float) (center.z + z - c.cam.z), 1f);
                        vp.transform(v);
                        if (v.w < 0.05f) {
                            good = false;
                            continue;
                        }
                        float u = v.x / v.w * 0.5f + 0.5f, w = 1f - (v.y / v.w * 0.5f + 0.5f);
                        if (u < -0.02f || u > 1.02f || w < -0.02f || w > 1.02f) {
                            good = false;
                        }
                        uv[idx * 8 + k * 2] = u;
                        uv[idx * 8 + k * 2 + 1] = w;
                    }
                    ok[idx] = good;
                    float mx = 0f, my = 0f, mz = 0f;
                    for (int k = 0; k < 4; k++) {
                        mx += corner[idx * 12 + k * 3] / 4f;
                        my += corner[idx * 12 + k * 3 + 1] / 4f;
                        mz += corner[idx * 12 + k * 3 + 2] / 4f;
                    }
                    float ddx = mx - RX * 0.3f, ddy = my - RY * 0.85f, ddz = mz + RX * 0.2f; // cracks spread from a point near the top
                    delay[idx] = 0.7f + 0.2f * Mth.sqrt(ddx * ddx + ddy * ddy + ddz * ddz) + 0.5f * rnd(idx + 500);
                }
            }
        }

        private final float[] pose = new float[12];
        private final Vector3f tv = new Vector3f();

        /** Corners of a piece in local coordinates at moment s; returns the piece's opacity (0 - still whole and invisible). */
        private int cellPose(int idx, float s, float[] out) {
            float age = s - delay[idx];
            float mx = 0, my = 0, mz = 0;
            for (int k = 0; k < 4; k++) {
                mx += corner[idx * 12 + k * 3] / 4f;
                my += corner[idx * 12 + k * 3 + 1] / 4f;
                mz += corner[idx * 12 + k * 3 + 2] / 4f;
            }
            float dx = 0, dy = 0, dz = 0, ang = 0, ax = 0, ay = 1, az = 0;
            int alpha = 0;
            if (age > 0f) { // the piece breaks off: falls, tumbles, gradually disappears
                float rr = Mth.sqrt(mx * mx + mz * mz) + 0.001f;
                dx = (mx / rr) * 0.35f * age + (rnd(idx + 600) - 0.5f) * 0.8f * age;
                dz = (mz / rr) * 0.35f * age + (rnd(idx + 601) - 0.5f) * 0.8f * age;
                dy = -2.2f * age * age;
                ang = age * (1f + 2f * rnd(idx + 602));
                ax = rnd(idx + 603) - 0.5f;
                ay = rnd(idx + 604) - 0.5f;
                az = rnd(idx + 605) - 0.5f;
                float len = Mth.sqrt(ax * ax + ay * ay + az * az) + 0.001f;
                ax /= len; ay /= len; az /= len;
                alpha = (int) (255f * (1f - c01((age - 1.3f) / 1.6f)));
            }
            for (int k = 0; k < 4; k++) {
                tv.set(corner[idx * 12 + k * 3] - mx, corner[idx * 12 + k * 3 + 1] - my, corner[idx * 12 + k * 3 + 2] - mz);
                if (age > 0f) {
                    tv.rotateAxis(ang, ax, ay, az);
                }
                out[k * 3] = tv.x + mx + dx;
                out[k * 3 + 1] = tv.y + my + dy;
                out[k * 3 + 2] = tv.z + mz + dz;
            }
            return alpha;
        }

        @Override
        void renderModel(VfxCtx c, float s) {
            if (!captured) {
                capture(c);
            }
            if (failed || loc == null) {
                return;
            }
            RenderType rt = RenderType.entityTranslucentEmissive(loc);
            VertexConsumer vc = c.buffers.getBuffer(rt);
            Matrix4f m = c.begin(center);
            for (int idx = 0; idx < CELLS; idx++) {
                if (!ok[idx]) {
                    continue;
                }
                int alpha = cellPose(idx, s, pose);
                if (alpha < 4) { // until a piece breaks off, the dome is completely transparent
                    continue;
                }
                for (int k = 0; k < 4; k++) {
                    vc.addVertex(m, pose[k * 3], pose[k * 3 + 1], pose[k * 3 + 2]).setColor(255, 255, 255, alpha)
                            .setUv(uv[idx * 8 + k * 2], uv[idx * 8 + k * 2 + 1]).setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
                }
            }
            c.end();
            c.buffers.endBatch(rt);
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            if (failed || !captured) {
                return;
            }
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(center);
            for (int idx = 0; idx < CELLS; idx++) {
                if (!ok[idx]) {
                    continue;
                }
                float age = s - delay[idx];
                if (age < -0.45f) {
                    continue;
                }
                int alpha = cellPose(idx, s, pose);
                float life = age > 0f ? 1f - c01((age - 1.3f) / 1.6f) : 0f;
                int a;
                if (age <= 0f) { // the crack flashes along the edges of the piece before falling
                    a = (int) (230 * (1f - Math.abs(age + 0.2f) / 0.25f));
                } else {
                    a = (int) (200 * life * (0.6f + 0.4f * Mth.sin(age * 14f + idx)));
                }
                if (a < 4) {
                    continue;
                }
                float w = age <= 0f ? 0.05f : 0.04f;
                for (int k = 0; k < 4; k++) {
                    int k2 = (k + 1) % 4;
                    VfxGeo.streak(vc, m, pose[k * 3], pose[k * 3 + 1], pose[k * 3 + 2], pose[k2 * 3], pose[k2 * 3 + 1], pose[k2 * 3 + 2],
                            w, w, 215, 240, 255, a, a);
                }
                if (age > 0f && alpha >= 4) { // glass glint on the piece
                    HoloShapes.quad(vc, m, 190, 230, 255, (int) (34 * life), pose[0], pose[1], pose[2], pose[3], pose[4], pose[5],
                            pose[6], pose[7], pose[8], pose[9], pose[10], pose[11]);
                    if (((int) (age * 8f) + idx) % 5 == 0) {
                        VfxGeo.sparkle(vc, m, pose[0], pose[1], pose[2], 0.22f, age * 3f + idx, 255, 255, 255, (int) (230 * life));
                    }
                }
            }
            c.end();
        }

        @Override
        void dispose(Minecraft mc) {
            if (loc != null) {
                mc.getTextureManager().release(loc);
                loc = null;
            }
        }
    }

    // ================================================================== /fortress
    /**
     * A 10x10 block wall in steampunk style, made entirely of glowing lines and glow (VFX, no models): materializes
     * from bottom to top with a scan line. Panels with frames and rivets, circuits with running pulses, truss beams, belts,
     * pipes with energy flow and valves, gears (toothed, meshed), pressure gauges with needles, furnace windows,
     * chimneys with tesla arcs, steam and an energy curtain.
     */
    static final class Fortress extends VfxEffects.Effect {
        private static final float[][] GEARS = {{-2.6f, 6.4f, 1.6f, 12, 1}, {0.9f, 5.1f, 1.15f, 9, -1}, {3.2f, 7.4f, 1.3f, 10, 1},
                {-3.6f, 3.2f, 0.9f, 8, -1}, {1.2f, 2.0f, 0.7f, 7, 1}, {-0.6f, 8.6f, 0.8f, 8, -1}};
        private static final int[][] PAN = {{255, 150, 80}, {150, 190, 255}, {255, 205, 95}, {90, 235, 190}};
        private static final float[] PIPES = {-3.4f, 1.7f, 3.6f};
        private static final float[] TOOTH_A = {-0.30f, -0.18f, 0.18f, 0.30f};
        private static final float[] TOOTH_R = {0.92f, 1.14f, 1.14f, 0.92f};

        private final Vec3 pos;
        private final float yaw;
        // frame state
        private VertexConsumer vc;
        private Matrix4f m;
        private float cs, sn, rev, e;
        private final float[] tp = new float[8];

        Fortress(long start, Vec3 pos, float yaw) {
            super(start, 10f);
            this.pos = pos;
            this.yaw = yaw;
        }

        private void prep(float s) {
            double th = Math.toRadians(180f - yaw);
            cs = (float) Math.cos(th);
            sn = (float) Math.sin(th);
            rev = 10.8f * easeOut(c01(s / 2.0f));
            e = 1f - easeIn((s - 8.6f) / 1.4f);
        }

        private Vec3 world(float lx, float ly, float lz) {
            return pos.add(lx * cs + lz * sn, ly, -lx * sn + lz * cs);
        }

        private float vis(float y) {
            return c01((rev - y) / 0.9f) * e;
        }

        // ---- primitives (wall coordinates: x along, y up, z away from the wall)
        private void ln(float x0, float y0, float z0, float x1, float y1, float z1, float w, int r, int g, int b, int a) {
            int al = (int) (a * vis((y0 + y1) * 0.5f));
            if (al < 3) {
                return;
            }
            VfxGeo.streak(vc, m, x0 * cs + z0 * sn, y0, -x0 * sn + z0 * cs, x1 * cs + z1 * sn, y1, -x1 * sn + z1 * cs,
                    w, w, r, g, b, al, al);
        }

        private void dot(float x, float y, float z, float rad, int r, int g, int b, int a) {
            int al = (int) (a * vis(y));
            if (al >= 3) {
                VfxGeo.glow(vc, m, x * cs + z * sn, y, -x * sn + z * cs, rad, r, g, b, al);
            }
        }

        private void spark(float x, float y, float z, float size, float rot, int r, int g, int b, int a) {
            int al = (int) (a * vis(y));
            if (al >= 3) {
                VfxGeo.sparkle(vc, m, x * cs + z * sn, y, -x * sn + z * cs, size, rot, r, g, b, al);
            }
        }

        private void circ(float cx, float cy, float z, float rad, int seg, float w, int r, int g, int b, int a) {
            for (int i = 0; i < seg; i++) {
                float a0 = TAU * i / seg, a1 = TAU * (i + 1) / seg;
                ln(cx + Mth.cos(a0) * rad, cy + Mth.sin(a0) * rad, z, cx + Mth.cos(a1) * rad, cy + Mth.sin(a1) * rad, z, w, r, g, b, a);
            }
        }

        private void rect(float x0, float y0, float x1, float y1, float z, float w, int[] c, int a) {
            ln(x0, y0, z, x1, y0, z, w, c[0], c[1], c[2], a);
            ln(x1, y0, z, x1, y1, z, w, c[0], c[1], c[2], a);
            ln(x1, y1, z, x0, y1, z, w, c[0], c[1], c[2], a);
            ln(x0, y1, z, x0, y0, z, w, c[0], c[1], c[2], a);
        }

        private void fill(float x0, float y0, float x1, float y1, float z, int r, int g, int b, int a) {
            int al = (int) (a * vis((y0 + y1) * 0.5f));
            if (al < 2) {
                return;
            }
            HoloShapes.quad(vc, m, r, g, b, al, x0 * cs + z * sn, y0, -x0 * sn + z * cs, x1 * cs + z * sn, y0, -x1 * sn + z * cs,
                    x1 * cs + z * sn, y1, -x1 * sn + z * cs, x0 * cs + z * sn, y1, -x0 * sn + z * cs);
        }

        private void gear(float cx, float cy, float z, float rp, int n, float ang, int r, int g, int b, int a) {
            float pitch = TAU / n, px = 0f, py = 0f, fx = 0f, fy = 0f;
            boolean first = true;
            for (int k = 0; k < n; k++) {
                for (int q = 0; q < 4; q++) {
                    float aa = ang + pitch * (k + TOOTH_A[q]), rr = rp * TOOTH_R[q];
                    float x = cx + Mth.cos(aa) * rr, y = cy + Mth.sin(aa) * rr;
                    if (first) {
                        fx = x;
                        fy = y;
                        first = false;
                    } else {
                        ln(px, py, z, x, y, z, 0.035f, r, g, b, a);
                    }
                    px = x;
                    py = y;
                }
            }
            ln(px, py, z, fx, fy, z, 0.035f, r, g, b, a);
            circ(cx, cy, z, rp * 0.58f, 20, 0.025f, r, g, b, a * 2 / 3);
            for (int k = 0; k < 5; k++) {
                float aa = ang + TAU * k / 5f;
                ln(cx + Mth.cos(aa) * rp * 0.18f, cy + Mth.sin(aa) * rp * 0.18f, z, cx + Mth.cos(aa) * rp * 0.58f,
                        cy + Mth.sin(aa) * rp * 0.58f, z, 0.03f, r, g, b, a * 2 / 3);
            }
            dot(cx, cy, z, rp * 0.2f, r, g, b, 150);
        }

        // ---- parts
        private void base(float s) {
            for (float z : new float[]{-0.9f, 0.9f}) {
                ln(-5.6f, 0.04f, z, 5.6f, 0.04f, z, 0.05f, 255, 190, 80, 170);
            }
            ln(-5.6f, 0.04f, -0.9f, -5.6f, 0.04f, 0.9f, 0.05f, 255, 190, 80, 170);
            ln(5.6f, 0.04f, -0.9f, 5.6f, 0.04f, 0.9f, 0.05f, 255, 190, 80, 170);
            for (int i = 0; i < 22; i++) { // running chevrons
                float x = -5.3f + i * 0.5f, ch = 0.5f + 0.5f * Mth.sin(s * 5f - i * 0.6f);
                ln(x, 0.05f, 0.9f, x + 0.25f, 0.05f, 0.5f, 0.04f, 255, 210, 70, (int) (60 + 150 * ch));
            }
            float pul = 0.6f + 0.4f * Mth.sin(s * 2f);
            for (int k = 0; k < 3; k++) { // glow at the base
                dot(-4f + k * 4f, 0.2f, 0.4f, 2.2f, 255, 150, 60, (int) (34 * pul));
            }
        }

        private void panels(float s) {
            for (int ix = 0; ix < 4; ix++) {
                for (int iy = 0; iy < 4; iy++) {
                    int id = ix * 4 + iy;
                    int[] col = PAN[(ix * 7 + iy * 13) % 4];
                    float x0 = -5f + ix * 2.5f + 0.06f, x1 = x0 + 2.38f, y0 = iy * 2.5f + 0.06f, y1 = y0 + 2.38f;
                    float cx = (x0 + x1) / 2f, cy = (y0 + y1) / 2f;
                    float fl = 0.7f + 0.3f * Mth.sin(s * 2f + ix * 1.3f + iy * 0.7f);
                    fill(x0, y0, x1, y1, 0f, col[0], col[1], col[2], (int) (22 * fl));
                    rect(x0, y0, x1, y1, 0f, 0.035f, col, 175);
                    int[] hi = {Math.min(255, col[0] + 60), Math.min(255, col[1] + 50), Math.min(255, col[2] + 40)};
                    rect(x0 + 0.25f, y0 + 0.25f, x1 - 0.25f, y1 - 0.25f, 0.02f, 0.02f, hi, 90);
                    for (float rx : new float[]{x0 + 0.12f, x1 - 0.12f}) {
                        for (float ry : new float[]{y0 + 0.12f, y1 - 0.12f}) {
                            dot(rx, ry, 0.03f, 0.11f, 255, 230, 170, 170);
                        }
                    }
                    switch ((ix + iy) % 3) {
                        case 1 -> { // ventilation grille
                            for (int k = 0; k < 6; k++) {
                                float yy = cy - 0.55f + k * 0.22f;
                                ln(cx - 0.6f, yy, 0.02f, cx + 0.6f, yy, 0.02f, 0.025f, hi[0], hi[1], hi[2], 100);
                            }
                        }
                        case 2 -> { // brace
                            ln(x0 + 0.25f, y0 + 0.25f, 0.02f, x1 - 0.25f, y1 - 0.25f, 0.02f, 0.025f, hi[0], hi[1], hi[2], 90);
                            ln(x0 + 0.25f, y1 - 0.25f, 0.02f, x1 - 0.25f, y0 + 0.25f, 0.02f, 0.025f, hi[0], hi[1], hi[2], 90);
                        }
                        default -> { }
                    }
                    // circuit: a polyline of three links and a running pulse
                    tp[0] = cx + (rnd(id * 7 + 1) - 0.5f) * 1.2f;
                    tp[1] = cy + (rnd(id * 7 + 2) - 0.5f) * 1.2f;
                    float total = 0f;
                    for (int k = 1; k < 4; k++) {
                        boolean hor = k % 2 == 1;
                        float step = (rnd(id * 7 + 2 + k) - 0.5f) * 1.5f;
                        tp[k * 2] = Mth.clamp(tp[k * 2 - 2] + (hor ? step : 0f), x0 + 0.4f, x1 - 0.4f);
                        tp[k * 2 + 1] = Mth.clamp(tp[k * 2 - 1] + (hor ? 0f : step), y0 + 0.4f, y1 - 0.4f);
                        ln(tp[k * 2 - 2], tp[k * 2 - 1], 0.03f, tp[k * 2], tp[k * 2 + 1], 0.03f, 0.022f, col[0], col[1], col[2], 120);
                        dot(tp[k * 2], tp[k * 2 + 1], 0.04f, 0.09f, hi[0], hi[1], hi[2], 130);
                        total += Math.abs(tp[k * 2] - tp[k * 2 - 2]) + Math.abs(tp[k * 2 + 1] - tp[k * 2 - 1]);
                    }
                    float u = ((s * 0.5f + rnd(id * 7 + 9)) % 1f) * total;
                    for (int k = 1; k < 4 && total > 0.01f; k++) {
                        float seg = Math.abs(tp[k * 2] - tp[k * 2 - 2]) + Math.abs(tp[k * 2 + 1] - tp[k * 2 - 1]);
                        if (u <= seg) {
                            float t = seg < 1e-4f ? 0f : u / seg;
                            spark(Mth.lerp(t, tp[k * 2 - 2], tp[k * 2]), Mth.lerp(t, tp[k * 2 - 1], tp[k * 2 + 1]), 0.05f, 0.1f,
                                    s * 3f + id, 255, 250, 230, 230);
                            break;
                        }
                        u -= seg;
                    }
                }
            }
        }

        private void beams(float s) {
            for (float gx : new float[]{-5f, 0f, 5f}) { // trusses: two chords and a lattice, pulses run along them
                for (int i = 0; i < 21; i++) {
                    float y = i * 0.5f;
                    ln(gx - 0.24f, y, 0.06f, gx - 0.24f, y + 0.5f, 0.06f, 0.04f, 255, 200, 120, 150);
                    ln(gx + 0.24f, y, 0.06f, gx + 0.24f, y + 0.5f, 0.06f, 0.04f, 255, 200, 120, 150);
                    ln(gx - 0.24f, y, 0.06f, gx + 0.24f, y + 0.5f, 0.06f, 0.02f, 255, 170, 90, 90);
                    ln(gx + 0.24f, y, 0.06f, gx - 0.24f, y + 0.5f, 0.06f, 0.02f, 255, 170, 90, 90);
                }
                for (int k = 0; k < 2; k++) {
                    float y = ((s * 0.7f + rnd((int) (gx * 3f) + k * 5 + 60)) % 1f) * 10.4f;
                    dot(gx, y, 0.1f, 0.55f, 255, 190, 100, 90);
                    spark(gx, y, 0.1f, 0.16f, s * 4f + k, 255, 240, 210, 230);
                }
            }
        }

        private void belts(float s) {
            for (int i = 0; i <= 4; i++) {
                float y = i * 2.5f;
                ln(-5.3f, y - 0.18f, 0.08f, 5.3f, y - 0.18f, 0.08f, 0.045f, 170, 195, 230, 160);
                ln(-5.3f, y + 0.18f, 0.08f, 5.3f, y + 0.18f, 0.08f, 0.045f, 170, 195, 230, 160);
                for (int k = 0; k <= 21; k++) {
                    float fl = 0.5f + 0.5f * Mth.sin(s * 2f + k * 1.9f + i);
                    dot(-5.25f + k * 0.5f, y, 0.1f, 0.09f, 225, 235, 255, (int) (110 + 100 * fl));
                }
                float cx = -5.3f + ((s * 1.6f + i * 0.37f) % 1f) * 10.6f;
                dot(cx, y, 0.1f, 0.5f, 170, 215, 255, 100);
                spark(cx, y, 0.1f, 0.14f, s * 5f, 255, 255, 255, 220);
            }
        }

        private void pipes(float s) {
            for (int p = 0; p < PIPES.length; p++) {
                float px = PIPES[p], z = 0.6f;
                for (int i = 0; i < 21; i++) {
                    float y = i * 0.5f;
                    ln(px - 0.22f, y, z, px - 0.22f, y + 0.5f, z, 0.04f, 255, 150, 90, 150);
                    ln(px + 0.22f, y, z, px + 0.22f, y + 0.5f, z, 0.04f, 255, 150, 90, 150);
                }
                for (float yy : new float[]{1f, 3.5f, 6f, 8.5f}) { // flanges
                    ln(px - 0.36f, yy, z, px + 0.36f, yy, z, 0.055f, 255, 215, 140, 190);
                    ln(px - 0.36f, yy + 0.1f, z, px + 0.36f, yy + 0.1f, z, 0.03f, 255, 215, 140, 120);
                    dot(px - 0.3f, yy, z + 0.02f, 0.08f, 255, 240, 200, 190);
                    dot(px + 0.3f, yy, z + 0.02f, 0.08f, 255, 240, 200, 190);
                }
                for (int k = 0; k < 3; k++) { // energy flow inside the pipe
                    float y = ((s * 0.9f + k / 3f + p * 0.21f) % 1f) * 10.2f;
                    ln(px, y, z, px, y + 0.8f, z, 0.1f, 255, 190, 110, 130);
                    ln(px, y, z, px, y + 0.8f, z, 0.03f, 255, 245, 220, 210);
                }
                // valve: a handwheel with spokes
                float va = s * 0.6f * (p % 2 == 0 ? 1f : -1f);
                circ(px, 4.7f, z + 0.08f, 0.32f, 16, 0.03f, 255, 215, 140, 190);
                for (int k = 0; k < 4; k++) {
                    float a = va + k * PI / 2f;
                    ln(px - Mth.cos(a) * 0.3f, 4.7f - Mth.sin(a) * 0.3f, z + 0.08f, px + Mth.cos(a) * 0.3f, 4.7f + Mth.sin(a) * 0.3f,
                            z + 0.08f, 0.03f, 255, 215, 140, 190);
                }
            }
        }

        private void gauges(float s) {
            float[][] g = {{-1.9f, 1.25f}, {3.9f, 8.8f}, {-4.1f, 8.6f}};
            for (int i = 0; i < g.length; i++) {
                float cx = g[i][0], cy = g[i][1], z = 0.1f;
                circ(cx, cy, z, 0.55f, 20, 0.04f, 255, 225, 150, 200);
                circ(cx, cy, z, 0.46f, 20, 0.02f, 255, 225, 150, 100);
                for (int k = 0; k <= 8; k++) {
                    float a = PI * (1.1f - 1.2f * k / 8f);
                    boolean red = k >= 7;
                    ln(cx + Mth.cos(a) * 0.38f, cy + Mth.sin(a) * 0.38f, z, cx + Mth.cos(a) * 0.46f, cy + Mth.sin(a) * 0.46f, z,
                            0.025f, red ? 255 : 230, red ? 70 : 240, red ? 60 : 255, 200);
                }
                float t = 0.5f + 0.5f * Mth.sin(s * 1.1f + i * 2f);
                float a = PI * (1.1f - 1.2f * t);
                ln(cx, cy, z + 0.02f, cx + Mth.cos(a) * 0.42f, cy + Mth.sin(a) * 0.42f, z + 0.02f, 0.03f, 255, 120, 90, 240);
                dot(cx, cy, z, 0.12f, 255, 230, 190, 200);
                dot(cx, cy, z, 0.7f, 255, 220, 150, 40);
            }
        }

        private void gears(float s) {
            for (int i = 0; i < GEARS.length; i++) {
                float[] g = GEARS[i];
                boolean big = g[2] > 1f;
                gear(g[0], g[1], 0.45f, g[2], (int) g[3], g[4] * s * 0.7f + i, big ? 255 : 255, big ? 205 : 160, big ? 95 : 80, 190);
                if (Mth.sin(s * 9f + i * 2.1f) > 0.55f) { // sparks at the teeth
                    float a = s * 3f + i;
                    spark(g[0] + Mth.cos(a) * g[2] * 1.1f, g[1] + Mth.sin(a) * g[2] * 1.1f, 0.5f, 0.17f, s * 4f + i, 255, 215, 120, 230);
                }
            }
        }

        private void furnaces(float s) {
            int[][] windows = {{1, 0}, {2, 1}, {0, 2}, {3, 3}, {1, 3}};
            int[] amber = {255, 160, 50};
            for (int[] w : windows) {
                float x0 = -5f + w[0] * 2.5f + 0.7f, y0 = w[1] * 2.5f + 0.7f, x1 = x0 + 1.1f, y1 = y0 + 0.9f;
                float pul = 0.7f + 0.3f * Mth.sin(s * 6f + w[0] * 2f + w[1]);
                fill(x0, y0, x1, y1, 0.08f, 255, 150, 40, (int) (150 * pul));
                rect(x0, y0, x1, y1, 0.09f, 0.04f, amber, 210);
                for (int k = 1; k < 4; k++) { // grille
                    ln(x0 + k * 0.275f, y0, 0.1f, x0 + k * 0.275f, y1, 0.1f, 0.025f, 90, 40, 10, 190);
                }
                for (int k = 0; k < 3; k++) { // tongues of flame
                    float fx = x0 + 0.25f + k * 0.3f, fh = 0.3f + 0.35f * (0.5f + 0.5f * Mth.sin(s * 9f + k * 2f + w[0]));
                    ln(fx, y0 + 0.04f, 0.1f, fx + 0.04f * Mth.sin(s * 7f + k), y0 + fh, 0.1f, 0.06f, 255, 215, 100, 200);
                }
                dot((x0 + x1) / 2f, (y0 + y1) / 2f, 0.3f, 1.0f, 255, 150, 50, (int) (60 * pul));
            }
        }

        private void chimneys(float s) {
            int tick = (int) (s * 12f);
            for (float cx : new float[]{-3f, 3f}) {
                ln(cx - 0.4f, 10f, 0f, cx - 0.4f, 11.6f, 0f, 0.05f, 200, 210, 240, 170);
                ln(cx + 0.4f, 10f, 0f, cx + 0.4f, 11.6f, 0f, 0.05f, 200, 210, 240, 170);
                ln(cx - 0.5f, 11.6f, 0f, cx + 0.5f, 11.6f, 0f, 0.06f, 255, 200, 140, 200);
                dot(cx, 11.6f, 0f, 0.7f, 255, 150, 60, (int) (110 * (0.7f + 0.3f * Mth.sin(s * 8f + cx))));
            }
            if (rnd(tick + 5) < 0.55f && rev > 11f) { // tesla arc between the chimneys
                float ee = e * (0.5f + 0.5f * rnd(tick + 9));
                VfxMagic.DistortE.arc(vc, m, -3f * cs, 11.6f, 3f * sn, 3f * cs, 11.6f, -3f * sn, tick * 7 + 3, 0.6f, 0.045f, ee);
            }
        }

        private void curtain(float s) {
            fill(-5f, 0f, 5f, 10f, -0.02f, 255, 190, 110, 8);
            float y = ((s * 0.25f) % 1f) * 10f;
            fill(-5f, y, 5f, y + 0.35f, 0.02f, 255, 220, 160, 30);
            ln(-5.4f, 0f, 0f, -5.4f, 10.4f, 0f, 0.07f, 255, 200, 110, 110);
            ln(5.4f, 0f, 0f, 5.4f, 10.4f, 0f, 0.07f, 255, 200, 110, 110);
            if (rev < 10.7f) { // materialization line
                float yy = rev;
                HoloShapes.quad(vc, m, 255, 230, 170, (int) (150 * e), -5.5f * cs, yy, 5.5f * sn, 5.5f * cs, yy, -5.5f * sn,
                        5.5f * cs, yy + 0.12f, -5.5f * sn, -5.5f * cs, yy + 0.12f, 5.5f * sn);
            }
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            prep(s);
            if (rev < 0.05f) {
                return;
            }
            vc = c.vc;
            m = c.begin(pos);
            base(s);
            panels(s);
            beams(s);
            belts(s);
            pipes(s);
            gears(s);
            gauges(s);
            furnaces(s);
            chimneys(s);
            curtain(s);
            c.end();
        }

        @Override
        void renderAlpha(VfxCtx c, float s) {
            prep(s);
            if (rev < 0.5f) {
                return;
            }
            float ee = c01(rev / 10f) * e;
            for (float cx : new float[]{-3f, 3f}) { // steam from the chimneys
                for (int i = 0; i < 8; i++) {
                    float ph = (s * 0.4f + rnd(i + (int) (cx * 3f) + 40)) % 1f;
                    Matrix4f mm = c.begin(world(cx + 0.3f * Mth.sin(s + i), 11.8f + ph * 5f, 0f));
                    VfxGeo.discBB(c.vc, mm, 0, 0, 0, 0.5f + 1.4f * ph, 235, 235, 240, (int) (50 * (1f - ph) * ee), 235, 235, 240, 0, 12);
                    c.end();
                }
            }
            for (float px : PIPES) { // steam from the valves
                for (int i = 0; i < 4; i++) {
                    float ph = (s * 0.6f + rnd(i + (int) (px * 5f) + 80)) % 1f;
                    Matrix4f mm = c.begin(world(px + 0.3f + ph * 0.5f, 4.7f + ph * 0.8f, 0.9f));
                    VfxGeo.discBB(c.vc, mm, 0, 0, 0, 0.18f + 0.5f * ph, 235, 235, 240, (int) (45 * (1f - ph) * ee), 235, 235, 240, 0, 10);
                    c.end();
                }
            }
            if (s < 2.4f) { // dust at the base during materialization
                for (int i = 0; i < 12; i++) {
                    Matrix4f mm = c.begin(world(-5.5f + i, 0.3f, 0.9f));
                    VfxGeo.discBB(c.vc, mm, 0, 0, 0, 0.9f, 125, 105, 92, (int) (60 * (1f - s / 2.4f)), 125, 105, 92, 0, 12);
                    c.end();
                }
            }
        }
    }

    // ================================================================== /seal
    /**
     * Layer by layer (bottom to top), rings with oil paintings (the progress of civilization) grow on the target and form
     * a square dome. The layers lie flush along lines of latitude: they do not overlap and leave no holes,
     * and the dome closes at the top.
     */
    static final class Seal extends VfxEffects.Effect {
        static final float RX = 4.5f, RY = 7.5f, NX = 4f; // dome with a square cross-section (superellipsoid)
        private static final ResourceLocation TEX =
                ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/vfx/paintings.png");
        private static final int PER = 12; // segments per painting
        private static final int TIERS;
        private static final float[] LATB;   // layer boundaries by latitude (shared by neighboring layers)
        private static final int[] TILES;    // paintings in each layer's ring (an integer, the seam is invisible)

        static {
            int n = 400;
            float[] cum = new float[n + 1];
            Vector3f prev = ell(0f, 0f);
            for (int i = 1; i <= n; i++) {
                Vector3f q = ell(PI / 2f * i / n, 0f);
                cum[i] = cum[i - 1] + q.distance(prev);
                prev = q;
            }
            float total = cum[n];
            TIERS = Math.max(4, Math.round(total / 1.4f));
            LATB = new float[TIERS + 1];
            for (int k = 0; k <= TIERS; k++) {
                float target = total * k / TIERS;
                int i = 1;
                while (i < n && cum[i] < target) {
                    i++;
                }
                float t = (target - cum[i - 1]) / Math.max(1e-6f, cum[i] - cum[i - 1]);
                LATB[k] = PI / 2f * (i - 1 + Mth.clamp(t, 0f, 1f)) / n;
            }
            TILES = new int[TIERS];
            for (int k = 0; k < TIERS; k++) {
                float lat = (LATB[k] + LATB[k + 1]) / 2f, per = 0f;
                Vector3f p0 = ell(lat, 0f);
                for (int i = 1; i <= 96; i++) {
                    Vector3f p1 = ell(lat, TAU * i / 96f);
                    per += p1.distance(p0);
                    p0 = p1;
                }
                TILES[k] = Math.max(3, Math.round(per / 3.2f));
            }
        }

        private final int targetId;

        Seal(long start, int targetId) {
            super(start, 6.2f);
            this.targetId = targetId;
        }

        private float grow(float s) {
            return easeOut(c01(s / 3f)) * (1f - easeIn((s - 5.2f) / 1f));
        }

        private static float sp(float v, float e) {
            return Math.signum(v) * (float) Math.pow(Math.abs(v), e);
        }

        private static Vector3f ell(float lat, float lon) {
            float e = 2f / NX;
            return new Vector3f(RX * sp(Mth.cos(lat), e) * sp(Mth.cos(lon), e), RY * sp(Mth.sin(lat), e),
                    RX * sp(Mth.cos(lat), e) * sp(Mth.sin(lon), e));
        }

        /** Radius of the square cross-section in the direction of angle a (at height y). */
        private static float rad(float a, float y) {
            double k = Math.max(0.0, 1.0 - Math.pow(Math.abs(y) / RY, NX));
            double d = Math.pow(Math.pow(Math.abs(Mth.cos(a)), NX) + Math.pow(Math.abs(Mth.sin(a)), NX), 1.0 / NX);
            return (float) (RX * Math.pow(k, 1.0 / NX) / d);
        }

        private static void pv(VertexConsumer vc, Matrix4f m, Vector3f p, float u, float v, int alpha) {
            vc.addVertex(m, p.x, p.y, p.z).setColor(255, 255, 255, alpha).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        }

        /** How much layer k has grown (0..1): layers appear one after another from bottom to top, each unrolls around the ring. */
        private static float tierProgress(float g, int k) {
            return c01(g * (TIERS + 2) - k);
        }

        @Override
        void renderModel(VfxCtx c, float s) {
            Entity t = c.mc.level.getEntity(targetId);
            float g = grow(s);
            if (t == null || t.isRemoved() || g < 0.02f) {
                return;
            }
            RenderType rt = RenderType.entityTranslucentEmissive(TEX);
            VertexConsumer vc = c.buffers.getBuffer(rt);
            Matrix4f m = c.begin(t.getPosition(c.partial));
            for (int k = 0; k < TIERS; k++) {
                float f = tierProgress(g, k);
                if (f <= 0f) {
                    continue;
                }
                int segs = TILES[k] * PER, draw = Math.min(segs, Math.max(1, (int) Math.ceil(segs * f)));
                float off = (k % 2 == 0 ? 1f : -1f) * s * 0.2f;
                Vector3f lo = ell(LATB[k], off), hi = ell(LATB[k + 1], off);
                for (int i = 0; i < draw; i++) {
                    float lon = off + TAU * (i + 1) / segs;
                    Vector3f lo2 = ell(LATB[k], lon), hi2 = ell(LATB[k + 1], lon);
                    float tile = ((k * 5 + i / PER) % 6) / 6f;
                    float ua = (i % PER) / (float) PER, ub = (i % PER + 1) / (float) PER;
                    float u0 = tile + (1f - ua) / 6f, u1 = tile + (1f - ub) / 6f; // paintings are not mirrored
                    pv(vc, m, lo, u0, 1f, 240);  // the lower edge of the layer is the bottom of the painting
                    pv(vc, m, lo2, u1, 1f, 240);
                    pv(vc, m, hi2, u1, 0f, 240);
                    pv(vc, m, hi, u0, 0f, 240);
                    lo = lo2;
                    hi = hi2;
                }
            }
            c.end();
            c.buffers.endBatch(rt);
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            Entity t = c.mc.level.getEntity(targetId);
            float g = grow(s);
            if (t == null || t.isRemoved() || g < 0.02f) {
                return;
            }
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(t.getPosition(c.partial));
            for (int k = 0; k < TIERS; k++) {
                float f = tierProgress(g, k);
                if (f <= 0f) {
                    continue;
                }
                int segs = TILES[k] * PER, draw = Math.min(segs, Math.max(1, (int) Math.ceil(segs * f)));
                float off = (k % 2 == 0 ? 1f : -1f) * s * 0.2f;
                for (int e = k == 0 ? 0 : 1; e <= 1; e++) { // golden frames on the layer boundaries (hide the seams)
                    float lat = LATB[k + e];
                    Vector3f p0 = ell(lat, off);
                    for (int i = 1; i <= draw; i++) {
                        Vector3f p1 = ell(lat, off + TAU * i / segs);
                        if (i % 2 == 0 || i == draw) {
                            VfxGeo.streak(vc, m, p0.x, p0.y, p0.z, p1.x, p1.y, p1.z, 0.03f, 0.03f, 255, 220, 120, 110, 110);
                            p0 = p1;
                        }
                    }
                }
                if (f < 1f) { // front of the unrolling layer
                    int[] col = VfxGeo.hsv(k / (float) TIERS + s * 0.1f, 0.7f, 1f);
                    Vector3f h = ell((LATB[k] + LATB[k + 1]) / 2f, off + TAU * draw / segs);
                    VfxGeo.glow(vc, m, h.x, h.y, h.z, 0.9f, col[0], col[1], col[2], 120);
                    VfxGeo.sparkle(vc, m, h.x, h.y, h.z, 0.45f, s * 3f + k, 255, 240, 200, 230);
                }
            }
            for (int i = 0; i < 72; i++) { // square outline on the ground
                float a0 = TAU * i / 72f, a1 = TAU * (i + 1) / 72f;
                float r0 = rad(a0, 0f), r1 = rad(a1, 0f);
                VfxGeo.streak(vc, m, Mth.cos(a0) * r0, 0.05f, Mth.sin(a0) * r0, Mth.cos(a1) * r1, 0.05f, Mth.sin(a1) * r1,
                        0.05f, 0.05f, 255, 210, 120, (int) (170 * g), (int) (170 * g));
            }
            for (int i = 0; i < 24; i++) {
                float ang = rnd(i + 900) * TAU;
                float y = ((s * 0.25f + rnd(i + 901)) % 1f) * RY * 0.95f * g;
                float r = rad(ang, y) * 0.9f;
                int[] col = VfxGeo.hsv(rnd(i + 902), 0.6f, 1f);
                VfxGeo.sparkle(vc, m, Mth.cos(ang) * r, y, Mth.sin(ang) * r, 0.2f, s + i, col[0], col[1], col[2],
                        (int) (200 * g * (0.5f + 0.5f * Mth.sin(s * 5f + i))));
            }
            c.end();
        }
    }


    private static final float[] GX = new float[3], GY = new float[3];

    /**
     * A glass shard. The plane faces the camera. alpha pass (add=false): a pale translucent face of color (r,g,b);
     * additive pass (add=true): bright edges, an inner glint and a rare flash at the tip. a - overall opacity 0..1.
     */
    static void glassShard(VertexConsumer vc, Matrix4f m, boolean add, float x, float y, float z, float size, float rot,
                           int seed, int r, int g, int b, float a) {
        if (a <= 0.02f) {
            return;
        }
        for (int k = 0; k < 3; k++) {
            float ang = rot + k * TAU / 3f + (rnd(seed * 3 + k) - 0.5f) * 0.9f;
            float rad = size * (0.55f + 0.75f * rnd(seed * 5 + k + 9));
            GX[k] = Mth.cos(ang) * rad;
            GY[k] = Mth.sin(ang) * rad;
        }
        if (!add) {
            int tr = (r + 255) / 2, tg = (g + 255) / 2, tb = (b + 255) / 2; // light glass, slightly tinted
            int al = (int) (95 * a);
            VfxGeo.bb(vc, m, x, y, z, GX[0], GY[0], tr, tg, tb, al);
            VfxGeo.bb(vc, m, x, y, z, GX[1], GY[1], tr, tg, tb, al);
            VfxGeo.bb(vc, m, x, y, z, GX[2], GY[2], tr, tg, tb, al);
            VfxGeo.bb(vc, m, x, y, z, GX[2], GY[2], tr, tg, tb, al);
            return;
        }
        int er = (r + 765) / 4, eg = (g + 765) / 4, eb = (b + 765) / 4;
        for (int k = 0; k < 3; k++) {
            int k2 = (k + 1) % 3;
            VfxGeo.lineBB(vc, m, x, y, z, GX[k], GY[k], GX[k2], GY[k2], size * 0.07f + 0.004f, er, eg, eb, (int) (175 * a));
        }
        VfxGeo.lineBB(vc, m, x, y, z, GX[0] * 0.6f, GY[0] * 0.6f, GX[1] * 0.35f, GY[1] * 0.35f, size * 0.05f + 0.003f, 255, 255, 255, (int) (120 * a));
        float gl = Mth.sin(rot * 2.3f + seed) * 0.5f + 0.5f;
        if (gl > 0.82f) { // glint at the tip
            VfxGeo.sparkle(vc, m, x + VfxGeo.lx * GX[0] + VfxGeo.ux * GY[0], y + VfxGeo.ly * GX[0] + VfxGeo.uy * GY[0],
                    z + VfxGeo.lz * GX[0] + VfxGeo.uz * GY[0], size * 1.8f, rot, 255, 255, 255, (int) (230 * a * (gl - 0.82f) / 0.18f));
        }
    }

    // ================================================================== formulas
    static final String[] MATH = {
            "∫ e^x dx = e^x + C", "a² + b² = c²", "lim (1+1/n)^n = e", "Σ 1/n² = π²/6", "e^(iπ) + 1 = 0",
            "∇·E = ρ/ε₀", "d/dx sin x = cos x", "2x + 5 = 17", "√(x² + 1)", "det(A − λI) = 0",
            "P(A|B) = P(B|A)P(A)/P(B)", "x² − 5x + 6 = 0", "F = ma", "E = mc²", "12 × 7 = ?", "∂u/∂t = α∇²u",
            "log₂ 1024 = ?", "sin²θ + cos²θ = 1", "n! / (k!(n−k)!)", "∮ B·dl = μ₀I", "ax² + bx + c = 0",
            "3/4 + 5/8 = ?", "y = mx + b", "∫₀^π sin x dx", "(a+b)³ = ?", "tan θ = sin θ / cos θ",
            "f'(x) = lim Δy/Δx", "x + 3 = 9", "Δ = b² − 4ac", "π r²"};

    private static final int[][] CHALK = {{235, 240, 255}, {130, 230, 255}, {255, 235, 140}, {170, 255, 190}};

    // ================================================================== /learning
    /** Runes of an unknown language hang around the player for 2 seconds, then distort, break and crumble. */
    static final class Learning extends VfxEffects.Effect {
        private static final int N = 14;
        private final int entityId;

        Learning(long start, int entityId) {
            super(start, 4.2f);
            this.entityId = entityId;
        }

        private Vec3 wordPos(VfxCtx c, int i, float s) {
            Entity e = c.mc.level.getEntity(entityId);
            if (e == null || e.isRemoved()) {
                return null;
            }
            float a = rnd(i * 7 + 1) * TAU + s * 0.5f * (rnd(i * 7 + 2) < 0.5f ? 1f : -1f);
            float rad = 1.6f + 0.9f * rnd(i * 7 + 3);
            float y = 0.5f + 1.7f * rnd(i * 7 + 4) + 0.08f * Mth.sin(s * 2f + i);
            return e.getPosition(c.partial).add(Mth.cos(a) * rad, y, Mth.sin(a) * rad);
        }

        /** Words in calligraphic script: hang for 2 s, then distort, break and crumble. */
        @Override
        void renderScript(VfxCtx c, float s) {
            for (int i = 0; i < N; i++) {
                Vec3 p = wordPos(c, i, s);
                float tA = 0.5f * rnd(i * 7 + 5);
                if (p == null || s < tA) {
                    continue;
                }
                int seed = i * 23 + 9;
                float unit = unitOf(i);
                float fadeIn = c01((s - tA) / 0.4f);
                float u = c01((s - 2.0f) / 2.0f);
                String w = VfxWords.pseudo(seed);
                float scale = VfxScript.fit(w, unit * VfxScript.K);
                final int ii = i;
                final int tick = (int) (s * 14f);
                VfxScript.LetterFx fx = (j, n, l) -> {
                    float lu = s < 2.0f ? 0f : c01((u - 0.4f * rnd(ii * 31 + j)) / 0.6f);
                    float distort = s < 2.0f ? 0f : c01(u / 0.3f) * (1f - c01((lu - 0.15f) / 0.3f)); // distortion before breaking off
                    l.roll = Mth.sin(s * 30f + j * 1.7f) * 0.45f * distort + (s < 2.0f ? Mth.sin(s * 1.3f + ii) * 0.08f : 0f);
                    float fall = Math.max(0f, lu - 0.15f);
                    l.dy = -3.6f * fall * fall + Mth.sin(s * 22f + j * 2.3f) * 0.05f * distort;
                    l.dx = (rnd(ii * 31 + j + 500) - 0.5f) * 0.9f * fall;
                    float k = (1f + 0.5f * Mth.sin(s * 18f + j) * distort) * (1f - 0.5f * c01(lu));
                    l.sx = k * (1f + 0.5f * distort * (rnd(ii * 31 + j + 520) - 0.5f));
                    l.sy = k * (1f + 0.7f * distort * rnd(ii * 31 + j + 530));
                    l.alpha = fadeIn * (1f - c01((lu - 0.55f) / 0.45f));
                    if (distort > 0.3f && rnd(ii * 41 + j * 7 + tick * 13) < 0.3f * distort) {
                        l.ch = (char) ('a' + (int) (rnd(ii * 43 + j * 5 + tick * 11) * 26f)); // the letter is replaced
                    }
                };
                int rr = (int) Mth.lerp(u, 150f, 110f), gg = (int) Mth.lerp(u, 215f, 110f), bb = (int) Mth.lerp(u, 255f, 125f);
                VfxScript.draw(c, w, p, scale, 0f, argb(255, rr, gg, bb), argb(150, 0, 10, 30), 45, fx);
            }
        }

        private static float unitOf(int i) {
            return 0.13f + 0.05f * rnd(i * 7 + 6);
        }

        /** Glass shards from the crumbling words: pale faces (alpha) and bright edges (additive). */
        private void shards(VfxCtx c, float s, boolean add) {
            if (s < 2.1f) {
                return;
            }
            for (int i = 0; i < N; i++) {
                Vec3 p = wordPos(c, i, s);
                if (p == null) {
                    continue;
                }
                String w = VfxWords.pseudo(i * 23 + 9);
                float width = VfxScript.width(w, VfxScript.fit(w, unitOf(i) * VfxScript.K));
                Matrix4f m = c.begin(p);
                for (int q = 0; q < 12; q++) {
                    float age = s - (2.2f + 0.9f * rnd(i * 13 + q + 700));
                    if (age < 0f || age > 1.7f) {
                        continue;
                    }
                    float side = (rnd(i * 13 + q + 710) - 0.5f) * width;
                    float dx = -VfxGeo.lx * side + (rnd(i * 13 + q + 720) - 0.5f) * 0.6f * age;
                    float dy = -VfxGeo.ly * side - 2.4f * age * age;
                    float dz = -VfxGeo.lz * side;
                    float size = 0.06f + 0.07f * rnd(i * 13 + q + 730);
                    VfxMore.glassShard(c.vc, m, add, dx, dy, dz, size, rnd(i * 13 + q + 740) * TAU + age * (2f + 4f * rnd(i * 13 + q + 741)),
                            i * 13 + q, 150, 215, 255, 1f - c01(age / 1.7f));
                }
                c.end();
            }
        }

        @Override
        void renderAlpha(VfxCtx c, float s) {
            shards(c, s, false);
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            shards(c, s, true);
        }
    }

    // ================================================================== /maze
    /** Formulas and problems appear on the creature under the crosshair, more and more of them, then abruptly fly into its head. 3 seconds. */
    static final class Maze extends VfxEffects.Effect {
        private static final int N = 36;
        private final int targetId;

        Maze(long start, int targetId) {
            super(start, 3.0f);
            this.targetId = targetId;
        }

        private float tAppear(int i) {
            return 1.85f * (float) Math.pow(i / (N - 1f), 1.35);
        }

        @Override
        void renderScript(VfxCtx c, float s) {
            Entity t = c.mc.level.getEntity(targetId);
            if (t == null || t.isRemoved()) {
                return;
            }
            float h = t.getBbHeight();
            Vec3 feet = t.getPosition(c.partial);
            Vec3 ctr = feet.add(0, h * 0.6, 0), head = feet.add(0, h * 0.95, 0);
            for (int i = 0; i < N; i++) {
                float ta = tAppear(i);
                if (s < ta) {
                    continue;
                }
                float th = rnd(i * 5 + 1) * TAU + s * 0.5f * (i % 2 == 0 ? 1f : -1f);
                float r = 0.95f + 0.9f * rnd(i * 5 + 3);
                Vec3 p = ctr.add(Mth.cos(th) * r, (rnd(i * 5 + 4) - 0.35f) * h * 0.9f, Mth.sin(th) * r);
                float scale = 0.05f + 0.02f * rnd(i * 5 + 5);
                float a = c01((s - ta) / 0.25f);
                if (s > 2.15f) { // sharp throw into the head
                    float u = c01((s - 2.15f) / 0.35f);
                    if (u >= 1f) {
                        continue;
                    }
                    p = p.lerp(head, easeIn(u));
                    scale *= 1f - 0.8f * u;
                }
                int[] col = CHALK[i % CHALK.length];
                String text = MATH[(i * 7 + 3) % MATH.length];
                VfxScript.draw(c, text, p, VfxScript.fitFormula(text, scale), (rnd(i * 5 + 6) - 0.5f) * 20f,
                        argb((int) (255 * a), col[0], col[1], col[2]), argb((int) (170 * a), 0, 20, 50), (int) (60 * a), null);
            }
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            Entity t = c.mc.level.getEntity(targetId);
            if (t == null || t.isRemoved()) {
                return;
            }
            Vec3 feet = t.getPosition(c.partial);
            float h = t.getBbHeight();
            Matrix4f m = c.begin(feet.add(0, h * 0.95, 0));
            float count = Math.min(1f, s / 1.85f);
            VfxGeo.glow(c.vc, m, 0, 0, 0, 0.7f + 0.5f * count, 100, 190, 255, (int) (30 + 50 * count));
            if (s > 2.4f) { // flash in the head
                float k = c01((s - 2.4f) / 0.6f);
                VfxGeo.glow(c.vc, m, 0, 0, 0, 0.5f + 1.6f * k, 200, 240, 255, (int) (210 * Mth.sin(PI * k)));
                VfxGeo.annulusBB(c.vc, m, 0, 0, 0, k * 1.5f, k * 1.7f, 150, 220, 255, 0, (int) (170 * (1f - k)), 28);
            }
            c.end();
        }
    }

    // ================================================================== /int
    /** Formulas and problems around the player's head start to glow and crumble into shards of light. */
    static final class Intellect extends VfxEffects.Effect {
        private static final int N = 28;
        private static final float SHARD_LIFE = 1.4f;
        private final int entityId;

        Intellect(long start, int entityId) {
            super(start, 4.6f);
            this.entityId = entityId;
        }

        private Vec3 head(VfxCtx c) {
            Entity e = c.mc.level.getEntity(entityId);
            return (e == null || e.isRemoved()) ? null : e.getEyePosition(c.partial);
        }

        private Vec3 wordPos(int i, float s, Vec3 head) {
            float a = rnd(i * 5 + 1) * TAU + s * 0.7f * (rnd(i * 5 + 2) < 0.5f ? 1f : -1f);
            float r = 0.8f + 0.6f * rnd(i * 5 + 3);
            return head.add(Mth.cos(a) * r, (rnd(i * 5 + 4) - 0.4f) * 1.0f + 0.15f, Mth.sin(a) * r);
        }

        private float tAppear(int i) {
            return 2.0f * i / N;
        }

        private float tBreak(int i) {
            return 2.7f + 0.5f * rnd(i * 5 + 7);
        }

        private String text(int i) {
            return MATH[(i * 5 + 1) % MATH.length];
        }

        private float scaleOf(int i) {
            return VfxScript.fitFormula(text(i), 0.045f + 0.02f * rnd(i * 5 + 5));
        }

        /** The formulas glow, then the letters scatter and fade (shards of light are in renderAdd). */
        @Override
        void renderScript(VfxCtx c, float s) {
            Vec3 head = head(c);
            if (head == null) {
                return;
            }
            float glow = c01((s - 2.0f) / 0.7f);
            for (int i = 0; i < N; i++) {
                if (s < tAppear(i)) {
                    continue;
                }
                float tb = tBreak(i);
                float a = c01((s - tAppear(i)) / 0.25f);
                float brk = s >= tb ? (s - tb) / 0.6f : 0f;
                if (brk >= 1f) {
                    continue;
                }
                final int ii = i;
                final float bk = brk;
                VfxScript.LetterFx fx = brk <= 0f ? null : (j, n, l) -> {
                    l.dx = (rnd(ii * 31 + j + 100) - 0.5f) * 1.2f * bk;
                    l.dy = rnd(ii * 31 + j + 110) * 0.6f * bk - 1.2f * bk * bk;
                    l.roll = (rnd(ii * 31 + j + 120) - 0.5f) * 3f * bk;
                    l.alpha = 1f - bk;
                };
                int[] col = CHALK[i % CHALK.length];
                int rr = (int) Mth.lerp(glow, col[0], 255f), gg = (int) Mth.lerp(glow, col[1], 255f), bb = (int) Mth.lerp(glow, col[2], 255f);
                float scale = scaleOf(i) * (1f + 0.12f * glow * Mth.sin(s * 14f + i));
                VfxScript.draw(c, text(i), wordPos(i, s >= tb ? tb : s, head), scale, (rnd(i * 5 + 6) - 0.5f) * 20f,
                        argb((int) (255 * a), rr, gg, bb), argb((int) ((150 + 100 * glow) * a), 20, 120, 255),
                        (int) ((60 + 120 * glow) * a), fx);
            }
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            Vec3 head = head(c);
            if (head == null) {
                return;
            }
            float glow = c01((s - 2.0f) / 0.7f);
            Matrix4f m = c.begin(head);
            VertexConsumer vc = c.vc;
            for (int i = 0; i < N; i++) {
                float tb = tBreak(i);
                if (s >= tAppear(i) + 0.2f && s < tb && glow > 0f) { // glow of the words
                    Vec3 p = wordPos(i, s, head).subtract(head);
                    VfxGeo.glow(vc, m, (float) p.x, (float) p.y, (float) p.z, 0.35f + 0.25f * glow, 120, 200, 255,
                            (int) (40 + 110 * glow));
                }
                if (s < tb) {
                    continue;
                }
                float age = s - tb;
                if (age > SHARD_LIFE) {
                    continue;
                }
                Vec3 p0 = wordPos(i, tb, head).subtract(head);
                float width = VfxScript.width(text(i), scaleOf(i));
                if (age < 0.15f) {
                    VfxGeo.glow(vc, m, (float) p0.x, (float) p0.y, (float) p0.z, 0.8f, 200, 240, 255, (int) (160 * (1f - age / 0.15f)));
                }
                for (int k = 0; k < 7; k++) { // shards of light
                    float off = (k / 6f - 0.5f) * width;
                    float vx = (rnd(i * 17 + k + 800) - 0.5f) * 0.8f, vy = rnd(i * 17 + k + 810) * 0.5f, vz = (rnd(i * 17 + k + 820) - 0.5f) * 0.8f;
                    float px = (float) p0.x - VfxGeo.lx * off + vx * age;
                    float py = (float) p0.y - VfxGeo.ly * off + vy * age - 1.6f * age * age;
                    float pz = (float) p0.z - VfxGeo.lz * off + vz * age;
                    float da = rnd(i * 17 + k + 830) * TAU + age * 3f;
                    float len = 0.1f + 0.12f * rnd(i * 17 + k + 840);
                    float ex = (VfxGeo.lx * Mth.cos(da) + VfxGeo.ux * Mth.sin(da)) * len * 0.5f;
                    float ey = (VfxGeo.ly * Mth.cos(da) + VfxGeo.uy * Mth.sin(da)) * len * 0.5f;
                    float ez = (VfxGeo.lz * Mth.cos(da) + VfxGeo.uz * Mth.sin(da)) * len * 0.5f;
                    int al = (int) (230 * (1f - age / SHARD_LIFE));
                    VfxGeo.streak(vc, m, px - ex, py - ey, pz - ez, px + ex, py + ey, pz + ez, 0.02f, 0.02f, 190, 235, 255, al, al);
                    VfxGeo.sparkle(vc, m, px, py, pz, 0.1f, da, 220, 245, 255, al * 2 / 3);
                }
            }
            c.end();
        }
    }

    // ================================================================== /dist_inf
    /**
     * A 30x20 dome around the player. The surrounding blocks are copied as colored glass faces, then in random order
     * (no wave) they crumble into glass shards in the block colors, and the air inside the dome into transparent glass bits. 3.6 seconds.
     */
    static final class DistInf extends VfxEffects.Effect {
        static final float RX = 15f, RY = 20f;
        static final int MAX_FACES = 9000;
        private static final int AIR = 420;

        private final Vec3 center;
        private boolean scanned;
        private int faces;
        private float[] fx, fy, fz, fnx, fny, fnz, ft;
        private int[] fc;
        private final float[] ax = new float[AIR], ay = new float[AIR], az = new float[AIR];

        DistInf(long start, Vec3 center) {
            super(start, 3.6f);
            this.center = center;
        }

        private float tAir(int i) {
            return 0.5f + 1.5f * rnd(i + 1400);
        }

        private void scan(Minecraft mc) {
            scanned = true;
            Level level = mc.level;
            BlockPos base = BlockPos.containing(center);
            List<float[]> list = new ArrayList<>();
            BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
            BlockPos.MutableBlockPos np = new BlockPos.MutableBlockPos();
            for (int dx = -16; dx <= 16 && list.size() < 80000; dx++) {
                for (int dz = -16; dz <= 16; dz++) {
                    for (int dy = -1; dy <= 21; dy++) {
                        float hx = dx / RX, hz = dz / RX, hy = Math.max(0, dy) / RY;
                        if (hx * hx + hz * hz + hy * hy > 1.0f) {
                            continue;
                        }
                        bp.set(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
                        BlockState st = level.getBlockState(bp);
                        if (st.isAir()) {
                            continue;
                        }
                        int col = st.getMapColor(level, bp).col;
                        if (col == 0) {
                            continue;
                        }
                        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                            np.set(bp.getX() + d.getStepX(), bp.getY() + d.getStepY(), bp.getZ() + d.getStepZ());
                            BlockState nb = level.getBlockState(np);
                            if (nb.isAir() || !nb.canOcclude()) {
                                list.add(new float[]{
                                        (float) (bp.getX() + 0.5 + d.getStepX() * 0.5 - center.x),
                                        (float) (bp.getY() + 0.5 + d.getStepY() * 0.5 - center.y),
                                        (float) (bp.getZ() + 0.5 + d.getStepZ() * 0.5 - center.z),
                                        d.getStepX(), d.getStepY(), d.getStepZ(), col});
                            }
                        }
                    }
                }
            }
            if (list.size() > MAX_FACES) { // thin out evenly so the frame rate does not drop
                List<float[]> thin = new ArrayList<>();
                float keep = (float) MAX_FACES / list.size();
                for (int i = 0; i < list.size(); i++) {
                    if (rnd(i + 7000) < keep) {
                        thin.add(list.get(i));
                    }
                }
                list = thin;
            }
            faces = list.size();
            fx = new float[faces]; fy = new float[faces]; fz = new float[faces];
            fnx = new float[faces]; fny = new float[faces]; fnz = new float[faces];
            ft = new float[faces];
            fc = new int[faces];
            for (int i = 0; i < faces; i++) {
                float[] f = list.get(i);
                fx[i] = f[0]; fy[i] = f[1]; fz[i] = f[2];
                fnx[i] = f[3]; fny[i] = f[4]; fnz[i] = f[5];
                fc[i] = (int) f[6];
                ft[i] = 0.45f + 1.6f * rnd(i * 3 + 55); // random moment of crumbling: no wave
            }
            for (int i = 0; i < AIR; i++) { // glass bits of air inside the dome
                float rr = RX * 0.95f * Mth.sqrt(rnd(i * 3 + 1000));
                float ang = rnd(i * 3 + 1001) * TAU;
                ax[i] = Mth.cos(ang) * rr;
                az[i] = Mth.sin(ang) * rr;
                ay[i] = RY * Mth.sqrt(Math.max(0f, 1f - (rr / RX) * (rr / RX))) * rnd(i * 3 + 1002);
            }
        }

        /** Two glass shard faces from a crumbling block face. */
        private void faceShards(VertexConsumer vc, Matrix4f m, boolean add, int f, float s) {
            float age = s - ft[f];
            if (age < 0f || age > 1.7f) {
                return;
            }
            int r = (fc[f] >> 16) & 255, g = (fc[f] >> 8) & 255, b = fc[f] & 255;
            float ux, uy, uz, vx, vy, vz;
            if (Math.abs(fny[f]) > 0.5f) { ux = 1; uy = 0; uz = 0; vx = 0; vy = 0; vz = 1; }
            else if (Math.abs(fnx[f]) > 0.5f) { ux = 0; uy = 1; uz = 0; vx = 0; vy = 0; vz = 1; }
            else { ux = 1; uy = 0; uz = 0; vx = 0; vy = 1; vz = 0; }
            for (int q = 0; q < 2; q++) {
                float a1 = rnd(f * 3 + q + 10) - 0.5f, a2 = rnd(f * 3 + q + 20) - 0.5f;
                float px = fx[f] + ux * a1 + vx * a2 + fnx[f] * 0.35f * age + (rnd(f * 3 + q + 40) - 0.5f) * 0.7f * age;
                float py = fy[f] + uy * a1 + vy * a2 + fny[f] * 0.35f * age - 3.4f * age * age;
                float pz = fz[f] + uz * a1 + vz * a2 + fnz[f] * 0.35f * age + (rnd(f * 3 + q + 50) - 0.5f) * 0.7f * age;
                float size = (0.11f + 0.12f * rnd(f * 3 + q + 30)) * (1f - 0.25f * age);
                float rot = rnd(f * 3 + q + 60) * TAU + age * (2f + 5f * rnd(f * 3 + q + 61));
                glassShard(vc, m, add, px, py, pz, size, rot, f * 3 + q, r, g, b, 1f - c01(age / 1.7f));
            }
        }

        private void airShard(VertexConsumer vc, Matrix4f m, boolean add, int i, float s) {
            float age = s - tAir(i);
            float x = ax[i] + 0.25f * Mth.sin(s * 0.9f + i), z = az[i] + 0.25f * Mth.cos(s * 0.8f + i * 1.3f);
            float y = ay[i] + 0.2f * Mth.sin(s * 1.1f + i * 2f);
            float a;
            if (age > 0f) { // the glass bit crumbles along with the rest
                if (age > 1.5f) {
                    return;
                }
                y -= 2.8f * age * age;
                x += (rnd(i + 1500) - 0.5f) * 0.6f * age;
                a = 1f - c01(age / 1.5f);
            } else {
                a = 0.7f * c01(s / 0.4f);
            }
            glassShard(vc, m, add, x, y, z, 0.09f + 0.12f * rnd(i + 1600), rnd(i + 1700) * TAU + s * (1f + 2f * rnd(i + 1701)), i + 9000,
                    200, 225, 245, a);
        }

        @Override
        void renderAlpha(VfxCtx c, float s) {
            if (!scanned) {
                scan(c.mc);
            }
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(center);
            float appear = c01(s / 0.3f);
            for (int f = 0; f < faces; f++) {
                if (s >= ft[f]) {
                    faceShards(vc, m, false, f, s);
                    continue;
                }
                int r = (fc[f] >> 16) & 255, g = (fc[f] >> 8) & 255, b = fc[f] & 255;
                float ux, uy, uz, vx, vy, vz;
                if (Math.abs(fny[f]) > 0.5f) { ux = 1; uy = 0; uz = 0; vx = 0; vy = 0; vz = 1; }
                else if (Math.abs(fnx[f]) > 0.5f) { ux = 0; uy = 1; uz = 0; vx = 0; vy = 0; vz = 1; }
                else { ux = 1; uy = 0; uz = 0; vx = 0; vy = 1; vz = 0; }
                float cx0 = fx[f] + fnx[f] * 0.03f, cy0 = fy[f] + fny[f] * 0.03f, cz0 = fz[f] + fnz[f] * 0.03f;
                int a = (int) ((125 + 30 * Mth.sin(s * 3f + f * 0.7f)) * appear); // shimmering glass copy of the face
                HoloShapes.quad(vc, m, r, g, b, a,
                        cx0 - ux * 0.5f - vx * 0.5f, cy0 - uy * 0.5f - vy * 0.5f, cz0 - uz * 0.5f - vz * 0.5f,
                        cx0 + ux * 0.5f - vx * 0.5f, cy0 + uy * 0.5f - vy * 0.5f, cz0 + uz * 0.5f - vz * 0.5f,
                        cx0 + ux * 0.5f + vx * 0.5f, cy0 + uy * 0.5f + vy * 0.5f, cz0 + uz * 0.5f + vz * 0.5f,
                        cx0 - ux * 0.5f + vx * 0.5f, cy0 - uy * 0.5f + vy * 0.5f, cz0 - uz * 0.5f + vz * 0.5f);
            }
            for (int i = 0; i < AIR; i++) {
                airShard(vc, m, false, i, s);
            }
            c.end();
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            if (!scanned) {
                return;
            }
            float vis = fio(s, 0.3f, 0.6f, duration);
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(center);
            VfxGeo.shell(vc, m, 0, 0, 0, RX, RY, RX, 0f, PI / 2f, 10, 32, 200, 230, 255, (int) (2 * vis), (int) (22 * vis), 0, false, s, 0);
            for (int f = 0; f < faces; f++) {
                float age = s - ft[f];
                if (age >= 0f) {
                    faceShards(vc, m, true, f, s);
                } else if (age > -0.3f && f % 2 == 0) { // the face flashes its edges right before crumbling
                    float k = 1f + age / 0.3f;
                    float ux, uy, uz, vx, vy, vz;
                    if (Math.abs(fny[f]) > 0.5f) { ux = 1; uy = 0; uz = 0; vx = 0; vy = 0; vz = 1; }
                    else if (Math.abs(fnx[f]) > 0.5f) { ux = 0; uy = 1; uz = 0; vx = 0; vy = 0; vz = 1; }
                    else { ux = 1; uy = 0; uz = 0; vx = 0; vy = 1; vz = 0; }
                    float cx0 = fx[f] + fnx[f] * 0.04f, cy0 = fy[f] + fny[f] * 0.04f, cz0 = fz[f] + fnz[f] * 0.04f;
                    int a = (int) (200 * k * vis);
                    for (int q = 0; q < 4; q++) {
                        float s1 = (q == 0 || q == 3) ? -0.5f : 0.5f, t1 = (q < 2) ? -0.5f : 0.5f;
                        float s2 = (q == 0 || q == 1) ? 0.5f : -0.5f, t2 = (q == 0 || q == 3) ? -0.5f : 0.5f;
                        if (q == 1) { s1 = 0.5f; t1 = -0.5f; s2 = 0.5f; t2 = 0.5f; }
                        else if (q == 2) { s1 = 0.5f; t1 = 0.5f; s2 = -0.5f; t2 = 0.5f; }
                        else if (q == 3) { s1 = -0.5f; t1 = 0.5f; s2 = -0.5f; t2 = -0.5f; }
                        else { s1 = -0.5f; t1 = -0.5f; s2 = 0.5f; t2 = -0.5f; }
                        VfxGeo.streak(vc, m, cx0 + ux * s1 + vx * t1, cy0 + uy * s1 + vy * t1, cz0 + uz * s1 + vz * t1,
                                cx0 + ux * s2 + vx * t2, cy0 + uy * s2 + vy * t2, cz0 + uz * s2 + vz * t2,
                                0.035f, 0.035f, 215, 240, 255, a, a);
                    }
                }
            }
            for (int i = 0; i < AIR; i++) {
                airShard(vc, m, true, i, s);
            }
            c.end();
        }
    }

    // ================================================================== /cor_know
    /** Ominous runes of an unknown language fly into the target from four sides and are absorbed. 3 seconds. */
    static final class CorKnow extends VfxEffects.Effect {
        private static final int N = 28;
        private final int targetId;
        private final Vec3 point;

        CorKnow(long start, int targetId, Vec3 point) {
            super(start, 3.0f);
            this.targetId = targetId;
            this.point = point;
        }

        private Vec3 center(VfxCtx c) {
            Entity t = targetId >= 0 ? c.mc.level.getEntity(targetId) : null;
            if (t != null && !t.isRemoved()) {
                return t.getPosition(c.partial).add(0, t.getBbHeight() * 0.55, 0);
            }
            return point;
        }

        private float prog(int i, float s) {
            return (s - ((i / 4) * 0.22f + 0.05f * rnd(i * 5 + 1))) / 1.3f;
        }

        private Vec3 pos(int i, float u, Vec3 ctr) {
            int side = i % 4;
            float a = side * PI / 2f + (rnd(i * 5 + 2) - 0.5f) * 0.5f;
            float dist = 4.5f + 1.0f * rnd(i * 5 + 3);
            Vec3 start = ctr.add(Mth.cos(a) * dist, (rnd(i * 5 + 4) - 0.3f) * 1.4f, Mth.sin(a) * dist);
            return start.lerp(ctr, easeIn(u) * 0.85 + u * 0.15).add(0, Mth.sin(PI * u) * 0.3f * (side % 2 == 0 ? 1f : -1f), 0);
        }

        private static int[] color(int i) {
            int pick = (int) (rnd(i * 5 + 8) * 3f);
            return pick == 0 ? new int[]{200, 16, 28} : pick == 1 ? new int[]{138, 20, 168} : new int[]{170, 30, 60};
        }

        /** Words in calligraphic script, distorted and varied in size and color. */
        @Override
        void renderScript(VfxCtx c, float s) {
            Vec3 ctr = center(c);
            for (int i = 0; i < N; i++) {
                float u = prog(i, s);
                if (u <= 0f || u >= 1f) {
                    continue;
                }
                Vec3 p = pos(i, u, ctr);
                float a = c01(u * 6f);
                float unit = 0.17f * (1f - easeIn((u - 0.8f) / 0.2f)) * (0.85f + 0.3f * rnd(i * 5 + 6));
                if (unit < 0.01f) {
                    continue;
                }
                float roll = (rnd(i * 5 + 9) - 0.5f) * 0.9f + Mth.sin(s * 7f + i) * 0.1f;
                VfxScript.evil(c, i * 29 + 4, p, unit, roll, a, color(i), s, 0.7f + 0.8f * rnd(i * 5 + 11) + 0.5f * u);
            }
        }

        @Override
        void renderAlpha(VfxCtx c, float s) {
            Vec3 ctr = center(c);
            float env = (float) Math.pow(Mth.sin(PI * c01(s / 3f)), 0.6);
            Matrix4f m = c.begin(ctr);
            VfxGeo.discBB(c.vc, m, 0, 0, 0, 1.3f + 0.4f * Mth.sin(s * 6f), 14, 0, 18, (int) (70 * env), 14, 0, 18, 0, 16);
            c.end();
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            Vec3 ctr = center(c);
            int absorbed = 0;
            for (int i = 0; i < N; i++) {
                if (prog(i, s) >= 1f) {
                    absorbed++;
                }
            }
            float env = (float) Math.pow(Mth.sin(PI * c01(s / 3f)), 0.6);
            float pulse = 0.7f + 0.3f * Mth.sin(s * 9f);
            Matrix4f m = c.begin(ctr);
            VfxGeo.glow(c.vc, m, 0, 0, 0, 0.8f + 0.04f * absorbed, 180, 10, 40, (int) ((40 + 6 * absorbed) * pulse * env));
            c.end();
        }
    }
}
