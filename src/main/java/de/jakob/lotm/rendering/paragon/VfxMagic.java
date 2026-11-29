package de.jakob.lotm.rendering.paragon;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static de.jakob.lotm.rendering.paragon.VfxEffects.PI;
import static de.jakob.lotm.rendering.paragon.VfxEffects.TAU;
import static de.jakob.lotm.rendering.paragon.VfxEffects.ease;
import static de.jakob.lotm.rendering.paragon.VfxEffects.fio;
import static de.jakob.lotm.rendering.paragon.VfxGeo.rnd;
import static de.jakob.lotm.rendering.paragon.VfxText.argb;

/** Effects: corrupt_tome, hidden_info, ngrav, ingrav, enhance_r, distort_e, distort_law. */
final class VfxMagic {
    private VfxMagic() {}

    static float c01(float t) {
        return Mth.clamp(t, 0f, 1f);
    }

    static float easeOut(float t) {
        float u = 1f - c01(t);
        return 1f - u * u * u;
    }

    static float easeIn(float t) {
        t = c01(t);
        return t * t;
    }

    // ================================================================== /corrupt_tome
    /** The spell's runes appear around the book in the hand and are absorbed into it (no flash). 3 seconds. */
    static final class CorruptTome extends VfxEffects.Effect {
        private static final int N = 22;
        private final int entityId;

        CorruptTome(long start, int entityId) {
            super(start, 3.0f);
            this.entityId = entityId;
        }

        private Vec3 center(VfxCtx c) {
            Entity e = c.mc.level.getEntity(entityId);
            if (e == null || e.isRemoved()) {
                return null;
            }
            Vec3 look = e.getViewVector(c.partial);
            Vec3 flat = new Vec3(look.x, 0, look.z);
            flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
            return e.getEyePosition(c.partial).add(flat.scale(0.65)).add(0, -0.55, 0);
        }

        private float prog(int i, float s) {
            float t0 = 1.45f * rnd(i * 5 + 1);
            float life = 1.25f + 0.3f * rnd(i * 5 + 2);
            return (s - t0) / life;
        }

        private Vec3 pos(int i, float u, Vec3 C, float s) {
            float th = rnd(i * 5 + 3) * TAU;
            float ph = (float) Math.acos(2f * rnd(i * 5 + 4) - 1f);
            float r0 = 1.5f + 1.0f * rnd(i * 5 + 5);
            float r = r0 * (1f - u) * (1f - 0.6f * u);
            float sw = u * 3.2f * (rnd(i * 5 + 6) < 0.5f ? 1f : -1f);
            float dx = Mth.sin(ph) * Mth.cos(th), dy = Mth.cos(ph) * 0.8f, dz = Mth.sin(ph) * Mth.sin(th);
            float cs = Mth.cos(sw), sn = Mth.sin(sw);
            float j = 0.01f;
            return C.add((dx * cs - dz * sn) * r + j * Mth.sin(s * 41f + i * 3f),
                    dy * r + j * Mth.sin(s * 37f + i),
                    (dx * sn + dz * cs) * r + j * Mth.sin(s * 43f + i * 5f));
        }

        private float envelope(float s) {
            return (float) Math.pow(Mth.sin(PI * c01(s / 3f)), 0.6);
        }

        private int[] color(int i) {
            int pick = (int) (rnd(i * 5 + 8) * 3f);
            return pick == 0 ? new int[]{200, 16, 28} : pick == 1 ? new int[]{138, 20, 168} : new int[]{170, 30, 60};
        }

        /** Thin trails of being pulled into the book (glow). The words themselves are drawn in renderScript. */
        private void drawTrails(VfxCtx c, float s) {
            Vec3 C = center(c);
            if (C == null) {
                return;
            }
            Matrix4f m = c.begin(C);
            VertexConsumer vc = c.vc;
            for (int i = 0; i < N; i++) {
                float u = prog(i, s);
                if (u <= 0.55f || u >= 1f) {
                    continue;
                }
                Vec3 p = pos(i, u, C, s).subtract(C);
                float px = (float) p.x, py = (float) p.y, pz = (float) p.z;
                int[] col = color(i);
                float k = (u - 0.55f) / 0.45f;
                VfxGeo.streak(vc, m, px * (1f + 0.4f * k), py * (1f + 0.4f * k), pz * (1f + 0.4f * k), px, py, pz,
                        0.003f, 0.02f, col[0], col[1], col[2], 0, (int) (130 * k));
            }
            c.end();
        }

        /** Words: thin calligraphic script, each with its own word, size, color and degree of distortion. */
        @Override
        void renderScript(VfxCtx c, float s) {
            Vec3 C = center(c);
            if (C == null) {
                return;
            }
            for (int i = 0; i < N; i++) {
                float u = prog(i, s);
                if (u <= 0f || u >= 1f) {
                    continue;
                }
                Vec3 p = pos(i, u, C, s);
                float a = c01(u * 5f);
                float unit = (0.13f + 0.07f * rnd(i * 5 + 7)) * (1f - easeIn((u - 0.7f) / 0.3f));
                if (unit < 0.01f) {
                    continue;
                }
                float roll = (rnd(i * 5 + 9) - 0.5f) * 0.9f + Mth.sin(s * 7f + i) * 0.1f;
                float amount = 0.8f + 0.9f * rnd(i * 5 + 11) + 0.6f * u; // the words break more strongly toward the end
                VfxScript.evil(c, i * 19 + 3, p, unit, roll, a, color(i), s, amount);
            }
        }

        @Override
        void renderAlpha(VfxCtx c, float s) {
            Vec3 C = center(c);
            if (C == null) {
                return;
            }
            float env = envelope(s);
            Matrix4f m = c.begin(C);
            for (int k = 0; k < 7; k++) { // dark haze around the book
                float ang = s * 0.5f + k * TAU / 7f;
                float rad = 0.5f + 0.4f * rnd(k + 30);
                VfxGeo.discBB(c.vc, m, Mth.cos(ang) * rad, (rnd(k + 31) - 0.5f) * 0.8f, Mth.sin(ang) * rad,
                        0.7f + 0.3f * rnd(k + 32), 14, 0, 18, (int) (60 * env), 14, 0, 18, 0, 14);
            }
            c.end();
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            Vec3 C = center(c);
            if (C == null) {
                return;
            }
            float env = envelope(s);
            float pulse = 0.7f + 0.3f * Mth.sin(s * 9f);
            Matrix4f m = c.begin(C);
            VfxGeo.glow(c.vc, m, 0, 0, 0, 0.55f + 0.1f * pulse, 150, 12, 24, (int) (38 * env * pulse)); // faint glow of the book
            c.end();
            drawTrails(c, s);
        }
    }

    // ================================================================== /hidden_info
    /**
     * Mode 1: words around the player -> fly at what they are looking at -> crawl over the target for 1.5 s, fading -> are absorbed.
     * Mode 2: words around the player are absorbed into the player, 2 s.
     * Mode 3: black-red words burst out of the player and are pulled into a gloomy funnel; some words fly away.
     * The words are runes of an unknown language.
     */
    static final class HiddenInfo extends VfxEffects.Effect {
        private final int mode;
        private final int casterId;
        private final int targetId;
        private final Vec3 point;
        private final Vec3 normal;
        private final int words;

        HiddenInfo(long start, int mode, int casterId, int targetId, Vec3 point, Vec3 normal) {
            super(start, mode == 1 ? 3.7f : mode == 2 ? 2.0f : 3.6f);
            this.mode = mode;
            this.casterId = casterId;
            this.targetId = targetId;
            this.point = point;
            this.normal = normal;
            this.words = mode == 1 ? 12 : mode == 2 ? 14 : 18;
        }

        private Vec3 casterCenter(VfxCtx c) {
            Entity e = c.mc.level.getEntity(casterId);
            if (e == null || e.isRemoved()) {
                return null;
            }
            return e.getPosition(c.partial).add(0, e.getBbHeight() * 0.55, 0);
        }

        private Vec3 orbit(int i, float s, Vec3 B, float baseRad) {
            float a = rnd(i * 7 + 1) * TAU + s * 1.4f * (rnd(i * 7 + 2) < 0.5f ? 1f : -1f);
            float rad = baseRad + 0.5f * rnd(i * 7 + 3);
            float y = (rnd(i * 7 + 4) - 0.4f) * 1.2f;
            return B.add(Mth.cos(a) * rad, y, Mth.sin(a) * rad);
        }

        private Vec3 targetCenter(VfxCtx c) {
            if (targetId >= 0) {
                Entity t = c.mc.level.getEntity(targetId);
                if (t != null && !t.isRemoved()) {
                    return t.getPosition(c.partial).add(0, t.getBbHeight() * 0.5, 0);
                }
            }
            return point;
        }

        /** Position of a word crawling over the target (over the creature's surface or a block face). */
        private Vec3 crawl(VfxCtx c, int i, float s) {
            float dir = rnd(i * 7 + 10) < 0.5f ? 1f : -1f;
            Entity t = targetId >= 0 ? c.mc.level.getEntity(targetId) : null;
            if (t != null && !t.isRemoved()) {
                Vec3 ctr = t.getPosition(c.partial).add(0, t.getBbHeight() * 0.5, 0);
                float rx = t.getBbWidth() * 0.55f + 0.12f, ry = t.getBbHeight() * 0.5f + 0.1f;
                float th = rnd(i * 7 + 11) * TAU + dir * s * 0.9f;
                float ph = (rnd(i * 7 + 12) - 0.5f) * 1.6f + 0.45f * Mth.sin(s * 1.3f + rnd(i * 7 + 13) * 6f);
                return ctr.add(Mth.cos(th) * Mth.cos(ph) * rx, Mth.sin(ph) * ry, Mth.sin(th) * Mth.cos(ph) * rx);
            }
            Vec3 n = normal.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : normal.normalize();
            Vec3 ref = Math.abs(n.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 t1 = n.cross(ref).normalize();
            Vec3 t2 = n.cross(t1);
            float a1 = Mth.sin(s * 1.1f + rnd(i * 7 + 14) * 6f) * 0.7f;
            float a2 = Mth.sin(s * 0.8f + rnd(i * 7 + 15) * 6f) * 0.7f;
            return point.add(n.scale(0.07)).add(t1.scale(a1)).add(t2.scale(a2));
        }

        /** State of a word: {x, y, z, alpha, scale} or null if there is no word right now. */
        private double[] state(VfxCtx c, int i, float s, Vec3 B) {
            Vec3 p;
            float a = 1f, sc = 1f;
            if (mode == 1) {
                float tA = 0.55f * rnd(i * 7 + 5);
                float tF = 0.9f + 0.2f * rnd(i * 7 + 6);
                float tC = tF + 0.7f;
                float crawlEnd = tC + 1.5f;
                float absEnd = crawlEnd + 0.35f;
                if (s < tA || s > absEnd) {
                    return null;
                }
                if (s < tF) {
                    p = orbit(i, s, B, 1.3f);
                    a = c01((s - tA) / 0.3f);
                } else if (s < tC) {
                    float u = (s - tF) / 0.7f;
                    p = orbit(i, tF, B, 1.3f).lerp(crawl(c, i, s), ease(u)).add(0, Mth.sin(PI * u) * 0.6f, 0);
                } else if (s < crawlEnd) {
                    p = crawl(c, i, s);
                    a = 1f - 0.45f * ((s - tC) / 1.5f); // the words crawl and become more transparent
                } else {
                    float u = (s - crawlEnd) / 0.35f;
                    p = crawl(c, i, s).lerp(targetCenter(c), easeIn(u));
                    a = 0.55f * (1f - u);
                    sc = 1f - 0.85f * u;
                }
            } else if (mode == 2) {
                float tA = 0.35f * rnd(i * 7 + 5);
                float tIn = 0.7f + 0.25f * rnd(i * 7 + 6);
                if (s < tA || s > tIn + 0.9f) {
                    return null;
                }
                Vec3 o = orbit(i, s, B, 1.5f);
                if (s < tIn) {
                    p = o;
                    a = c01((s - tA) / 0.3f);
                } else {
                    float u = (s - tIn) / 0.9f;
                    p = B.add(o.subtract(B).scale(1f - easeIn(u)));
                    sc = 1f - 0.9f * u;
                }
            } else {
                float ts = 0.25f * rnd(i * 7 + 5);
                float tP = 0.55f + 0.9f * rnd(i * 7 + 6);
                if (s < ts || s > tP + 1.1f) {
                    return null;
                }
                float th = rnd(i * 7 + 7) * TAU;
                float ph = (float) Math.acos(2f * rnd(i * 7 + 8) - 1f);
                float dist = 1.8f + 1.2f * rnd(i * 7 + 9);
                Vec3 q = B.add(Mth.sin(ph) * Mth.cos(th) * dist, Mth.cos(ph) * 0.7f * dist, Mth.sin(ph) * Mth.sin(th) * dist);
                if (s < tP) { // fast burst out of the player
                    float u = c01((s - ts) / 0.4f);
                    p = B.lerp(q, easeOut(u));
                    a = c01((s - ts) / 0.08f);
                } else { // being pulled into the funnel in a spiral
                    float u = (s - tP) / 1.1f;
                    Vec3 base = q.lerp(point, easeIn(u));
                    float ang = u * 7f + i;
                    float rad = (1f - u) * 1.2f;
                    float cs = Mth.cos(ang) * rad, sn = Mth.sin(ang) * rad;
                    p = base.add(VfxGeo.lx * cs + VfxGeo.ux * sn, VfxGeo.ly * cs + VfxGeo.uy * sn,
                            VfxGeo.lz * cs + VfxGeo.uz * sn);
                    sc = 1f - u * u * 0.95f;
                }
                p = p.add(0.01f * Mth.sin(s * 53f + i), 0.01f * Mth.sin(s * 47f + i * 2f), 0);
            }
            return new double[]{p.x, p.y, p.z, a, sc};
        }

        private float vortexR(float s) {
            float open = easeOut(c01((s - 0.2f) / 0.6f));
            float coll = c01((s - 2.65f) / 0.6f);
            return 2.4f * open * (1f - easeIn(coll));
        }

        private float vortexSpin(float s) {
            float coll = c01((s - 2.65f) / 0.6f);
            return s * 1.4f + coll * coll * 14f;
        }

        /** Rune words in calligraphic script. In mode 3 - pale rainbow and distorted. */
        @Override
        void renderScript(VfxCtx c, float s) {
            Vec3 B = casterCenter(c);
            if (B == null) {
                return;
            }
            for (int i = 0; i < words; i++) {
                double[] st = state(c, i, s, B);
                if (st == null) {
                    continue;
                }
                float a = (float) st[3];
                float unit = mode == 3 ? 0.17f * (0.85f + 0.3f * rnd(i * 7 + 16)) * (float) st[4] : (0.1f + 0.04f * rnd(i * 7 + 16)) * (float) st[4];
                if (a * 255f < 8f || unit < 0.008f) {
                    continue;
                }
                float roll = mode == 3 ? (rnd(i * 7 + 17) - 0.5f) * 0.6f : 0f;
                putWord(c, new Vec3(st[0], st[1], st[2]), i * 13 + mode * 101 + 7, unit, roll, a, i, s);
            }
            if (mode == 3) { // words that burst out of the funnel and fly away
                for (int j = 0; j < 8; j++) {
                    float age = s - (1.5f + 0.13f * j);
                    if (age < 0f || age > 1.3f) {
                        continue;
                    }
                    float th = rnd(j + 5000) * TAU, ph = (float) Math.acos(2f * rnd(j + 5010) - 1f);
                    float dist = 0.8f + 5.5f * easeOut(age / 1.3f);
                    Vec3 p = point.add(Mth.sin(ph) * Mth.cos(th) * dist, Mth.cos(ph) * dist * 0.6f + age * 0.5f,
                            Mth.sin(ph) * Mth.sin(th) * dist);
                    float a = c01(age / 0.15f) * (1f - c01((age - 0.7f) / 0.6f));
                    putWord(c, p, 700 + j * 17, 0.17f, (rnd(j + 5020) - 0.5f) * 0.8f, a, j, s);
                }
            }
        }

        private void putWord(VfxCtx c, Vec3 p, int seed, float unit, float roll, float a, int i, float s) {
            String w = VfxWords.pseudo(seed);
            float scale = VfxScript.fit(w, unit * VfxScript.K);
            float deg = (float) Math.toDegrees(roll);
            if (mode == 3) { // distorted words like those of /cor_know
                int pick = (int) (rnd(seed + 3) * 3f); // the same words and colors as /cor_know
                int[] col = pick == 0 ? new int[]{200, 16, 28} : pick == 1 ? new int[]{138, 20, 168} : new int[]{170, 30, 60};
                VfxScript.evil(c, seed, p, unit, roll, a, col, s, 0.7f + 0.8f * rnd(seed + 11));
            } else {
                int rgb = VfxWords.INFO_RGB[i % VfxWords.INFO_RGB.length];
                VfxScript.draw(c, w, p, scale, deg, argb((int) (255 * a), (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255),
                        argb((int) (170 * a), 0, 10, 24), (int) (45 * a), VfxScript.glitch(seed, s, 0.12f, scale));
            }
        }

        private static final int[][] GLASS = {{230, 30, 40}, {255, 215, 45}, {40, 90, 255}, {60, 220, 255}, {60, 200, 90}, {255, 140, 30}};
        private static final float[] K_IN = {0.08f, 0.24f, 0.46f, 0.72f, 0.93f};
        private static final float[] K_OUT = {0.24f, 0.46f, 0.72f, 0.93f, 1.0f};
        private static final int KN = 12; // symmetry: 12 wedges

        /** Rotation angle of ring k: the rings rotate in different directions and speed up on collapse. */
        private float ringBase(int k, float s) {
            return (k % 2 == 0 ? 1f : -1f) * (s * 0.25f + vortexSpin(s) * 0.2f);
        }

        /** Thin dark lead partitions of the stained glass between the colored panes. */
        @Override
        void renderAlpha(VfxCtx c, float s) {
            if (mode != 3) {
                return;
            }
            float R = vortexR(s);
            if (R < 0.05f) {
                return;
            }
            Matrix4f m = c.begin(point);
            VertexConsumer vc = c.vc;
            float wedge = TAU / KN;
            for (int k = 0; k < K_IN.length; k++) {
                float b = ringBase(k, s), rin = R * K_IN[k], rout = R * K_OUT[k];
                for (int j = 0; j < KN * 2; j++) { // radial partitions
                    float a = b + j * wedge / 2f;
                    VfxGeo.lineBB(vc, m, 0, 0, 0, Mth.cos(a) * rin, Mth.sin(a) * rin, Mth.cos(a) * rout, Mth.sin(a) * rout, 0.012f, 28, 14, 8, 150);
                }
                for (int j = 0; j < 48; j++) { // ring partitions
                    float a0 = TAU * j / 48f, a1 = TAU * (j + 1) / 48f;
                    VfxGeo.lineBB(vc, m, 0, 0, 0, Mth.cos(a0) * rout, Mth.sin(a0) * rout, Mth.cos(a1) * rout, Mth.sin(a1) * rout, 0.014f, 28, 14, 8, 150);
                }
            }
            c.end();
        }

        /**
         * Mode 3: the funnel is a stained-glass kaleidoscope. 12-fold symmetry, five rings of bright glass (red gems with a
         * yellow core, yellow petals, blue and turquoise facets, green and orange snakes), glints and a star in the center.
         */
        @Override
        void renderAdd(VfxCtx c, float s) {
            if (mode != 3) {
                return;
            }
            float R = vortexR(s);
            Matrix4f m = c.begin(point);
            VertexConsumer vc = c.vc;
            float wedge = TAU / KN;
            if (R >= 0.05f) {
                float breath = 1f + 0.025f * Mth.sin(s * 3f);
                VfxGeo.glow(vc, m, 0, 0, 0, R * 1.9f, 255, 190, 80, 34);
                VfxGeo.glow(vc, m, 0, 0, 0, R * 1.5f, 70, 110, 255, 34);
                for (int k = 0; k < K_IN.length; k++) {
                    float b = ringBase(k, s), rin = R * K_IN[k] * breath, rout = R * K_OUT[k] * breath;
                    for (int w = 0; w < KN; w++) {
                        float ac = b + w * wedge, ah = b + (w + 0.5f) * wedge;
                        switch (k) {
                            case 0 -> { // turquoise facets near the center, blue ones between them
                                cell(vc, m, rin, rout, ac - wedge * 0.34f, ac + wedge * 0.34f, GLASS[3], 215, 120);
                                cell(vc, m, rin, rout, ah - wedge * 0.12f, ah + wedge * 0.12f, GLASS[2], 190, 90);
                            }
                            case 1 -> { // yellow petals and blue wedges
                                cell(vc, m, rin, rout, ac - wedge * 0.3f, ac + wedge * 0.3f, GLASS[1], 220, 130);
                                cell(vc, m, rin, rout, ah - wedge * 0.2f, ah + wedge * 0.2f, GLASS[2], 200, 110);
                            }
                            case 2 -> { // red gems with a yellow core between blue and turquoise glass
                                cell(vc, m, rin, rout, ah - wedge * 0.3f, ah + wedge * 0.3f, GLASS[2], 190, 100);
                                cell(vc, m, rin, rout, ac - wedge * 0.12f, ac + wedge * 0.12f, GLASS[3], 150, 80);
                                float gr = (rin + rout) / 2f, gx = Mth.cos(ac) * gr, gy = Mth.sin(ac) * gr, gs = R * 0.095f;
                                VfxGeo.discBB(vc, m, gx, gy, 0, gs, GLASS[0][0], GLASS[0][1], GLASS[0][2], 230, 255, 90, 60, 120, 14);
                                VfxGeo.discBB(vc, m, gx, gy, 0, gs * 0.42f, 255, 235, 120, 230, 255, 160, 60, 0, 10);
                                VfxGeo.sparkle(vc, m, gx + gs * 0.35f, gy + gs * 0.35f, 0, gs * 0.7f, s * 2f + w, 255, 255, 255,
                                        (int) (110 + 110 * Mth.sin(s * 4f + w * 1.7f)));
                            }
                            case 3 -> { // yellow and green snakes, orange beads at the joints
                                cell(vc, m, rin, rout, ac - wedge * 0.28f, ac + wedge * 0.28f, GLASS[1], 220, 120);
                                cell(vc, m, rin, rout, ah - wedge * 0.2f, ah + wedge * 0.2f, GLASS[4], 200, 100);
                                float br = rin + (rout - rin) * 0.5f;
                                VfxGeo.discBB(vc, m, Mth.cos(ah) * br, Mth.sin(ah) * br, 0, R * 0.03f, 255, 150, 40, 230, 255, 150, 40, 0, 8);
                                float a1 = ac - wedge * 0.18f, a2 = ac - wedge * 0.1f; // glint on the glass
                                VfxGeo.lineBB(vc, m, 0, 0, 0, Mth.cos(a1) * (rin + 0.1f * R), Mth.sin(a1) * (rin + 0.1f * R),
                                        Mth.cos(a2) * (rout - 0.06f * R), Mth.sin(a2) * (rout - 0.06f * R), 0.01f, 255, 255, 255, 120);
                            }
                            default -> { // rim: yellow-orange with red and blue beads
                                cell(vc, m, rin, rout, ac, ah, GLASS[w % 2 == 0 ? 1 : 5], 230, 170);
                                float br = (rin + rout) / 2f;
                                int[] bc = GLASS[w % 2 == 0 ? 0 : 2];
                                VfxGeo.discBB(vc, m, Mth.cos(ac) * br, Mth.sin(ac) * br, 0, R * 0.04f, bc[0], bc[1], bc[2], 235, bc[0], bc[1], bc[2], 0, 10);
                            }
                        }
                    }
                }
                for (int w = 0; w < KN; w++) { // star in the center
                    float a = ringBase(0, s) + w * wedge;
                    VfxGeo.spike(vc, m, 0, 0, 0, R * 0.02f, R * 0.22f, a, 0.04f, 200, 245, 255, 210);
                }
                VfxGeo.glow(vc, m, 0, 0, 0, R * 0.2f, 255, 255, 255, 170);
                VfxGeo.sparkle(vc, m, 0, 0, 0, R * 0.3f, s * 0.8f, 255, 255, 255, 220);
                for (int p = 0; p < 5; p++) { // gems fly inward, repeated mirrored in all wedges
                    float u = (s * 0.6f + rnd(p + 5100)) % 1f;
                    float rr = R * (1.4f - 1.3f * u), phi = rnd(p + 5110) * wedge * 0.5f + u * 0.5f;
                    int[] col = GLASS[(int) (rnd(p + 5120) * GLASS.length) % GLASS.length];
                    int al = (int) (180 * Mth.sin(PI * u));
                    for (int w = 0; w < KN; w++) {
                        for (int sg = -1; sg <= 1; sg += 2) {
                            float ang = w * wedge + sg * phi;
                            VfxGeo.sparkle(vc, m, Mth.cos(ang) * rr, Mth.sin(ang) * rr, 0, 0.07f, s * 2f + p, col[0], col[1], col[2], al);
                        }
                    }
                }
            }
            if (s > 3.2f) { // colored shock wave on collapse
                float k = c01((s - 3.2f) / 0.4f);
                for (int q = 0; q < 3; q++) {
                    int[] col = GLASS[(q * 2 + 1) % GLASS.length];
                    float rr = k * (2.4f + 0.5f * q);
                    VfxGeo.annulusBB(vc, m, 0, 0, 0, rr, rr + 0.15f, col[0], col[1], col[2], 0, (int) (130 * (1f - k)), 32);
                }
            }
            c.end();
        }

        /** One colored pane: a ring sector, brighter toward the center, slightly lighter at the edge. */
        private static void cell(VertexConsumer vc, Matrix4f m, float rin, float rout, float a0, float a1, int[] col, int aIn, int aOut) {
            VfxGeo.sectorBB(vc, m, 0, 0, 0, rin, rout, a0, a1, col[0], col[1], col[2], aIn, aOut, 2);
        }
    }


    // ================================================================== zones
    /** A zone of radius 10 blocks around a point, 10 seconds. */
    abstract static class Zone extends VfxEffects.Effect {
        static final float R = 10f;
        static final float H = 11f;
        final Vec3 pos;

        Zone(long start, Vec3 pos) {
            super(start, 10f);
            this.pos = pos;
        }

        float env(float s) {
            return fio(s, 0.9f, 1.3f, duration);
        }
    }

    /** Anime speed lines: a stream up (up) or down inside the circle. */
    private static void speedLines(VertexConsumer vc, Matrix4f m, float s, float e, int count, boolean up,
                                   float spMin, float spRange, float lenMin, float lenRange,
                                   int r, int g, int b, int seedBase) {
        for (int i = 0; i < count; i++) {
            int sd = seedBase + i * 7;
            float rr = Zone.R * 0.97f * Mth.sqrt(rnd(sd + 1));
            float a = rnd(sd + 2) * TAU;
            float x = Mth.cos(a) * rr, z = Mth.sin(a) * rr;
            float len = lenMin + lenRange * rnd(sd + 3);
            float sp = spMin + spRange * rnd(sd + 4);
            float ph = (s * sp + rnd(sd + 5)) % 1f;
            int al = (int) (170 * e * Mth.sin(PI * ph));
            if (al < 4) {
                continue;
            }
            float w = 0.018f + 0.03f * rnd(sd + 6);
            if (up) {
                float y = ph * (Zone.H + len) - len * 0.5f;
                VfxGeo.streak(vc, m, x, y - len, z, x, y, z, 0.004f, w, r, g, b, 0, al);
            } else {
                float y = Zone.H + len * 0.5f - ph * (Zone.H + len);
                VfxGeo.streak(vc, m, x, y + len, z, x, y, z, 0.004f, w, r, g, b, 0, al);
            }
        }
    }

    // ------------------------------------------------------------------ /ngrav
    /** The air presses up and down at once: line streams, chevrons, compressing discs, shock rings. */
    static final class Ngrav extends Zone {
        Ngrav(long start, Vec3 pos) {
            super(start, pos);
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            float e = env(s);
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(pos);
            // circle on the ground
            HoloShapes.ringXZ(vc, m, 200, 215, 255, 0, 0.05f, 0, R - 0.2f, R, 0, TAU, (int) (210 * e), 72);
            HoloShapes.ringXZ(vc, m, 160, 180, 255, 0, 0.05f, 0, R - 0.95f, R - 0.85f, 0, TAU, (int) (90 * e), 72);
            HoloShapes.beam(vc, m, 150, 170, 255, 0.04f, 0.04f, 0, R, (int) (8 * e), (int) (46 * e), 48);
            // transparent wall and rings running along it (up and down)
            HoloShapes.beam(vc, m, 170, 190, 255, 0, H, R, R, (int) (40 * e), 0, 48);
            for (int k = 0; k < 4; k++) {
                float ph = (s * 0.55f + k * 0.25f) % 1f;
                HoloShapes.ringXZ(vc, m, 190, 215, 255, 0, ph * H, 0, R - 0.12f, R, 0, TAU,
                        (int) (140 * e * Mth.sin(PI * ph)), 64);
                float ph2 = (s * 0.55f + k * 0.25f + 0.125f) % 1f;
                HoloShapes.ringXZ(vc, m, 225, 190, 255, 0, H - ph2 * H, 0, R - 0.12f, R, 0, TAU,
                        (int) (140 * e * Mth.sin(PI * ph2)), 64);
            }
            // compressing plates above and below
            float press = 0.5f + 0.5f * Mth.sin(s * 3.2f);
            float topY = H - 1.6f * press, botY = 0.05f + 1.6f * press;
            for (float y : new float[]{topY, botY}) {
                HoloShapes.beam(vc, m, 200, 200, 255, y, y, 0, R * 0.98f, 0, (int) (40 * e), 48);
                HoloShapes.ringXZ(vc, m, 230, 230, 255, 0, y, 0, R - 0.15f, R * 0.98f, 0, TAU, (int) (150 * e), 64);
            }
            // impact ring in the middle
            float ph = (s * 0.8f) % 1f;
            float rr = R * ph;
            HoloShapes.ringXZ(vc, m, 255, 255, 255, 0, H * 0.5f, 0, Math.max(0f, rr - 0.18f), rr, 0, TAU,
                    (int) (200 * e * (1f - ph)), 64);
            // speed lines in both directions at once
            speedLines(vc, m, s, e, 90, true, 0.35f, 0.5f, 1.2f, 3.2f, 190, 215, 255, 100);
            speedLines(vc, m, s, e, 90, false, 0.35f, 0.5f, 1.2f, 3.2f, 225, 190, 255, 900);
            // dust motes
            for (int i = 0; i < 30; i++) {
                float rr2 = R * 0.95f * Mth.sqrt(rnd(i * 3 + 2000));
                float a = rnd(i * 3 + 2001) * TAU;
                float y = ((s * 0.3f + rnd(i * 3 + 2002)) % 1f) * H;
                float tw = 0.5f + 0.5f * Mth.sin(s * 5f + i);
                VfxGeo.sparkle(vc, m, Mth.cos(a) * rr2, y, Mth.sin(a) * rr2, 0.1f, s + i, 230, 230, 255, (int) (160 * e * tw));
            }
            c.end();
        }
    }

    // ------------------------------------------------------------------ /ingrav
    /** The air presses from above downward: heavy streams down, falling layers, cracks and dust waves on the ground. */
    static final class Ingrav extends Zone {
        Ingrav(long start, Vec3 pos) {
            super(start, pos);
        }

        @Override
        void renderAlpha(VfxCtx c, float s) {
            float e = env(s);
            Matrix4f m = c.begin(pos);
            for (int k = 0; k < 2; k++) { // dust clouds spreading from the center
                float ph = (s * 1.2f + k * 0.5f) % 1f;
                float rr = R * ph;
                for (int j = 0; j < 14; j++) {
                    float a = TAU * j / 14f + k;
                    VfxGeo.discBB(c.vc, m, Mth.cos(a) * rr, 0.35f, Mth.sin(a) * rr, 0.9f, 110, 100, 96,
                            (int) (46 * e * (1f - ph)), 110, 100, 96, 0, 12);
                }
            }
            c.end();
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            float e = env(s);
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(pos);
            // circle on the ground
            HoloShapes.ringXZ(vc, m, 190, 160, 255, 0, 0.05f, 0, R - 0.2f, R, 0, TAU, (int) (210 * e), 72);
            HoloShapes.ringXZ(vc, m, 150, 120, 230, 0, 0.05f, 0, R - 0.95f, R - 0.85f, 0, TAU, (int) (90 * e), 72);
            HoloShapes.beam(vc, m, 150, 120, 255, 0.04f, 0.04f, 0, R, (int) (6 * e), (int) (50 * e), 48);
            // a wall along which stripes flow down
            HoloShapes.beam(vc, m, 170, 150, 255, 0, H, R, R, 0, (int) (44 * e), 48);
            for (int k = 0; k < 4; k++) {
                float ph = (s * 0.7f + k * 0.25f) % 1f;
                HoloShapes.ringXZ(vc, m, 200, 180, 255, 0, H - ph * H, 0, R - 0.12f, R, 0, TAU,
                        (int) (150 * e * Mth.sin(PI * ph)), 64);
            }
            // falling pressure layers
            for (int k = 0; k < 3; k++) {
                float ph = (s * 0.6f + k / 3f) % 1f;
                float y = H * (1f - ph);
                float env = Mth.sin(PI * ph);
                HoloShapes.beam(vc, m, 170, 150, 255, y, y, 0, R * 0.98f, 0, (int) (60 * e * env), 48);
                HoloShapes.ringXZ(vc, m, 230, 215, 255, 0, y, 0, R - 0.15f, R * 0.98f, 0, TAU, (int) (140 * e * env), 64);
            }
            // shock rings near the ground
            for (int k = 0; k < 2; k++) {
                float ph = (s * 1.2f + k * 0.5f) % 1f;
                float rr = R * ph;
                HoloShapes.ringXZ(vc, m, 255, 225, 255, 0, 0.07f, 0, Math.max(0f, rr - 0.25f), rr, 0, TAU,
                        (int) (200 * e * (1f - ph)), 64);
            }
            // cracks in the ground
            for (int j = 0; j < 20; j++) {
                float a = TAU * j / 20f + rnd(j + 3000) * 0.3f;
                float rmax = R * (0.5f + 0.5f * rnd(j + 3001));
                float grow = c01((s - 0.3f - 0.04f * j) / 1.4f);
                int segs = (int) (grow * 8f);
                float px = 0, pz = 0;
                for (int k = 1; k <= segs; k++) {
                    float rad = 0.5f + (rmax - 0.5f) * k / 8f;
                    float off = (rnd(j * 13 + k + 3100) - 0.5f) * 0.9f;
                    float nx = Mth.cos(a) * rad - Mth.sin(a) * off, nz = Mth.sin(a) * rad + Mth.cos(a) * off;
                    float glow = (0.7f + 0.3f * Mth.sin(s * 4f + j)) * e;
                    VfxGeo.flatLineXZ(vc, m, px, pz, nx, nz, 0.06f, 0.18f, 255, 90, 220, (int) (50 * glow), (int) (50 * glow));
                    VfxGeo.flatLineXZ(vc, m, px, pz, nx, nz, 0.065f, 0.05f, 255, 200, 255, (int) (200 * glow), (int) (200 * glow));
                    px = nx;
                    pz = nz;
                }
            }
            // heavy streams downward
            speedLines(vc, m, s, e, 150, false, 0.7f, 0.8f, 2f, 5f, 200, 185, 255, 100);
            speedLines(vc, m, s, e, 50, false, 1.0f, 0.8f, 3f, 5f, 255, 255, 255, 5000);
            c.end();
        }
    }

    // ------------------------------------------------------------------ /distort_law
    /**
     * Rune words of an unknown language drift through the zone: they appear, hover, then "say goodbye" - they tremble, and the letters one by one
     * fall down, fading. The words are in different phases, so something is always falling.
     */
    static final class DistortLaw extends Zone {
        private static final int N = 36;

        DistortLaw(long start, Vec3 pos) {
            super(start, pos);
        }

        /** Words in calligraphic script: they drift, then tremble, and the letters fall down one by one. */
        @Override
        void renderScript(VfxCtx c, float s) {
            float e = env(s);
            for (int i = 0; i < N; i++) {
                float cyc = 3.4f + 0.8f * rnd(i * 9 + 1);
                float t = s + cyc * rnd(i * 9 + 2);
                int cycleIdx = (int) Math.floor(t / cyc);
                float ph = (t - cycleIdx * cyc) / cyc;
                int seed = i * 17 + cycleIdx * 101 + 3;
                float a = rnd(seed * 3 + 1) * TAU, hr = R * 0.88f * Mth.sqrt(rnd(seed * 3 + 2));
                float hx = Mth.cos(a) * hr + 0.8f * Mth.sin(s * 0.6f + i);
                float hz = Mth.sin(a) * hr + 0.8f * Mth.sin(s * 0.5f + i * 1.3f);
                float hy = 0.9f + 4.6f * rnd(seed * 3 + 3) + 0.2f * Mth.sin(s * 1.2f + i);
                float unit = 0.16f + 0.1f * rnd(seed * 3 + 4);
                int[] col = VfxWords.LAW_RGB[(i + cycleIdx) % VfxWords.LAW_RGB.length];
                float fadeIn = c01(ph / 0.12f);
                float farewell = ph > 0.62f ? (ph - 0.62f) * cyc : 0f; // seconds since the start of the goodbye
                String w = VfxWords.pseudo(seed);
                float scale = VfxScript.fit(w, unit * VfxScript.K);
                final float fe = fadeIn * e;
                final int sd = seed;
                final float fw = farewell;
                VfxScript.LetterFx fx = (j, n, l) -> {
                    float ft = Math.max(0f, fw - 0.55f * rnd(sd * 7 + j)); // when this letter breaks off
                    float tremble = fw > 0f ? Mth.sin(s * 25f + j * 1.7f) * 0.12f : 0f;
                    l.alpha = fe * (1f - c01(ft / 1.0f));
                    l.dy = -2.4f * ft * ft;
                    l.dx = (rnd(sd * 7 + j + 50) - 0.5f) * 0.6f * ft;
                    l.roll = (rnd(sd * 7 + j + 60) - 0.5f) * 3f * ft + tremble;
                };
                if (fe * 255f < 6f) {
                    continue;
                }
                VfxScript.draw(c, w, pos.add(hx, hy, hz), scale, 0f, argb(255, col[0], col[1], col[2]),
                        argb(150, 10, 0, 20), 45, fx);
            }
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            float e = env(s);
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(pos);
            int tick = (int) (s * 10f);
            for (int k = 0; k < 36; k++) { // zone border with interference
                float a0 = TAU * k / 36f, a1 = TAU * (k + 1) / 36f;
                float off = (rnd(k + tick * 37) - 0.5f) * (tick % 4 == 0 ? 0.7f : 0.12f);
                HoloShapes.ringXZ(vc, m, 230, 90, 255, 0, 0.05f, 0, R - 0.14f + off, R + off, a0, a1,
                        (int) (200 * e * (0.5f + 0.5f * rnd(k + tick))), 2);
            }
            HoloShapes.beam(vc, m, 200, 120, 255, 0.04f, 0.04f, 0, R, (int) (5 * e), (int) (34 * e), 48);
            for (int k = 0; k < 6; k++) { // rotating marks around the circle
                float a0 = s * 0.6f + k * TAU / 6f;
                HoloShapes.ringXZ(vc, m, 255, 220, 255, 0, 0.055f, 0, R - 0.7f, R - 0.4f, a0, a0 + 0.22f, (int) (170 * e), 5);
            }
            c.end();
        }
    }

    // ------------------------------------------------------------------ /enhance_r
    /**
     * A huge hatch (opening of radius 7, plate up to 10 blocks, i.e. across the whole zone). The leaves do not lift but twist
     * in a spiral and slide under the plate-housing. Inside there is only darkness that slowly turns slightly red. Air streams around.
     */
    static final class EnhanceR extends Zone {
        static final float RH = 7f;
        static final float OUT = 10f;
        static final int BLADES = 10;

        EnhanceR(long start, Vec3 pos) {
            super(start, pos);
        }

        private float open(float s) {
            float o = ease(c01((s - 0.6f) / 2.0f));
            float cl = ease(c01((s - 8.2f) / 1.6f));
            return o * (1f - cl);
        }

        private float appear(float s) {
            return ease(c01(s / 0.5f)) * (1f - ease(c01((s - 9.3f) / 0.7f)));
        }

        private float red(float s) {
            return c01((s - 1.5f) / 7f) * 0.55f;
        }

        // ---- opaque metal
        @Override
        void renderSolid(VfxCtx c, float s) {
            float sc = appear(s);
            if (sc <= 0.01f) {
                return;
            }
            float op = open(s);
            VertexConsumer vc = c.vc;
            c.begin(pos);
            c.pose.scale(sc, 1f, sc);
            Matrix4f m = c.pose.last().pose();
            // plate-housing around the opening
            HoloShapes.ringXZ(vc, m, 118, 124, 134, 0, 0.30f, 0, RH, OUT, 0, TAU, 255, 96);
            HoloShapes.ringXZ(vc, m, 206, 212, 222, 0, 0.31f, 0, RH - 0.18f, RH, 0, TAU, 255, 96);
            HoloShapes.ringXZ(vc, m, 70, 74, 82, 0, 0.29f, 0, OUT - 0.4f, OUT, 0, TAU, 255, 96);
            VfxGeo.cylY(vc, m, 90, 96, 106, OUT, 0f, 0.30f, 96);
            VfxGeo.cylY(vc, m, 60, 64, 72, RH, 0f, 0.30f, 96);
            for (int k = 0; k < 24; k++) { // plate seams
                float a = TAU * k / 24f;
                VfxGeo.flatLineXZ(vc, m, Mth.cos(a) * (RH + 0.2f), Mth.sin(a) * (RH + 0.2f), Mth.cos(a) * (OUT - 0.45f),
                        Mth.sin(a) * (OUT - 0.45f), 0.305f, 0.07f, 64, 68, 78, 255, 255);
            }
            for (int k = 0; k < 40; k++) { // rivets
                float a = TAU * k / 40f, rr = (RH + OUT) / 2f;
                HoloShapes.ringXZ(vc, m, 196, 202, 210, Mth.cos(a) * rr, 0.32f, Mth.sin(a) * rr, 0f, 0.15f, 0, TAU, 255, 8);
            }
            for (int k = 0; k < 56; k++) {
                float a = TAU * k / 56f, rr = RH + 0.5f;
                HoloShapes.ringXZ(vc, m, 176, 182, 192, Mth.cos(a) * rr, 0.32f, Mth.sin(a) * rr, 0f, 0.08f, 0, TAU, 255, 6);
            }
            // dark shaft, slowly turning slightly red
            float red = red(s);
            HoloShapes.ringXZ(vc, m, (int) (2 + 46 * red), (int) (3 * red), (int) (3 + 8 * red), 0, 0.08f, 0, 0f, RH, 0, TAU, 255, 96);
            for (int k = 0; k < BLADES; k++) {
                blade(vc, m, k, op);
            }
            c.end();
        }

        /** A leaf: the vertices on the rim rotate in a spiral and the tip moves from the center to the rim - under the plate. */
        private void blade(VertexConsumer vc, Matrix4f m, int k, float op) {
            float gap = 0.02f;
            float t0 = TAU * k / BLADES + gap, t1 = TAU * (k + 1) / BLADES - gap, tm = (t0 + t1) / 2f;
            float tw = 1.1f * op;
            float ax = RH * Mth.cos(t0 + tw * 0.5f), az = RH * Mth.sin(t0 + tw * 0.5f);
            float bx = RH * Mth.cos(t1 + tw * 0.5f), bz = RH * Mth.sin(t1 + tw * 0.5f);
            float rc = RH * 0.97f * op;
            float cx = rc * Mth.cos(tm + tw), cz = rc * Mth.sin(tm + tw);
            float y = 0.14f + 0.004f * k - 0.05f * op;
            float bulge = RH * 0.07f * (1f - op * 0.5f);
            // convex, identically twisted ribs
            float d0x = cx - ax, d0z = cz - az, l0 = Mth.sqrt(d0x * d0x + d0z * d0z) + 1e-4f;
            float d1x = cx - bx, d1z = cz - bz, l1 = Mth.sqrt(d1x * d1x + d1z * d1z) + 1e-4f;
            float e0x = (ax + cx) / 2f - d0z / l0 * bulge, e0z = (az + cz) / 2f + d0x / l0 * bulge;
            float e1x = (bx + cx) / 2f - d1z / l1 * bulge, e1z = (bz + cz) / 2f + d1x / l1 * bulge;
            int shade = (k % 2 == 0) ? 0 : 10;
            int lr = 172 + shade, lg = 178 + shade, lb = 190 + shade;
            int mr = 148 + shade, mg = 154 + shade, mb = 166 + shade;
            int dr = 108 + shade, dg = 114 + shade, db = 126 + shade;
            HoloShapes.vert(vc, m, ax, y, az, lr, lg, lb, 255);
            HoloShapes.vert(vc, m, bx, y, bz, lr, lg, lb, 255);
            HoloShapes.vert(vc, m, e1x, y, e1z, mr, mg, mb, 255);
            HoloShapes.vert(vc, m, e0x, y, e0z, mr, mg, mb, 255);
            HoloShapes.vert(vc, m, e0x, y, e0z, mr, mg, mb, 255);
            HoloShapes.vert(vc, m, e1x, y, e1z, mr, mg, mb, 255);
            HoloShapes.vert(vc, m, cx, y, cz, dr, dg, db, 255);
            HoloShapes.vert(vc, m, cx, y, cz, dr, dg, db, 255);
        }

        private static void square(VertexConsumer vc, Matrix4f m, float x, float y, float z, float size, int r, int g, int b, int a) {
            VfxGeo.bb(vc, m, x, y, z, -size, -size, r, g, b, a);
            VfxGeo.bb(vc, m, x, y, z, size, -size, r, g, b, a);
            VfxGeo.bb(vc, m, x, y, z, size, size, r, g, b, a);
            VfxGeo.bb(vc, m, x, y, z, -size, size, r, g, b, a);
        }

        // ---- dust, debris and smoke pulled into the shaft
        @Override
        void renderAlpha(VfxCtx c, float s) {
            float op = open(s), sc = appear(s);
            if (op <= 0.02f || sc <= 0.01f) {
                return;
            }
            float e = env(s);
            Matrix4f m = c.begin(pos);
            VertexConsumer vc = c.vc;
            for (int i = 0; i < 40; i++) { // dusty whirl
                float u = (s * 0.35f + rnd(i * 5 + 9000)) % 1f;
                float r = OUT * (1f - u) * 0.85f + 0.5f;
                float ang = rnd(i * 5 + 9001) * TAU + u * 5.5f;
                VfxGeo.discBB(vc, m, Mth.cos(ang) * r, 0.4f + 2.2f * u * rnd(i * 5 + 9002), Mth.sin(ang) * r,
                        0.7f + 1.1f * u, 120, 108, 96, (int) (40 * op * e * Mth.sin(PI * u)), 120, 108, 96, 0, 10);
            }
            for (int i = 0; i < 70; i++) { // debris
                float u = (s * 0.5f + rnd(i * 3 + 9100)) % 1f;
                float r = (OUT + 1f) * (float) Math.pow(1f - u, 1.3) + 0.4f;
                float ang = rnd(i * 3 + 9101) * TAU + u * 4.5f;
                square(vc, m, Mth.cos(ang) * r, 0.5f + 1.4f * rnd(i * 3 + 9102) * (1f - u), Mth.sin(ang) * r,
                        0.05f + 0.06f * rnd(i * 3 + 9103), 36, 32, 30, (int) (210 * op * e * Mth.sqrt(Mth.sin(PI * u))));
            }
            for (int i = 0; i < 12; i++) { // dark smoke from the shaft
                float u = (s * 0.3f + rnd(i + 9200)) % 1f;
                float ang = rnd(i + 9210) * TAU, r = RH * 0.6f * rnd(i + 9220);
                VfxGeo.discBB(vc, m, Mth.cos(ang) * r, 0.5f + 5f * u, Mth.sin(ang) * r, 1.2f + 1.8f * u, 25, 12, 16,
                        (int) (38 * op * e * Mth.sin(PI * u)), 25, 12, 16, 0, 10);
            }
            c.end();
        }

        // ---- air streams and a barely noticeable crimson glow
        @Override
        void renderAdd(VfxCtx c, float s) {
            float op = open(s), sc = appear(s);
            if (op <= 0.02f || sc <= 0.01f) {
                return;
            }
            float e = env(s);
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(pos);
            for (int i = 0; i < 170; i++) { // air spirals inward
                float u = (s * 0.55f + rnd(i * 5 + 8000)) % 1f;
                float a0 = rnd(i * 5 + 8001) * TAU;
                float h0 = 0.35f + 1.6f * rnd(i * 5 + 8002);
                float u0 = Math.max(0f, u - 0.04f);
                float r1 = OUT * (float) Math.pow(1f - u, 1.4) + 0.4f;
                float r0 = OUT * (float) Math.pow(1f - u0, 1.4) + 0.4f;
                float an1 = a0 + u * 4.2f, an0 = a0 + u0 * 4.2f;
                int al = (int) (150 * op * e * Math.pow(u, 0.6));
                VfxGeo.flatLineXZ(vc, m, Mth.cos(an0) * r0, Mth.sin(an0) * r0, Mth.cos(an1) * r1, Mth.sin(an1) * r1,
                        h0 * (1f - 0.3f * u), 0.03f + 0.05f * u, 190, 190, 205, 0, al);
            }
            for (int k = 0; k < 3; k++) { // compressing pressure waves
                float f = (s * 0.45f + k / 3f) % 1f;
                float rr = OUT * (1f - f) + 1.5f;
                HoloShapes.ringXZ(vc, m, 190, 190, 210, 0, 0.4f, 0, rr - 0.12f, rr, 0, TAU, (int) (90 * op * e * (1f - f)), 64);
            }
            float red = red(s);
            HoloShapes.beam(vc, m, 255, 40, 30, 0.09f, 0.09f, 0f, RH, 0, (int) (40 * red * op / 0.55f), 48); // faint crimson glow
            c.end();
        }
    }

    // ================================================================== /distort_e
    /**
     * A volumetric electromagnetic field of radius 10 and height 11: throughout the volume (wide, up and down) hang several
     * magnetic dipole fields pointing in different directions. The field lines of each field twist and rotate,
     * glowing charges run along them, the field axes slowly turn. Between the fields and in random places
     * of the volume lightning flashes (with branches, sometimes striking the ground). 10 seconds.
     */
    static final class DistortE extends Zone {
        private static final int F = 8;          // fields
        private static final int SLOTS = 9;      // lightning "cells"
        private static final int PHIS = 5;       // field lines by azimuth
        private static final float[] LF = {0.55f, 1.0f}; // line shells
        private static final int SEG = 16;
        private static final int[][] PAL = {{90, 200, 255}, {170, 120, 255}, {110, 150, 255}, {255, 190, 90}, {90, 230, 230}};

        DistortE(long start, Vec3 pos) {
            super(start, pos);
        }

        private float rise(float s) {
            return easeOut(c01(s / 1.2f));
        }

        /** One field: center, axis a and perpendicular b, d, size, line rotation, twist, color. */
        private static final class Fld {
            float cx, cy, cz, ax, ay, az, bx, by, bz, dx, dy, dz, size, spin, twist, appear;
            int[] col;
        }

        private Fld[] fields(float s) {
            Fld[] out = new Fld[F];
            for (int f = 0; f < F; f++) {
                Fld d = new Fld();
                float ang = f * 2.39996f + rnd(f * 11 + 1) * 1.2f;
                float rad = R * 0.82f * Mth.sqrt((f + 0.5f) / F);
                float fy = (f * 0.618f + rnd(f * 11 + 2) * 0.25f) % 1f;
                d.cx = Mth.cos(ang) * rad + 0.5f * Mth.sin(s * 0.5f + f);
                d.cz = Mth.sin(ang) * rad + 0.5f * Mth.cos(s * 0.4f + f * 1.7f);
                d.cy = 1.6f + (H - 3.2f) * fy + 0.4f * Mth.sin(s * 0.6f + f * 2f);
                d.size = 2.3f + 1.5f * rnd(f * 11 + 3);
                // each field's axis direction is its own and slowly turns
                float th = rnd(f * 11 + 4) * PI + 0.4f * Mth.sin(s * 0.7f + f);
                float om = (rnd(f * 11 + 5) < 0.5f ? 1f : -1f) * (0.3f + 0.5f * rnd(f * 11 + 6));
                float ph = rnd(f * 11 + 7) * TAU + om * s;
                d.ax = Mth.sin(th) * Mth.cos(ph);
                d.ay = Mth.cos(th);
                d.az = Mth.sin(th) * Mth.sin(ph);
                float hx = Math.abs(d.ay) < 0.9f ? 0f : 1f, hy = Math.abs(d.ay) < 0.9f ? 1f : 0f;
                float bx = d.ay * 0f - d.az * hy, by = d.az * hx - d.ax * 0f, bz = d.ax * hy - d.ay * hx;
                float bl = Mth.sqrt(bx * bx + by * by + bz * bz) + 1e-5f;
                d.bx = bx / bl; d.by = by / bl; d.bz = bz / bl;
                d.dx = d.ay * d.bz - d.az * d.by;
                d.dy = d.az * d.bx - d.ax * d.bz;
                d.dz = d.ax * d.by - d.ay * d.bx;
                d.spin = (rnd(f * 11 + 8) < 0.5f ? 1f : -1f) * (0.5f + 0.7f * rnd(f * 11 + 9)) * s;
                d.twist = 1.0f + 0.8f * Mth.sin(s * 0.9f + f * 1.3f);
                d.col = PAL[f % PAL.length];
                d.appear = easeOut(c01((s - 0.12f * f) / 1.2f));
                out[f] = d;
            }
            return out;
        }

        /** A point on a field line: lf - shell, phi - azimuth, th - latitude (0.3..PI-0.3). */
        private static void fieldPoint(Fld d, float lf, float phi, float th, float[] o) {
            float r = d.size * d.appear * lf * Mth.sin(th) * Mth.sin(th);
            float ph = phi + d.spin + d.twist * Mth.cos(th);
            float x = r * Mth.sin(th) * Mth.cos(ph), z = r * Mth.sin(th) * Mth.sin(ph), y = r * Mth.cos(th);
            o[0] = d.cx + d.bx * x + d.ax * y + d.dx * z;
            o[1] = d.cy + d.by * x + d.ay * y + d.dy * z;
            o[2] = d.cz + d.bz * x + d.az * y + d.dz * z;
        }

        /** A zigzag discharge: triple layer (violet fringe, blue glow, white core). */
        static void arc(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
                                int seed, float jag, float w, float e) {
            float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
            float len = Mth.sqrt(dx * dx + dy * dy + dz * dz) + 1e-4f;
            float ux = -dz, uz = dx;
            float ul = Mth.sqrt(ux * ux + uz * uz);
            if (ul < 1e-4f) {
                ux = 1f; uz = 0f; ul = 1f;
            }
            ux /= ul; uz /= ul;
            float vx = dy * uz, vy = dz * ux - dx * uz, vz = -dy * ux;
            float vl = Mth.sqrt(vx * vx + vy * vy + vz * vz) + 1e-4f;
            vx /= vl; vy /= vl; vz /= vl;
            float amp = jag * Mth.sqrt(len) * 0.35f;
            int segs = 12;
            float px = x0, py = y0, pz = z0;
            for (int i = 1; i <= segs; i++) {
                float t = (float) i / segs;
                float off = i == segs ? 0f : amp * Mth.sin(PI * t);
                float a = (rnd(seed * 13 + i) - 0.5f) * 2f, b = (rnd(seed * 17 + i) - 0.5f) * 2f;
                float nx = x0 + dx * t + (ux * a + vx * b) * off;
                float ny = y0 + dy * t + vy * b * off;
                float nz = z0 + dz * t + (uz * a + vz * b) * off;
                VfxGeo.streak(vc, m, px, py, pz, nx, ny, nz, w * 3.2f, w * 3.2f, 170, 120, 255, (int) (60 * e), (int) (60 * e));
                VfxGeo.streak(vc, m, px, py, pz, nx, ny, nz, w * 1.8f, w * 1.8f, 90, 190, 255, (int) (110 * e), (int) (110 * e));
                VfxGeo.streak(vc, m, px, py, pz, nx, ny, nz, w * 0.6f, w * 0.6f, 235, 248, 255, (int) (250 * e), (int) (250 * e));
                px = nx;
                py = ny;
                pz = nz;
            }
        }

        private void bolts(VfxCtx c, Matrix4f m, float s, float e, Fld[] fl) {
            VertexConsumer vc = c.vc;
            float[] a = new float[3], b = new float[3];
            for (int q = 0; q < SLOTS; q++) {
                float period = 0.45f + 0.8f * rnd(q * 5 + 900);
                float t = s + rnd(q * 5 + 901) * period;
                int cyc = (int) Math.floor(t / period);
                float ph = t - cyc * period;
                float life = 0.14f + 0.12f * rnd(cyc * 7 + q * 11 + 902);
                if (ph > life || s < 0.9f) {
                    continue;
                }
                float fk = (1f - ph / life) * (((int) (ph * 70f)) % 2 == 0 ? 1f : 0.65f);
                int sd = cyc * 31 + q * 101;
                if (rnd(sd + 1) < 0.6f) { // between two fields: from field line to field line
                    int fa = (int) (rnd(sd + 2) * F) % F;
                    int fb = (fa + 1 + (int) (rnd(sd + 3) * (F - 1))) % F;
                    fieldPoint(fl[fa], LF[(sd & 1)], rnd(sd + 4) * TAU, 0.7f + (PI - 1.4f) * rnd(sd + 5), a);
                    fieldPoint(fl[fb], LF[((sd >> 1) & 1)], rnd(sd + 6) * TAU, 0.7f + (PI - 1.4f) * rnd(sd + 7), b);
                } else { // in a random place of the volume, sometimes striking the ground
                    float ang = rnd(sd + 8) * TAU, rr = (R - 0.8f) * Mth.sqrt(rnd(sd + 9));
                    a[0] = Mth.cos(ang) * rr;
                    a[1] = 2.5f + (H - 2.5f) * rnd(sd + 10);
                    a[2] = Mth.sin(ang) * rr;
                    if (rnd(sd + 11) < 0.45f) {
                        b[0] = a[0] + (rnd(sd + 12) - 0.5f) * 3f;
                        b[1] = 0.05f;
                        b[2] = a[2] + (rnd(sd + 13) - 0.5f) * 3f;
                    } else {
                        float da = rnd(sd + 14) * TAU, dp = (rnd(sd + 15) - 0.5f) * 2f, dl = 3f + 3.5f * rnd(sd + 16);
                        b[0] = a[0] + Mth.cos(da) * dl;
                        b[1] = Mth.clamp(a[1] + dp * dl, 0.3f, H);
                        b[2] = a[2] + Mth.sin(da) * dl;
                    }
                }
                float ee = e * fk;
                arc(vc, m, a[0], a[1], a[2], b[0], b[1], b[2], sd * 3 + 7, 0.75f, 0.06f, ee);
                for (int br = 0; br < 2; br++) { // branches
                    float u = 0.25f + 0.5f * rnd(sd + 20 + br);
                    float bx = a[0] + (b[0] - a[0]) * u, by = a[1] + (b[1] - a[1]) * u, bz = a[2] + (b[2] - a[2]) * u;
                    float ea = rnd(sd + 30 + br) * TAU, ep = (rnd(sd + 40 + br) - 0.5f) * 1.4f, el = 1.5f + 2f * rnd(sd + 50 + br);
                    arc(vc, m, bx, by, bz, bx + Mth.cos(ea) * el, Math.max(0.05f, by + ep * el), bz + Mth.sin(ea) * el,
                            sd * 5 + br * 13 + 9, 0.9f, 0.035f, ee * 0.8f);
                }
                VfxGeo.glow(vc, m, a[0], a[1], a[2], 1.1f, 190, 220, 255, (int) (110 * ee));
                VfxGeo.glow(vc, m, b[0], b[1], b[2], 1.1f, 190, 220, 255, (int) (110 * ee));
            }
        }

        @Override
        void renderAdd(VfxCtx c, float s) {
            float e = env(s);
            if (rise(s) <= 0.02f) {
                return;
            }
            VertexConsumer vc = c.vc;
            Matrix4f m = c.begin(pos);
            Fld[] fl = fields(s);
            float[] p0 = new float[3], p1 = new float[3];
            for (int f = 0; f < F; f++) {
                Fld d = fl[f];
                if (d.appear <= 0.02f) {
                    continue;
                }
                int[] col = d.col;
                VfxGeo.glow(vc, m, d.cx, d.cy, d.cz, d.size * 0.9f * d.appear, col[0], col[1], col[2], (int) (22 * e * d.appear));
                int li = 0;
                for (float lf : LF) {
                    for (int j = 0; j < PHIS; j++, li++) {
                        float phi = TAU * j / PHIS + (lf > 0.8f ? 0.3f : 0f);
                        float pulse = 0.75f + 0.25f * Mth.sin(s * 3f + f + li);
                        fieldPoint(d, lf, phi, 0.3f, p0);
                        for (int i = 1; i <= SEG; i++) { // field line from pole to pole
                            float th = 0.3f + (PI - 0.6f) * i / SEG;
                            fieldPoint(d, lf, phi, th, p1);
                            float al = e * d.appear * pulse;
                            VfxGeo.streak(vc, m, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], 0.07f, 0.07f,
                                    col[0], col[1], col[2], (int) (26 * al), (int) (26 * al));
                            VfxGeo.streak(vc, m, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], 0.018f, 0.018f,
                                    Math.min(255, col[0] + 70), Math.min(255, col[1] + 50), Math.min(255, col[2] + 30),
                                    (int) (115 * al), (int) (115 * al));
                            p0[0] = p1[0]; p0[1] = p1[1]; p0[2] = p1[2];
                        }
                        // a charge runs along the line - shows the field direction
                        float u = (s * 0.4f * (j % 2 == 0 ? 1f : -1f) + rnd(f * 53 + li * 7 + 1)) % 1f;
                        if (u < 0f) {
                            u += 1f;
                        }
                        fieldPoint(d, lf, phi, 0.3f + (PI - 0.6f) * u, p0);
                        VfxGeo.sparkle(vc, m, p0[0], p0[1], p0[2], 0.11f, s * 4f + li, 255, 250, 235,
                                (int) (230 * e * d.appear * Mth.sin(PI * u)));
                    }
                }
            }
            // volume boundaries: rings on the ground and at height, thin vertical lines
            float k = rise(s);
            HoloShapes.ringXZ(vc, m, 120, 190, 255, 0, 0.05f, 0, R - 0.12f, R, 0, TAU, (int) (70 * e * k), 72);
            HoloShapes.ringXZ(vc, m, 120, 190, 255, 0, H * k, 0, R - 0.08f, R, 0, TAU, (int) (28 * e * k), 72);
            for (int i = 0; i < 20; i++) {
                float a = TAU * i / 20f;
                float fl2 = 0.5f + 0.5f * Mth.sin(s * 2f + i * 1.7f);
                VfxGeo.streak(vc, m, Mth.cos(a) * R, 0f, Mth.sin(a) * R, Mth.cos(a) * R, H * k, Mth.sin(a) * R, 0.03f, 0.03f,
                        120, 190, 255, (int) (22 * e * fl2), (int) (6 * e * fl2));
            }
            bolts(c, m, s, e, fl);
            c.end();
        }
    }
}
