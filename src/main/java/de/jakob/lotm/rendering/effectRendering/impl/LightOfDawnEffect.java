package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.twilight.DawnFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** params: 0 = radius. */
public class LightOfDawnEffect extends ActiveEffect {

    private static final int MOTES = 90;
    private static final float SUN_HEIGHT = 16f;

    public LightOfDawnEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    private float param(int i, float fallback) {
        float v = params != null && params.length > i ? params[i] : -1;
        return v >= 0 ? v : fallback;
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float R = param(0, 45f);
        float out = 1f - StormFx.smooth(maxDuration - 40f, maxDuration, tick);
        if (out <= 0.01f) return;
        Vector3f cam = StormFx.camera(getX(), getY(), getZ());
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> draw(blend, add, m, cam, tick, R, out));
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    private void draw(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, float t, float R, float out) {
        float rise = StormFx.smooth(0f, 30f, t);
        float sunY = 2f + (SUN_HEIGHT - 2f) * rise;
        float pulse = 0.92f + 0.08f * Mth.sin(t * 0.07f);
        StormFx.glowSprite(blend, m, 0, sunY, 0, cam, 9f * pulse, DawnFx.DAWN, 0.20f * out);
        StormFx.glowSprite(blend, m, 0, sunY, 0, cam, 4f, DawnFx.DAWN_PALE, 0.35f * out);
        StormFx.glowSprite(add, m, 0, sunY, 0, cam, 1.6f, DawnFx.DAWN_CORE, 0.55f * out);

        float wave = StormFx.smooth(0f, 26f, t);
        if (wave < 1f) {
            float fade = 1f - wave;
            DawnFx.groundRing(blend, m, 0.15f, R * wave, 2.5f + 3f * wave, DawnFx.DAWN, 0.35f * fade, 96);
            DawnFx.groundRing(add, m, 0.18f, R * wave, 0.5f, DawnFx.DAWN_PALE, 0.5f * fade, 96);
            DawnFx.curtain(blend, m, R * wave, 0f, 3f + 4f * fade, DawnFx.DAWN, 0.18f * fade, 96);
        }

        float hold = StormFx.smooth(18f, 34f, t) * out;
        float breathe = 0.85f + 0.15f * Mth.sin(t * 0.05f);
        DawnFx.curtain(blend, m, R, -0.5f, 5f, DawnFx.DAWN, 0.10f * hold * breathe, 128);
        DawnFx.groundRing(add, m, 0.1f, R, 0.35f, DawnFx.DAWN_PALE, 0.22f * hold, 128);

        float motes = StormFx.smooth(8f, 40f, t) * out;
        if (motes <= 0.01f) return;
        for (int i = 0; i < MOTES; i++) {
            float h1 = StormFx.hash(i * 1.37f), h2 = StormFx.hash(i * 2.71f + 0.5f), h3 = StormFx.hash(i * 4.13f + 0.2f);
            float r = R * Mth.sqrt(h1) * 0.97f;
            float ang = h2 * Mth.TWO_PI + t * 0.002f * (h3 - 0.5f);
            float fall = (h3 + t * (0.0035f + 0.003f * h1)) % 1f;
            float y = 14f * (1f - fall);
            float life = Mth.sin(fall * Mth.PI);
            float x = Mth.cos(ang) * r + Mth.sin(t * 0.03f + i) * 0.6f;
            float z = Mth.sin(ang) * r + Mth.cos(t * 0.027f + i * 1.3f) * 0.6f;
            DawnFx.streak(add, m, x, y, z, cam, 0.9f, 0.07f, DawnFx.DAWN_PALE, 0.55f * life * motes);
            DawnFx.mote(add, m, x, y, z, cam, 0.22f, DawnFx.DAWN, 0.35f * life * motes);
        }
    }
}
