package de.jakob.lotm.rendering.sun;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static de.jakob.lotm.rendering.sun.SunStarDrawer.*;

@OnlyIn(Dist.CLIENT)
public final class LightCastle {
    private LightCastle() {}

    private static final ResourceLocation GLASS = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/light/light_glass.png");

    public static final float HALF = 17f;
    public static final int RISE_TICKS = 80, FADE_TICKS = 40;
    private static final int PART_RISE = 50;

    private static final float[] GLASS_RGB = {1f, 0.92f, 0.7f};
    private static final float[] EDGE = {1f, 0.93f, 0.72f};
    private static final float[] WINDOW = {1f, 0.86f, 0.5f};

    private static final class Part {
        final float delay;
        float top;
        final List<float[]> glass = new ArrayList<>();   // quads: 4 x (x, y, z, u, v)
        final List<float[]> edges = new ArrayList<>();   // x0 y0 z0 x1 y1 z1
        final List<float[]> windows = new ArrayList<>(); // quads: 4 x (x, y, z)
        final List<float[]> seam = new ArrayList<>();    // ground footprint segments x0 z0 x1 z1

        Part(float delay) {
            this.delay = delay;
        }

        void quad(float[] a, float[] b, float[] c, float[] d) {
            glass.add(new float[]{a[0], a[1], a[2], a[3], a[4], b[0], b[1], b[2], b[3], b[4],
                    c[0], c[1], c[2], c[3], c[4], d[0], d[1], d[2], d[3], d[4]});
            top = Math.max(top, Math.max(Math.max(a[1], b[1]), Math.max(c[1], d[1])));
        }

        void edge(float x0, float y0, float z0, float x1, float y1, float z1) {
            edges.add(new float[]{x0, y0, z0, x1, y1, z1});
        }

        void box(float x0, float y0, float z0, float x1, float y1, float z1, boolean seamed) {
            box(x0, y0, z0, x1, y1, z1, seamed, true);
        }

        void box(float x0, float y0, float z0, float x1, float y1, float z1, boolean seamed, boolean allEdges) {
            float s = 3f;
            quad(p(x0, y0, z1, x0 / s, -y0 / s), p(x1, y0, z1, x1 / s, -y0 / s), p(x1, y1, z1, x1 / s, -y1 / s), p(x0, y1, z1, x0 / s, -y1 / s));
            quad(p(x1, y0, z0, x1 / s, -y0 / s), p(x0, y0, z0, x0 / s, -y0 / s), p(x0, y1, z0, x0 / s, -y1 / s), p(x1, y1, z0, x1 / s, -y1 / s));
            quad(p(x0, y0, z0, z0 / s, -y0 / s), p(x0, y0, z1, z1 / s, -y0 / s), p(x0, y1, z1, z1 / s, -y1 / s), p(x0, y1, z0, z0 / s, -y1 / s));
            quad(p(x1, y0, z1, z1 / s, -y0 / s), p(x1, y0, z0, z0 / s, -y0 / s), p(x1, y1, z0, z0 / s, -y1 / s), p(x1, y1, z1, z1 / s, -y1 / s));
            quad(p(x0, y1, z0, x0 / s, z0 / s), p(x0, y1, z1, x0 / s, z1 / s), p(x1, y1, z1, x1 / s, z1 / s), p(x1, y1, z0, x1 / s, z0 / s));
            float[][] c = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
            for (int i = 0; i < 4; i++) {
                float[] a = c[i], b = c[(i + 1) % 4];
                edge(a[0], y1, a[1], b[0], y1, b[1]);
                if (allEdges) {
                    edge(a[0], y0, a[1], b[0], y0, b[1]);
                    edge(a[0], y0, a[1], a[0], y1, a[1]);
                }
                if (seamed) seam.add(new float[]{a[0], a[1], b[0], b[1]});
            }
        }

        void cylinder(float cx, float cz, float r, float y0, float y1, int segs, boolean seamed) {
            float circ = Mth.TWO_PI * r / 3f;
            for (int i = 0; i < segs; i++) {
                float a0 = Mth.TWO_PI * i / segs, a1 = Mth.TWO_PI * (i + 1) / segs;
                float x0 = cx + Mth.cos(a0) * r, z0 = cz + Mth.sin(a0) * r, x1 = cx + Mth.cos(a1) * r, z1 = cz + Mth.sin(a1) * r;
                float u0 = circ * i / segs, u1 = circ * (i + 1) / segs;
                quad(p(x0, y0, z0, u0, -y0 / 3), p(x1, y0, z1, u1, -y0 / 3), p(x1, y1, z1, u1, -y1 / 3), p(x0, y1, z0, u0, -y1 / 3));
                quad(p(cx, y1, cz, 0.5f, 0.5f), p(x0, y1, z0, 0.5f, 0.5f), p(x1, y1, z1, 0.5f, 0.5f), p(x1, y1, z1, 0.5f, 0.5f));
                edge(x0, y0, z0, x1, y0, z1);
                edge(x0, y1, z0, x1, y1, z1);
                if (i % 4 == 0) edge(x0, y0, z0, x0, y1, z0);
                if (seamed) seam.add(new float[]{x0, z0, x1, z1});
            }
        }

        void cone(float cx, float cz, float r, float y0, float h, int segs) {
            float ay = y0 + h;
            for (int i = 0; i < segs; i++) {
                float a0 = Mth.TWO_PI * i / segs, a1 = Mth.TWO_PI * (i + 1) / segs;
                float x0 = cx + Mth.cos(a0) * r, z0 = cz + Mth.sin(a0) * r, x1 = cx + Mth.cos(a1) * r, z1 = cz + Mth.sin(a1) * r;
                quad(p(x0, y0, z0, i / 3f, 0), p(x1, y0, z1, (i + 1) / 3f, 0), p(cx, ay, cz, (i + 0.5f) / 3f, -h / 3), p(cx, ay, cz, (i + 0.5f) / 3f, -h / 3));
                edge(x0, y0, z0, x1, y0, z1);
                if (i % 4 == 0) edge(x0, y0, z0, cx, ay, cz);
            }
        }

        void crenelRing(float cx, float cz, float r, float y, int count) {
            for (int i = 0; i < count; i++) {
                float a = Mth.TWO_PI * (i + 0.5f) / count;
                float x = cx + Mth.cos(a) * (r - 0.3f), z = cz + Mth.sin(a) * (r - 0.3f);
                box(x - 0.35f, y, z - 0.35f, x + 0.35f, y + 0.9f, z + 0.35f, false, false);
            }
        }

        void crenelLine(float x0, float z0, float x1, float z1, float y, float thick) {
            float len = Mth.sqrt((x1 - x0) * (x1 - x0) + (z1 - z0) * (z1 - z0));
            int n = Math.max(1, Math.round(len / 1.6f));
            for (int i = 0; i < n; i++) {
                float u = (i + 0.5f) / n;
                float x = Mth.lerp(u, x0, x1), z = Mth.lerp(u, z0, z1);
                float hx = Math.abs(x1 - x0) > Math.abs(z1 - z0) ? 0.4f : thick / 2, hz = Math.abs(x1 - x0) > Math.abs(z1 - z0) ? thick / 2 : 0.4f;
                box(x - hx, y, z - hz, x + hx, y + 0.9f, z + hz, false, false);
            }
        }

        void window(float x, float y, float z, float w, float h, boolean alongX, float out) {
            if (alongX) {
                windows.add(new float[]{x - w / 2, y - h / 2, z + out, x + w / 2, y - h / 2, z + out, x + w / 2, y + h / 2, z + out, x - w / 2, y + h / 2, z + out});
            } else {
                windows.add(new float[]{x + out, y - h / 2, z - w / 2, x + out, y - h / 2, z + w / 2, x + out, y + h / 2, z + w / 2, x + out, y + h / 2, z - w / 2});
            }
        }

        void towerSlits(float cx, float cz, float r, float y, int count, float phase) {
            for (int i = 0; i < count; i++) {
                float a = phase + Mth.TWO_PI * i / count;
                float dx = Mth.cos(a), dz = Mth.sin(a);
                float x = cx + dx * (r + 0.04f), z = cz + dz * (r + 0.04f);
                float tx = -dz * 0.14f, tz = dx * 0.14f;
                windows.add(new float[]{x - tx, y - 0.7f, z - tz, x + tx, y - 0.7f, z + tz, x + tx, y + 0.7f, z + tz, x - tx, y + 0.7f, z - tz});
            }
        }

        private static float[] p(float x, float y, float z, float u, float v) {
            return new float[]{x, y, z, u, v};
        }
    }

    private static List<Part> parts;
    private static final float SPIRE_TOP = 34f;

    private static List<Part> parts() {
        if (parts != null) return parts;
        List<Part> out = new ArrayList<>();
        float h = HALF, wallH = 8f, t = 0.7f;

        Part walls = new Part(0);
        walls.box(-h, 0, -h - t, h, wallH, -h + t, true);
        walls.box(-h - t, 0, -h, -h + t, wallH, h, true);
        walls.box(h - t, 0, -h, h + t, wallH, h, true);
        walls.box(-h, 0, h - t, -2.5f, wallH, h + t, true);
        walls.box(2.5f, 0, h - t, h, wallH, h + t, true);
        walls.crenelLine(-h + 2.5f, -h, h - 2.5f, -h, wallH, t * 2);
        walls.crenelLine(-h, -h + 2.5f, -h, h - 2.5f, wallH, t * 2);
        walls.crenelLine(h, -h + 2.5f, h, h - 2.5f, wallH, t * 2);
        walls.crenelLine(-h + 2.5f, h, -5.5f, h, wallH, t * 2);
        walls.crenelLine(5.5f, h, h - 2.5f, h, wallH, t * 2);
        out.add(walls);

        Part gate = new Part(5);
        for (int s = -1; s <= 1; s += 2) {
            float x = s * 4.3f;
            gate.box(x - 1.8f, 0, h - 1.8f, x + 1.8f, 11f, h + 1.8f, true);
            gate.crenelLine(x - 1.8f, h + 1.8f, x + 1.8f, h + 1.8f, 11f, 0.7f);
            gate.window(x, 8.5f, h + 1.8f, 0.3f, 1.6f, true, 0.04f);
            gate.window(x, 4.5f, h + 1.8f, 0.3f, 1.6f, true, 0.04f);
        }
        gate.box(-2.5f, 6f, h - t, 2.5f, 9f, h + t, false);
        Vector3f prev = null;
        for (int i = 0; i <= 12; i++) {
            float a = Mth.PI * i / 12;
            float ax = -Mth.cos(a) * 2.5f, ay = 3.0f + Mth.sin(a) * 2.4f * (1 + 0.25f * (1 - Math.abs(Mth.cos(a))));
            Vector3f cur = new Vector3f(ax, ay, h + t + 0.02f);
            if (prev != null) gate.edge(prev.x, prev.y, prev.z, cur.x, cur.y, cur.z);
            prev = cur;
        }
        gate.edge(-2.5f, 0, h + t + 0.02f, -2.5f, 3.0f, h + t + 0.02f);
        gate.edge(2.5f, 0, h + t + 0.02f, 2.5f, 3.0f, h + t + 0.02f);
        out.add(gate);

        for (int i = 0; i < 4; i++) {
            float x = (i % 2 == 0 ? -1 : 1) * h, z = (i < 2 ? -1 : 1) * h;
            Part tower = new Part(9 + i * 2);
            tower.cylinder(x, z, 2.8f, 0, 13f, 16, true);
            tower.crenelRing(x, z, 2.8f, 13f, 10);
            tower.cone(x, z, 3.1f, 13.9f, 6.5f, 16);
            tower.towerSlits(x, z, 2.8f, 5.5f, 4, Mth.PI / 4);
            tower.towerSlits(x, z, 2.8f, 10f, 4, 0);
            out.add(tower);
        }

        Part keep = new Part(14);
        float kz0 = -h + 1.5f, kz1 = -5.5f;
        keep.box(-4.5f, 0, kz0, 4.5f, 16f, kz1, true);
        keep.crenelLine(-4.5f, kz1, 4.5f, kz1, 16f, 0.7f);
        keep.crenelLine(-4.5f, kz0, 4.5f, kz0, 16f, 0.7f);
        keep.crenelLine(-4.5f, kz0 + 1.5f, -4.5f, kz1 - 1.5f, 16f, 0.7f);
        keep.crenelLine(4.5f, kz0 + 1.5f, 4.5f, kz1 - 1.5f, 16f, 0.7f);
        for (int w = -1; w <= 1; w++) {
            keep.window(w * 2.6f, 4.5f, kz1, 0.9f, 2.8f, true, 0.04f);
            keep.window(w * 2.6f, 11f, kz1, 0.7f, 2.2f, true, 0.04f);
        }
        out.add(keep);

        Part keepTowers = new Part(20);
        for (int s = -1; s <= 1; s += 2) {
            float x = s * 4.5f;
            keepTowers.cylinder(x, kz1, 1.5f, 0, 20f, 12, true);
            keepTowers.cone(x, kz1, 1.75f, 20f, 5.5f, 12);
            keepTowers.towerSlits(x, kz1, 1.5f, 17f, 3, Mth.HALF_PI);
        }
        out.add(keepTowers);

        Part spire = new Part(27);
        float sz = (kz0 + kz1) / 2;
        spire.cylinder(0, sz, 2.2f, 16f, 25f, 16, false);
        spire.crenelRing(0, sz, 2.2f, 25f, 8);
        spire.cone(0, sz, 2.5f, 25.9f, SPIRE_TOP - 25.9f, 16);
        spire.towerSlits(0, sz, 2.2f, 21f, 4, Mth.PI / 4);
        out.add(spire);

        parts = out;
        return out;
    }

    public static Vector3f spireSun() {
        return new Vector3f(0, SPIRE_TOP + 1.6f, (-HALF + 1.5f - 5.5f) / 2);
    }

    public static Quaternionf facing(float yawDegrees) {
        return new Quaternionf().rotationY((float) Math.toRadians(-yawDegrees));
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, Vector3f eyeWorld, float yaw, float age, float remaining, long seed) {
        List<Part> all = parts();
        Quaternionf turn = facing(yaw);
        Vector3f eye = new Quaternionf(turn).conjugate().transform(new Vector3f(eyeWorld));
        float fade = smooth(remaining / FADE_TICKS);
        if (fade <= 0) return;
        float drift = (1 - fade) * 1.5f;

        float[] rise = new float[all.size()];
        for (int i = 0; i < all.size(); i++) {
            float e = Mth.clamp((age - all.get(i).delay) / PART_RISE, 0, 1);
            rise[i] = 1 - (1 - e) * (1 - e) * (1 - e);
        }

        pose.pushPose();
        pose.mulPose(turn);
        // 1) lines of light along every edge, glowing windows, and the seams where the parts break the ground.
        //    Drawn before the glass, so the lines behind a wall still shine through it.
        VertexConsumer geo = add(buffers, SOLID);
        for (int i = 0; i < all.size(); i++) {
            Part part = all.get(i);
            if (rise[i] <= 0) continue;
            float y = -(1 - rise[i]) * (part.top + 1) + drift;
            pose.pushPose();
            pose.translate(0, y, 0);
            Matrix4f m = pose.last().pose();
            Vector3f local = new Vector3f(eye).sub(0, y, 0);
            float edgeA = 0.55f * fade * (0.85f + 0.15f * Mth.sin(age * 0.08f + i * 1.3f));
            for (float[] e : part.edges) {
                line(geo, m, new Vector3f(e[0], e[1], e[2]), new Vector3f(e[3], e[4], e[5]), 0.07f, local, EDGE, edgeA, edgeA);
            }
            float win = 0.85f * fade * rise[i];
            for (float[] w : part.windows) {
                float flick = 0.85f + 0.15f * Mth.sin(age * 0.11f + w[0] * 3 + w[2]);
                float[] c = rgba(WINDOW, win * flick);
                v(geo, m, new Vector3f(w[0], w[1], w[2]), c, 0.5f, 0.5f);
                v(geo, m, new Vector3f(w[3], w[4], w[5]), c, 0.5f, 0.5f);
                v(geo, m, new Vector3f(w[6], w[7], w[8]), c, 0.5f, 0.5f);
                v(geo, m, new Vector3f(w[9], w[10], w[11]), c, 0.5f, 0.5f);
            }
            pose.popPose();
            float seam = Mth.sin(Math.min(1, rise[i] * 1.15f) * Mth.PI) * fade;
            if (seam > 0.02f) {
                Matrix4f gm = pose.last().pose();
                for (float[] s : part.seam) {
                    line(geo, gm, new Vector3f(s[0], 0.06f, s[1]), new Vector3f(s[2], 0.06f, s[3]), 0.18f, eye, CORE_HOT, seam, seam);
                }
            }
        }


        glass(buffers.getBuffer(SunRenderTypes.lightGlass(GLASS)), pose, all, rise, drift, age, fade);
        pose.popPose();

        VertexConsumer motes = add(buffers, MOTE);
        Random rnd = new Random(seed);
        float built = smooth(age / RISE_TICKS);
        for (int k = 0; k < 70; k++) {
            float cycle = ((age / 20f) * (0.06f + rnd.nextFloat() * 0.08f) + rnd.nextFloat()) % 1f;
            float x = (rnd.nextFloat() * 2 - 1) * HALF, z = (rnd.nextFloat() * 2 - 1) * HALF;
            Vector3f at = turn.transform(new Vector3f(x, cycle * 22f + drift * 3, z));
            billboard(motes, pose, at.x, at.y, at.z, 0.12f + 0.08f * rnd.nextFloat(), lerp(PALE, GOLD, rnd.nextFloat()),
                    0.7f * Mth.sin(cycle * Mth.PI) * fade * (0.3f + 0.7f * built), 0);
        }

        VertexConsumer bloom = add(buffers, BLOOM);
        flatRing(bloom, pose, HALF * 2.4f, GOLD, 0.1f * fade * built, 0);
        Vector3f sun = turn.transform(spireSun());
        float spireUp = rise[all.size() - 1];
        billboard(bloom, pose, sun.x, sun.y - (1 - spireUp) * 40 + drift, sun.z, 16f, GOLD, 0.18f * fade * spireUp, 0);

        // 5) the glass again, into the depth buffer only (last, so the castle's own motes and glow still show through
        //    it): clouds and water render after entities and would otherwise draw over the castle
        if (fade > 0.5f) {
            pose.pushPose();
            pose.mulPose(turn);
            glass(buffers.getBuffer(SunRenderTypes.depthOnly(GLASS)), pose, all, rise, drift, age, fade);
            pose.popPose();
        }
    }

    private static void glass(VertexConsumer glass, PoseStack pose, List<Part> all, float[] rise, float drift, float age, float fade) {
        for (int i = 0; i < all.size(); i++) {
            Part part = all.get(i);
            if (rise[i] <= 0) continue;
            float y = -(1 - rise[i]) * (part.top + 1) + drift;
            float shimmer = 0.9f + 0.1f * Mth.sin(age * 0.05f + i);
            float alpha = 0.34f * fade * shimmer;
            pose.pushPose();
            pose.translate(0, y, 0);
            PoseStack.Pose last = pose.last();
            for (float[] q : part.glass) {
                for (int k = 0; k < 4; k++) {
                    int o = k * 5;
                    float lift = Mth.clamp(q[o + 1] / Math.max(1, part.top), 0, 1);
                    glass.addVertex(last.pose(), q[o], q[o + 1], q[o + 2])
                            .setColor(GLASS_RGB[0], GLASS_RGB[1], GLASS_RGB[2], alpha * (0.75f + 0.35f * lift))
                            .setUv(q[o + 3], q[o + 4]).setLight(0xF000F0).setNormal(last, 0, 1, 0);
                }
            }
            pose.popPose();
        }

    }

    public static float spireRise(float age) {
        List<Part> all = parts();
        float e = Mth.clamp((age - all.get(all.size() - 1).delay) / PART_RISE, 0, 1);
        return 1 - (1 - e) * (1 - e) * (1 - e);
    }
}
