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

public class AquaticMorphEffect extends ActiveEffect {

    public static final int DURATION = 40;
    private static final int BANDS = 4;
    private static final int STEPS = 28;
    private static final float RISE = 18f;

    public AquaticMorphEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    private float param(int i, float fallback) {
        float v = params != null && params.length > i ? params[i] : -1;
        return v > 0 ? v : fallback;
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float R = param(0, 4f), H = param(1, 5f);
        Vector3f cam = StormFx.camera(getX(), getY(), getZ());
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> {
            bands(blend != null ? blend : add, blend == null, m, cam, tick, R, H);
            if (blend != null) ring(blend, m, tick, R);
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    private void bands(VertexConsumer c, boolean sheen, Matrix4f m, Vector3f cam, float t, float R, float H) {
        float head = StormFx.smooth(0f, RISE, t);
        float fade = 1f - StormFx.smooth(RISE + 2f, DURATION - 6f, t);
        if (fade <= 0.01f) return;
        Vector3f[] p = new Vector3f[STEPS + 1];
        float[] w = new float[STEPS + 1];
        int[] col = new int[STEPS + 1];
        for (int b = 0; b < BANDS; b++) {
            int n = 0;
            for (int s = 0; s <= STEPS; s++) {
                float f = s / (float) STEPS;
                if (f > head) break;
                float r = R * (1.15f - 0.35f * f) * (1f - 0.15f * StormFx.smooth(RISE - 4f, RISE + 6f, t));
                float a = b * Mth.TWO_PI / BANDS + f * 5.5f + t * 0.12f;
                p[n] = new Vector3f(Mth.cos(a) * r, f * H * 1.1f, Mth.sin(a) * r);
                float tip = 1f - StormFx.smooth(head - 0.12f, head, f);
                w[n] = (sheen ? 0.25f : 0.9f) * R * 0.35f * (0.4f + 0.6f * tip);
                col[n] = sheen ? StormFx.argb(StormFx.FOAM, 0.18f * fade * (0.5f + 0.5f * tip))
                        : StormFx.argb(StormFx.WATER[0] + 0.1f, StormFx.WATER[1] + 0.12f, StormFx.WATER[2] + 0.1f, 0.5f * fade);
                n++;
            }
            StormFx.ribbon(c, m, p, n, cam, w, col);
        }
    }

    private void ring(VertexConsumer c, Matrix4f m, float t, float R) {
        float local = t - RISE;
        if (local <= 0) return;
        float k = Mth.clamp(local / (DURATION - RISE), 0f, 1f);
        float r = R * (1f + 2.2f * (1f - (1f - k) * (1f - k)));
        float alpha = (1f - k) * 0.5f;
        float w = 0.6f + R * 0.25f;
        int seg = 48;
        int in = StormFx.argb(StormFx.FOAM, 0f), mid = StormFx.argb(StormFx.FOAM, alpha), out = StormFx.argb(StormFx.WATER, 0f);
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            StormFx.quad(c, m, Mth.cos(a0) * (r - w), 0.1f, Mth.sin(a0) * (r - w), in, Mth.cos(a1) * (r - w), 0.1f, Mth.sin(a1) * (r - w), in,
                    Mth.cos(a1) * r, 0.15f, Mth.sin(a1) * r, mid, Mth.cos(a0) * r, 0.15f, Mth.sin(a0) * r, mid);
            StormFx.quad(c, m, Mth.cos(a0) * r, 0.15f, Mth.sin(a0) * r, mid, Mth.cos(a1) * r, 0.15f, Mth.sin(a1) * r, mid,
                    Mth.cos(a1) * (r + w * 0.5f), 0.1f, Mth.sin(a1) * (r + w * 0.5f), out, Mth.cos(a0) * (r + w * 0.5f), 0.1f, Mth.sin(a0) * (r + w * 0.5f), out);
        }
    }
}
