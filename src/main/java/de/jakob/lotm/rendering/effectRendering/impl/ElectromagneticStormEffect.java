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
import org.joml.Vector3f;

public class ElectromagneticStormEffect extends ActiveEffect {

    private static final int AZIMUTHS = 14;
    private static final float[] SHELLS = {0.38f, 0.66f, 0.95f};
    private static final int STEPS = 36;

    private final Vector3f[] line = new Vector3f[STEPS + 1];
    private final float[] width = new float[STEPS + 1];
    private final int[] color = new int[STEPS + 1];
    private final Vector3f[] path = new Vector3f[11];

    public ElectromagneticStormEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    private float radius() {
        float r = params != null && params.length > 0 ? params[0] : -1;
        return r > 0 ? r : 48f;
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float R = radius();
        float grow = StormFx.smooth(0f, 25f, tick);
        float alpha = 1f - StormFx.smooth(maxDuration - 30f, maxDuration, tick);
        if (alpha <= 0.01f) return;
        Vector3f cam = StormFx.camera(getX(), getY(), getZ());
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer add = buffers.getBuffer(StormFx.ADD);
        fieldLines(add, m, cam, tick, R, grow, alpha);
        core(add, m, cam, tick, alpha);
        rim(add, m, tick, R * grow, alpha);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    private void fieldLines(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float R, float grow, float alpha) {
        for (int s = 0; s < SHELLS.length; s++) {
            float L = SHELLS[s] * R;
            float spin = t * (0.006f - s * 0.0015f);
            for (int k = 0; k < AZIMUTHS; k++) {
                float phi = k * Mth.TWO_PI / AZIMUTHS + s * 0.37f + spin;
                float cphi = Mth.cos(phi), sphi = Mth.sin(phi);
                int n = 0;
                for (int i = 0; i <= STEPS; i++) {
                    float f = i / (float) STEPS;
                    if (f > grow) break;
                    float theta = 0.12f + f * (Mth.HALF_PI - 0.12f);
                    float st = Mth.sin(theta);
                    float r = L * st * st;
                    float horiz = r * st, y = r * Mth.cos(theta) + 1f;
                    line[n] = new Vector3f(cphi * horiz, y, sphi * horiz);
                    float pulse = (float) Math.pow(Math.max(0f, Mth.sin(f * 9f - t * 0.28f + k * 0.9f + s * 2f)), 8);
                    float ends = StormFx.smooth(0f, 0.08f, f) * (1f - StormFx.smooth(0.9f, 1f, f) * 0.7f);
                    width[n] = (0.10f + 0.06f * s) + 0.12f * pulse;
                    color[n] = StormFx.argb(StormFx.FIELD, (0.10f + 0.55f * pulse) * ends * alpha);
                    n++;
                }
                StormFx.ribbon(add, m, line, n, cam, width, color);
            }
        }
    }

    private void core(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float alpha) {
        float pulse = 0.8f + 0.2f * Mth.sin(t * 0.4f);
        StormFx.glowSprite(add, m, 0, 1.2f, 0, cam, 3.2f * pulse, StormFx.FIELD, 0.35f * alpha);
        StormFx.glowSprite(add, m, 0, 1.2f, 0, cam, 1.1f, StormFx.BOLT_CORE, 0.6f * alpha);
        StormFx.glowDisc(add, m, 0, 0.1f, 0, 6f, StormFx.FIELD, 0.25f * alpha);
        float bucket = Mth.floor(t / 2f);
        float life = 1f - (t - bucket * 2f) / 2f;
        for (int k = 0; k < 4; k++) {
            float seed = bucket * 4.3f + k * 1.7f;
            float a = StormFx.hash(seed) * Mth.TWO_PI, up = StormFx.hash(seed + 1) * 1.2f;
            float len = 2.5f + StormFx.hash(seed + 2) * 3.5f;
            Vector3f from = new Vector3f(0, 1.2f, 0);
            Vector3f to = new Vector3f(Mth.cos(a) * len, 1.2f + up * len * 0.6f - 0.6f, Mth.sin(a) * len);
            to.y = Math.max(0.1f, to.y);
            StormFx.jag(from, to, 10, 0.3f + len * 0.06f, seed * 2.1f, path);
            StormFx.bolt(add, m, path, 11, cam, 0.06f, life * alpha);
        }
    }

    private void rim(VertexConsumer add, Matrix4f m, float t, float R, float alpha) {
        int seg = 96;
        float r = R * SHELLS[SHELLS.length - 1], w = 0.6f;
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            float n0 = 0.4f + 0.6f * StormFx.noise(i * 12f / seg - t * 0.08f, 0, 12), n1 = 0.4f + 0.6f * StormFx.noise((i + 1) * 12f / seg - t * 0.08f, 0, 12);
            int c0 = StormFx.argb(StormFx.FIELD, 0.22f * n0 * alpha), c1 = StormFx.argb(StormFx.FIELD, 0.22f * n1 * alpha), clear = StormFx.argb(StormFx.FIELD, 0f);
            StormFx.quad(add, m, Mth.cos(a0) * (r - w), 0.12f, Mth.sin(a0) * (r - w), clear, Mth.cos(a1) * (r - w), 0.12f, Mth.sin(a1) * (r - w), clear,
                    Mth.cos(a1) * r, 0.12f, Mth.sin(a1) * r, c1, Mth.cos(a0) * r, 0.12f, Mth.sin(a0) * r, c0);
            StormFx.quad(add, m, Mth.cos(a0) * r, 0.12f, Mth.sin(a0) * r, c0, Mth.cos(a1) * r, 0.12f, Mth.sin(a1) * r, c1,
                    Mth.cos(a1) * (r + w), 0.12f, Mth.sin(a1) * (r + w), clear, Mth.cos(a0) * (r + w), 0.12f, Mth.sin(a0) * (r + w), clear);
        }
    }
}
