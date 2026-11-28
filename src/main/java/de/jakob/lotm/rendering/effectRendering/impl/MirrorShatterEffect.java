package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.demoness.ChaosFx;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class MirrorShatterEffect extends ActiveEffect {

    public static final int DURATION = 76;
    private static final float CRACK_END = 8f;
    private static final float STORM_END = 60f;
    private static final int CRACKS = 26;
    private static final int CRACK_STEPS = 16;
    private static final int SHARDS = 150;
    private static final int RIFTS = 7;
    private static final int BANDS = 4;

    private final Vector3f[][] cracks = new Vector3f[CRACKS][CRACK_STEPS + 1];
    private final float[] crackDelay = new float[CRACKS];
    private final Vector3f[] shardDir = new Vector3f[SHARDS];
    private final Vector3f[] shardSide = new Vector3f[SHARDS];
    private final float seedBase;
    private boolean built;

    public MirrorShatterEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
        Vec3 p = location.getPosition();
        seedBase = (float) ((p.x * 0.731 + p.y * 1.37 + p.z * 0.517) % 1000);
    }

    private float radius() {
        float r = params != null && params.length > 0 ? params[0] : -1;
        return r > 0 ? r : 12f;
    }

    private float h(float s) {
        return ChaosFx.hash(seedBase + s);
    }

    private Vector3f randomDir(float s) {
        float u = h(s) * 2 - 1, a = h(s + 0.5f) * Mth.TWO_PI;
        float q = Mth.sqrt(1 - u * u);
        return new Vector3f(q * Mth.cos(a), u, q * Mth.sin(a));
    }

    private void build() {
        if (built) return;
        built = true;
        for (int k = 0; k < CRACKS; k++) {
            Vector3f p = randomDir(k * 3.1f);
            if (p.y < -0.2f) p.y = -p.y;
            p.normalize();
            Vector3f dir = new Vector3f(randomDir(k * 3.1f + 40)).cross(p).normalize();
            crackDelay[k] = h(k * 5.3f) * 4f;
            for (int i = 0; i <= CRACK_STEPS; i++) {
                cracks[k][i] = new Vector3f(p);
                float turn = (h(k * 7.7f + i) - 0.5f) * 1.1f;
                dir.rotateAxis(turn, p.x, p.y, p.z);
                p.add(new Vector3f(dir).mul(0.07f + h(k * 2.9f + i * 0.3f) * 0.05f)).normalize();
                dir.sub(new Vector3f(p).mul(dir.dot(p))).normalize();
            }
        }
        for (int s = 0; s < SHARDS; s++) {
            shardDir[s] = randomDir(100 + s * 1.9f);
            shardSide[s] = new Vector3f(randomDir(400 + s * 2.3f)).cross(shardDir[s]).normalize();
        }
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        build();
        float R = radius();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        Vector3f eye = new Vector3f((float) (cam.x - getX()), (float) (cam.y - getY()), (float) (cam.z - getZ()));

        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        ChaosFx.twoPass(buffers, (blend, add) -> {
            dome(blend, add, m, tick, R, eye);
            bands(blend, add, m, tick, R);
            rifts(blend, add, m, tick, R);
            shards(blend, add, m, tick, R);
            implosion(add, m, tick, R);
        });
        buffers.endBatch(ChaosFx.ADD);
        poseStack.popPose();
    }

    private void dome(VertexConsumer blend, VertexConsumer add, Matrix4f m, float t, float R, Vector3f eye) {
        float alpha = ChaosFx.smooth(0f, 5f, t) * (1f - ChaosFx.smooth(CRACK_END - 1f, CRACK_END + 1.5f, t));
        if (alpha <= 0.01f) return;
        int lat = 20, lon = 40;
        float[] c = new float[3];
        Vector3f[][] p = new Vector3f[lat + 1][lon + 1];
        int[][] glass = new int[lat + 1][lon + 1];
        int[][] sheen = new int[lat + 1][lon + 1];
        for (int i = 0; i <= lat; i++) {
            float phi = Mth.PI * i / lat;
            for (int j = 0; j <= lon; j++) {
                float theta = Mth.TWO_PI * j / lon;
                Vector3f n = new Vector3f(Mth.sin(phi) * Mth.cos(theta), Mth.cos(phi), Mth.sin(phi) * Mth.sin(theta));
                float tremble = 1f + ChaosFx.smooth(4f, CRACK_END, t) * 0.015f * Mth.sin(theta * 9 + phi * 7 + t * 3);
                Vector3f pos = new Vector3f(n).mul(R * tremble);
                Vector3f toEye = new Vector3f(eye).sub(pos);
                float facing = toEye.lengthSquared() < 1.0e-4f ? 1f : Math.abs(n.dot(toEye.normalize()));
                float fresnel = (1f - facing) * (1f - facing);
                p[i][j] = pos;
                glass[i][j] = ChaosFx.argb(0.74f, 0.72f, 0.88f, (0.08f + 0.4f * fresnel) * alpha);
                ChaosFx.sheen(n.y * 0.5f + theta / Mth.TWO_PI * 0.7f + t * 0.02f, c);
                sheen[i][j] = ChaosFx.argb(c[0], c[1], c[2], 0.22f * fresnel * alpha);
            }
        }
        for (int i = 0; i < lat; i++) {
            for (int j = 0; j < lon; j++) {
                Vector3f a = p[i][j], b = p[i][j + 1], d = p[i + 1][j + 1], e = p[i + 1][j];
                ChaosFx.quad(blend, m, a.x, a.y, a.z, glass[i][j], b.x, b.y, b.z, glass[i][j + 1], d.x, d.y, d.z, glass[i + 1][j + 1], e.x, e.y, e.z, glass[i + 1][j]);
                ChaosFx.quad(add, m, a.x, a.y, a.z, sheen[i][j], b.x, b.y, b.z, sheen[i][j + 1], d.x, d.y, d.z, sheen[i + 1][j + 1], e.x, e.y, e.z, sheen[i + 1][j]);
            }
        }
        if (add == null) return;
        int white = ChaosFx.argb(0.95f, 0.9f, 1f, 0.9f * alpha);
        for (int k = 0; k < CRACKS; k++) {
            float grow = ChaosFx.smooth(1f + crackDelay[k] * 0.5f, CRACK_END - 0.5f, t) * CRACK_STEPS;
            int steps = Math.min(CRACK_STEPS, (int) Math.ceil(grow));
            for (int i = 0; i < steps; i++) {
                float frac = Math.min(1f, grow - i);
                Vector3f a = new Vector3f(cracks[k][i]).mul(R * 1.004f);
                Vector3f b = new Vector3f(cracks[k][i]).lerp(cracks[k][i + 1], frac).normalize().mul(R * 1.004f);
                Vector3f along = new Vector3f(b).sub(a);
                float w = 0.07f * (R / 12f) * (1f - i / (float) CRACK_STEPS * 0.7f);
                Vector3f side = new Vector3f(along).cross(cracks[k][i]);
                if (side.lengthSquared() < 1.0e-6f) continue;
                side.normalize(w);
                ChaosFx.strip(add, m, a, b, side, side, white, white);
            }
        }
    }

    private float stormAlpha(float t) {
        return ChaosFx.smooth(CRACK_END, CRACK_END + 6f, t) * (1f - ChaosFx.smooth(STORM_END - 2f, STORM_END + 6f, t));
    }

    private float collapse(float t) {
        return 1f - ChaosFx.smooth(STORM_END, STORM_END + 10f, t);
    }

    private void bands(VertexConsumer blend, VertexConsumer add, Matrix4f m, float t, float R) {
        float alpha = stormAlpha(t);
        if (alpha <= 0.01f) return;
        float[] c = new float[3];
        for (int b = 0; b < BANDS; b++) {
            Quaternionf tilt = new Quaternionf().rotationXYZ((h(700 + b) - 0.5f) * 1.4f, h(710 + b) * Mth.TWO_PI, (h(720 + b) - 0.5f) * 1.4f);
            float r = R * (0.5f + 0.35f * h(730 + b)) * collapse(t);
            float speed = 0.12f + h(740 + b) * 0.1f;
            float start = t * speed * (b % 2 == 0 ? 1 : -1) + h(750 + b) * Mth.TWO_PI;
            float arc = Mth.PI * (1.1f + h(760 + b) * 0.5f);
            Vector3f prev = null, prevSide = null;
            int prevSmoke = 0, prevSheen = 0;
            for (int i = 0; i <= 40; i++) {
                float f = i / 40f;
                float a = start + f * arc;
                Vector3f p = new Vector3f(Mth.cos(a) * r, Mth.sin(a * 3 + t * 0.2f) * 0.4f, Mth.sin(a) * r);
                tilt.transform(p);
                Vector3f side = new Vector3f(0, 1, 0);
                tilt.transform(side);
                side.mul(0.5f + 0.4f * Mth.sin(f * Mth.PI));
                float ends = Mth.sin(f * Mth.PI);
                int smoke = ChaosFx.argb(ChaosFx.SMOKE_R, ChaosFx.SMOKE_G, ChaosFx.SMOKE_B, 0.45f * ends * alpha);
                ChaosFx.sheen(b * 0.23f + f * 0.6f + t * 0.01f, c);
                int sheen = ChaosFx.argb(c[0], c[1], c[2], 0.35f * ends * ends * alpha);
                if (prev != null) {
                    ChaosFx.strip(blend, m, prev, p, prevSide, side, prevSmoke, smoke);
                    ChaosFx.strip(add, m, prev, p, new Vector3f(prevSide).mul(0.12f), new Vector3f(side).mul(0.12f), prevSheen, sheen);
                }
                prev = p;
                prevSide = side;
                prevSmoke = smoke;
                prevSheen = sheen;
            }
        }
    }

    private void rifts(VertexConsumer blend, VertexConsumer add, Matrix4f m, float t, float R) {
        float alpha = stormAlpha(t);
        if (alpha <= 0.01f) return;
        float[] c = new float[3];
        float life = 18f;
        for (int k = 0; k < RIFTS; k++) {
            float local = t - CRACK_END + h(800 + k) * life;
            int gen = (int) Math.floor(local / life);
            float phase = (local - gen * life) / life;
            float open = Mth.sin(phase * Mth.PI);
            if (open <= 0.02f) continue;
            float s = 900 + k * 13 + gen * 1.7f;
            Vector3f center = randomDir(s).mul(R * (0.25f + 0.5f * h(s + 1)) * collapse(t));
            center.y = Math.abs(center.y) * 0.6f + 0.3f;
            Quaternionf rot = new Quaternionf().rotationXYZ((h(s + 2) - 0.5f) * 1.2f, h(s + 3) * Mth.TWO_PI, (h(s + 4) - 0.5f) * 0.8f + Mth.HALF_PI * 0.9f);
            float length = (1.6f + h(s + 5) * 2.2f) * (R / 12f);
            int segs = 12;
            Vector3f[] top = new Vector3f[segs + 1], bottom = new Vector3f[segs + 1];
            for (int i = 0; i <= segs; i++) {
                float f = i / (float) segs;
                float x = (f - 0.5f) * length;
                float jag = (h(s + 10 + i) - 0.5f) * 0.3f * (R / 12f);
                float w = 0.32f * (R / 12f) * Mth.sin(f * Mth.PI) * open * (0.7f + 0.6f * h(s + 30 + i));
                top[i] = rot.transform(new Vector3f(x, jag + w, 0)).add(center);
                bottom[i] = rot.transform(new Vector3f(x, jag - w * 0.8f, 0)).add(center);
            }
            int black = ChaosFx.argb(0, 0, 0, 0.95f * alpha);
            for (int i = 0; i < segs; i++) {
                ChaosFx.quad(blend, m, top[i].x, top[i].y, top[i].z, black, top[i + 1].x, top[i + 1].y, top[i + 1].z, black,
                        bottom[i + 1].x, bottom[i + 1].y, bottom[i + 1].z, black, bottom[i].x, bottom[i].y, bottom[i].z, black);
                ChaosFx.sheen(h(s + 50) + i / (float) segs * 0.5f + t * 0.03f, c);
                int edge = ChaosFx.argb(c[0], c[1], c[2], 0.7f * open * alpha);
                Vector3f lift = rot.transform(new Vector3f(0, 0.035f, 0));
                ChaosFx.strip(add, m, top[i], top[i + 1], lift, lift, edge, edge);
                ChaosFx.strip(add, m, bottom[i], bottom[i + 1], lift, lift, edge, edge);
            }
        }
    }

    private void shards(VertexConsumer blend, VertexConsumer add, Matrix4f m, float t, float R) {
        if (t < CRACK_END) return;
        float u = t - CRACK_END;
        float collapse = collapse(t);
        float fade = 1f - ChaosFx.smooth(STORM_END + 4f, STORM_END + 12f, t);
        if (fade <= 0.01f) return;
        for (int s = 0; s < SHARDS; s++) {
            float seed = seedBase + 1000 + s * 2.13f;
            float settle = 1f - (float) Math.pow(1f - Mth.clamp(u / 16f, 0f, 1f), 3);
            float orbitR = R * (0.25f + 0.65f * h(1100 + s)) ;
            float r = Mth.lerp(settle, R, orbitR) * collapse;
            float w = (0.05f + h(1200 + s) * 0.09f) * (h(1300 + s) < 0.5f ? 1 : -1);
            float theta = w * u + 0.0012f * u * u * Math.signum(w) + (1f - collapse) * 6f * Math.signum(w);
            Vector3f d = shardDir[s], e = shardSide[s];
            Vector3f p = new Vector3f(d).mul(Mth.cos(theta)).add(new Vector3f(e).cross(d).mul(Mth.sin(theta))).mul(r);
            p.y += Mth.sin(u * 0.2f + s) * 0.3f;
            float size = (0.28f + h(1400 + s) * 0.55f) * (R / 12f) * (0.4f + 0.6f * collapse);
            float burst = ChaosFx.smooth(CRACK_END - 1f, CRACK_END + 1f, t);
            float roll = h(1500 + s);
            int material = roll < 0.74f ? 0 : roll < 0.9f ? 2 : ChaosFx.material(seed);
            ChaosFx.shard(blend, add, m, p.x, p.y, p.z, size, ChaosFx.tumble(seed, u * 2.5f), material, 0.95f * burst * fade,
                    t * 0.35f + s * 1.3f, seed);
        }
    }

    private void implosion(VertexConsumer add, Matrix4f m, float t, float R) {
        if (add == null || t < STORM_END) return;
        float k = Mth.clamp((t - STORM_END) / 14f, 0f, 1f);
        float alpha = 1f - k;
        if (alpha <= 0.01f) return;
        float[] c = new float[3];
        float r = R * 1.3f * (1f - (1f - k) * (1f - k));
        int seg = 64;
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            ChaosFx.sheen(i / (float) seg + t * 0.02f, c);
            int col = ChaosFx.argb(c[0], c[1], c[2], 0.6f * alpha);
            int clear = ChaosFx.argb(c[0], c[1], c[2], 0f);
            float w = 0.6f + 1.5f * k;
            ChaosFx.quad(add, m,
                    Mth.cos(a0) * (r - w), 0, Mth.sin(a0) * (r - w), clear,
                    Mth.cos(a1) * (r - w), 0, Mth.sin(a1) * (r - w), clear,
                    Mth.cos(a1) * r, 0, Mth.sin(a1) * r, col,
                    Mth.cos(a0) * r, 0, Mth.sin(a0) * r, col);
        }
        float glow = (1f - ChaosFx.smooth(0f, 0.35f, k)) * 0.8f;
        float g = 0.6f + 1.4f * k;
        int bright = ChaosFx.argb(0.9f, 0.8f, 1f, glow);
        int none = ChaosFx.argb(0.5f, 0.3f, 0.8f, 0f);
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            ChaosFx.quad(add, m, 0, 0, 0, bright, 0, 0, 0, bright, Mth.cos(a1) * g, Mth.sin(a1) * g, 0, none, Mth.cos(a0) * g, Mth.sin(a0) * g, 0, none);
            ChaosFx.quad(add, m, 0, 0, 0, bright, 0, 0, 0, bright, 0, Mth.sin(a1) * g, Mth.cos(a1) * g, none, 0, Mth.sin(a0) * g, Mth.cos(a0) * g, none);
        }
    }
}
