package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.demoness.ChaosFx;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class DestabilizeEffect extends ActiveEffect {

    public static final int DURATION = 50;
    private static final float WAVE_TICKS = 30f;

    public DestabilizeEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    private float radius() {
        float r = params != null && params.length > 0 ? params[0] : -1;
        return r > 0 ? r : 28f;
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float R = radius();
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        ChaosFx.twoPass(buffers, (blend, add) -> {
            wave(blend, add, m, tick, R);
            gyroscope(blend, add, m, tick);
        });
        buffers.endBatch(ChaosFx.ADD);
        poseStack.popPose();
    }

    private void wave(VertexConsumer blend, VertexConsumer add, Matrix4f m, float t, float R) {
        float[] c = new float[3];
        for (int ring = 0; ring < 2; ring++) {
            boolean smoke = ring == 1;
            float local = t - (smoke ? 3f : 0f);
            if (local <= 0 || local > WAVE_TICKS) continue;
            float k = local / WAVE_TICKS;
            float r = R * (1f - (1f - k) * (1f - k) * (1f - k)) + 0.5f;
            float alpha = (1f - ChaosFx.smooth(0.55f, 1f, k)) * ChaosFx.smooth(0f, 0.06f, k);
            float rock = 0.10f * Mth.sin(local * 0.45f) * (1f - k * 0.6f);
            Quaternionf tilt = new Quaternionf().rotationAxis(rock, Mth.cos(local * 0.13f), 0, Mth.sin(local * 0.13f));
            float width = (smoke ? 1.3f : 0.45f) + r * 0.025f;
            int seg = 96;
            for (int i = 0; i < seg; i++) {
                float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
                float r0 = r + Mth.sin(a0 * 5 + local * 0.6f) * 0.35f, r1 = r + Mth.sin(a1 * 5 + local * 0.6f) * 0.35f;
                Vector3f in0 = tilt.transform(new Vector3f(Mth.cos(a0) * (r0 - width), 0.15f, Mth.sin(a0) * (r0 - width)));
                Vector3f in1 = tilt.transform(new Vector3f(Mth.cos(a1) * (r1 - width), 0.15f, Mth.sin(a1) * (r1 - width)));
                Vector3f out0 = tilt.transform(new Vector3f(Mth.cos(a0) * r0, 0.15f, Mth.sin(a0) * r0));
                Vector3f out1 = tilt.transform(new Vector3f(Mth.cos(a1) * r1, 0.15f, Mth.sin(a1) * r1));
                int inner, outer0, outer1;
                if (smoke) {
                    inner = ChaosFx.argb(ChaosFx.SMOKE_R, ChaosFx.SMOKE_G, ChaosFx.SMOKE_B, 0f);
                    outer0 = outer1 = ChaosFx.argb(ChaosFx.SMOKE_R, ChaosFx.SMOKE_G, ChaosFx.SMOKE_B, 0.5f * alpha);
                    ChaosFx.quad(blend, m, in0.x, in0.y, in0.z, inner, in1.x, in1.y, in1.z, inner, out1.x, out1.y, out1.z, outer1, out0.x, out0.y, out0.z, outer0);
                } else {
                    ChaosFx.sheen(a0 / Mth.TWO_PI * 2 + local * 0.02f, c);
                    outer0 = ChaosFx.argb(c[0], c[1], c[2], 0.6f * alpha);
                    inner = ChaosFx.argb(c[0], c[1], c[2], 0f);
                    ChaosFx.sheen(a1 / Mth.TWO_PI * 2 + local * 0.02f, c);
                    outer1 = ChaosFx.argb(c[0], c[1], c[2], 0.6f * alpha);
                    ChaosFx.quad(add, m, in0.x, in0.y, in0.z, inner, in1.x, in1.y, in1.z, inner, out1.x, out1.y, out1.z, outer1, out0.x, out0.y, out0.z, outer0);
                }
            }
        }
    }

    private void gyroscope(VertexConsumer blend, VertexConsumer add, Matrix4f m, float t) {
        float appear = ChaosFx.smooth(0f, 5f, t);
        float vanish = 1f - ChaosFx.smooth(26f, 40f, t);
        float alpha = appear * vanish;
        if (alpha <= 0.01f) return;
        float[] c = new float[3];
        float fall = ChaosFx.smooth(8f, 30f, t);
        float ringR = 1.35f + fall * 0.5f;
        for (int ring = 0; ring < 3; ring++) {
            Quaternionf q = new Quaternionf()
                    .rotateY(t * 0.25f + ring * 2.1f)
                    .rotateX(fall * (1.1f + ring * 0.35f) + Mth.sin(t * 0.6f + ring) * 0.25f * fall)
                    .rotateZ(ring * Mth.PI / 3f + t * (0.1f + ring * 0.05f));
            Vector3f drift = new Vector3f(Mth.cos(ring * 2.1f), 0, Mth.sin(ring * 2.1f)).mul(fall * 0.6f);
            int seg = 48;
            float gap = fall * 0.9f;
            for (int i = 0; i < seg; i++) {
                float f0 = i / (float) seg, f1 = (i + 1) / (float) seg;
                if (f0 * Mth.TWO_PI < gap) continue;
                float a0 = f0 * Mth.TWO_PI, a1 = f1 * Mth.TWO_PI;
                Vector3f p0 = q.transform(new Vector3f(Mth.cos(a0) * ringR, 0, Mth.sin(a0) * ringR)).add(drift).add(0, 1f, 0);
                Vector3f p1 = q.transform(new Vector3f(Mth.cos(a1) * ringR, 0, Mth.sin(a1) * ringR)).add(drift).add(0, 1f, 0);
                Vector3f side = q.transform(new Vector3f(0, 0.045f, 0));
                ChaosFx.sheen(ring * 0.31f + f0 + t * 0.01f, c);
                int col0 = ChaosFx.argb(c[0], c[1], c[2], 0.75f * alpha);
                ChaosFx.sheen(ring * 0.31f + f1 + t * 0.01f, c);
                int col1 = ChaosFx.argb(c[0], c[1], c[2], 0.75f * alpha);
                ChaosFx.strip(add, m, p0, p1, side, side, col0, col1);
            }
            for (int s = 0; s < 4; s++) {
                float seed = ring * 17.3f + s * 3.7f;
                float a = ChaosFx.hash(seed) * Mth.TWO_PI;
                float drop = Math.max(0, t - 10 - s * 3) * 0.06f;
                Vector3f p = q.transform(new Vector3f(Mth.cos(a) * ringR, 0, Mth.sin(a) * ringR)).add(drift).add(0, 1f - drop * drop * 0.5f, 0);
                ChaosFx.shard(blend, add, m, p.x, p.y, p.z, 0.09f + ChaosFx.hash(seed + 1) * 0.06f, ChaosFx.tumble(seed, t * 2), ChaosFx.material(seed),
                        alpha, t * 0.4f + seed, seed);
            }
        }
    }
}
