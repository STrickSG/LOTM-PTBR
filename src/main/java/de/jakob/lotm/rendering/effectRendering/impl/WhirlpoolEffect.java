package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class WhirlpoolEffect extends ActiveEffect {

    private static final int ARMS = 5;

    public WhirlpoolEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    private float radius() {
        float r = params != null && params.length > 0 ? params[0] : -1;
        return r > 0 ? r : 13f;
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float R = radius();
        float alpha = StormFx.smooth(0f, 20f, tick) * (1f - StormFx.smooth(maxDuration - 30f, maxDuration, tick));
        if (alpha <= 0.01f) return;
        float grow = 0.35f + 0.65f * StormFx.smooth(0f, 30f, tick);
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> {
            if (blend != null) {
                rings(blend, m, tick, R * grow, alpha);
                eye(blend, m, tick, R * grow, alpha);
                arms(blend, m, tick, R * grow, alpha, false);
            } else {
                arms(add, m, tick, R * grow, alpha, true);
            }
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    private static float swirl(float r, float R, float t) {
        return t * (0.06f + 0.5f / (1f + r * 0.6f)) + (float) Math.log(1f + r) * -2.4f;
    }

    private void rings(VertexConsumer c, Matrix4f m, float t, float R, float alpha) {
        int rings = 14, seg = 56;
        for (int ri = 0; ri < rings; ri++) {
            float f0 = ri / (float) rings, f1 = (ri + 1) / (float) rings;
            float r0 = 1.2f + f0 * (R - 1.2f), r1 = 1.2f + f1 * (R - 1.2f);
            for (int i = 0; i < seg; i++) {
                float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
                int c00 = ringColor(a0, r0, f0, R, t, alpha), c01 = ringColor(a1, r0, f0, R, t, alpha);
                int c11 = ringColor(a1, r1, f1, R, t, alpha), c10 = ringColor(a0, r1, f1, R, t, alpha);
                float y0 = 0.02f + f0 * 0.02f, y1 = 0.02f + f1 * 0.02f;
                StormFx.quad(c, m, Mth.cos(a0) * r0, y0, Mth.sin(a0) * r0, c00, Mth.cos(a1) * r0, y0, Mth.sin(a1) * r0, c01,
                        Mth.cos(a1) * r1, y1, Mth.sin(a1) * r1, c11, Mth.cos(a0) * r1, y1, Mth.sin(a0) * r1, c10);
            }
        }
    }

    private static int ringColor(float a, float r, float f, float R, float t, float alpha) {
        float u = (a + swirl(r, R, t)) * 4f / Mth.TWO_PI;
        float n = StormFx.noise(u, f * 5f, 4);
        float depth = 1f - f;
        float edge = 1f - StormFx.smooth(0.75f, 1f, f);
        return StormFx.argb(StormFx.WATER[0] * (0.6f - depth * 0.35f), StormFx.WATER[1] * (0.6f - depth * 0.3f),
                StormFx.WATER[2] * (0.65f - depth * 0.25f), alpha * edge * (0.18f + 0.25f * depth + 0.12f * n));
    }

    private void eye(VertexConsumer c, Matrix4f m, float t, float R, float alpha) {
        int seg = 40;
        float eyeR = Math.max(1.4f, R * 0.12f);
        int mid = StormFx.argb(0.01f, 0.04f, 0.07f, 0.9f * alpha);
        int rim = StormFx.argb(0.03f, 0.10f, 0.16f, 0.55f * alpha);
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            StormFx.quad(c, m, 0, 0.045f, 0, mid, 0, 0.045f, 0, mid,
                    Mth.cos(a1) * eyeR, 0.045f, Mth.sin(a1) * eyeR, rim, Mth.cos(a0) * eyeR, 0.045f, Mth.sin(a0) * eyeR, rim);
            float w0 = 0.35f + 0.25f * StormFx.noise(i * 8f / seg - t * 0.4f, 0, 8), w1 = 0.35f + 0.25f * StormFx.noise((i + 1) * 8f / seg - t * 0.4f, 0, 8);
            int foam0 = StormFx.argb(StormFx.FOAM, 0.55f * alpha), clear = StormFx.argb(StormFx.FOAM, 0f);
            StormFx.quad(c, m, Mth.cos(a0) * eyeR, 0.03f, Mth.sin(a0) * eyeR, foam0, Mth.cos(a1) * eyeR, 0.03f, Mth.sin(a1) * eyeR, foam0,
                    Mth.cos(a1) * (eyeR + w1), 0.03f, Mth.sin(a1) * (eyeR + w1), clear, Mth.cos(a0) * (eyeR + w0), 0.03f, Mth.sin(a0) * (eyeR + w0), clear);
        }
    }

    private void arms(VertexConsumer c, Matrix4f m, float t, float R, float alpha, boolean sheen) {
        int steps = 40;
        float eyeR = Math.max(1.4f, R * 0.12f);
        for (int arm = 0; arm < ARMS; arm++) {
            float base = arm * Mth.TWO_PI / ARMS;
            float px = 0, pz = 0, pw = 0;
            int pc = 0;
            for (int s = 0; s <= steps; s++) {
                float f = s / (float) steps;
                float r = eyeR + f * (R - eyeR);
                float a = base + swirl(r, R, t) + f * 0.4f;
                float width = (0.25f + f * 1.6f) * (0.7f + 0.3f * StormFx.noise(f * 6f - t * 0.1f, arm * 3.3f, 0));
                float x = Mth.cos(a) * r, z = Mth.sin(a) * r;
                float fade = StormFx.smooth(0f, 0.08f, f) * (1f - StormFx.smooth(0.7f, 1f, f));
                int col = sheen ? StormFx.argb(StormFx.FOAM, 0.12f * fade * alpha) : StormFx.argb(StormFx.FOAM, 0.42f * fade * alpha);
                if (s > 0) {
                    float ox = Mth.cos(a), oz = Mth.sin(a);
                    float pox = px / Math.max(1e-3f, Mth.sqrt(px * px + pz * pz)), poz = pz / Math.max(1e-3f, Mth.sqrt(px * px + pz * pz));
                    float w = sheen ? width * 0.3f : width, ww = sheen ? pw * 0.3f : pw;
                    int clear = StormFx.argb(StormFx.FOAM, 0f);
                    StormFx.quad(c, m, px - pox * ww, 0.06f, pz - poz * ww, clear, x - ox * w, 0.06f, z - oz * w, clear,
                            x, 0.06f, z, col, px, 0.06f, pz, pc);
                    StormFx.quad(c, m, px, 0.06f, pz, pc, x, 0.06f, z, col,
                            x + ox * w, 0.06f, z + oz * w, clear, px + pox * ww, 0.06f, pz + poz * ww, clear);
                }
                px = x;
                pz = z;
                pw = width;
                pc = col;
            }
        }
    }
}
