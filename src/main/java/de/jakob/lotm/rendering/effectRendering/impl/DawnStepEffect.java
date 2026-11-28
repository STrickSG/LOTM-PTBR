package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.rendering.twilight.DawnFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** params: start xyz, end xyz, 6 = mode (0 = dissolve from start into end, 1 = re-form at start). */
public class DawnStepEffect extends ActiveEffect {

    private static final int MOTES = 14;

    public DawnStepEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean emerge = params != null && params.length > 6 && params[6] >= 0.5f;
        float t = Mth.clamp(tick / Math.max(1, maxDuration), 0f, 1f);
        float sx = params[EffectParams.START_X], sy = params[EffectParams.START_Y], sz = params[EffectParams.START_Z];
        float ex = params[EffectParams.END_X], ey = params[EffectParams.END_Y], ez = params[EffectParams.END_Z];
        if (emerge) {
            ex = sx;
            ey = sy;
            ez = sz;
        }
        Vector3f cam = StormFx.camera(sx, sy, sz);
        poseStack.pushPose();
        poseStack.translate(sx, sy, sz);
        Matrix4f m = poseStack.last().pose();
        Vector3f end = new Vector3f(ex - sx, ey - sy, ez - sz);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> {
            if (emerge) gather(blend, add, m, cam, t);
            else dissolve(blend, add, m, cam, t, end);
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    private static void column(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, float strength) {
        if (strength <= 0.01f) return;
        for (int k = 0; k < 4; k++) {
            float y = 0.25f + k * 0.5f;
            StormFx.glowSprite(blend, m, 0, y, 0, cam, 0.75f * (0.6f + 0.4f * strength), DawnFx.DAWN, 0.22f * strength);
        }
        DawnFx.streak(add, m, 0, 0, 0, cam, 2.0f, 0.5f * strength, DawnFx.DAWN_PALE, 0.5f * strength);
    }

    private static void dissolve(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, float t, Vector3f end) {
        column(blend, add, m, cam, 1f - StormFx.smooth(0.05f, 0.45f, t));
        float dist = end.length();
        for (int i = 0; i < MOTES; i++) {
            float h1 = StormFx.hash(i * 1.7f), h2 = StormFx.hash(i * 3.3f + 1f), h3 = StormFx.hash(i * 5.1f + 2f);
            float delay = 0.05f + 0.25f * h1;
            float p = Mth.clamp((t - delay) / 0.6f, 0f, 1f);
            if (p <= 0f || p >= 1f) continue;
            float e = p * p * (3 - 2 * p);
            float bx = (h2 - 0.5f) * 0.6f, by = 0.2f + h3 * 1.6f, bz = (h1 - 0.5f) * 0.6f;
            float arc = Mth.sin(e * Mth.PI) * (0.6f + 0.15f * dist);
            float x = Mth.lerp(e, bx, end.x), y = Mth.lerp(e, by, end.y + 0.5f) + arc, z = Mth.lerp(e, bz, end.z);
            float a = Mth.sin(p * Mth.PI);
            DawnFx.mote(add, m, x, y, z, cam, 0.16f, DawnFx.DAWN_CORE, 0.8f * a);
            DawnFx.mote(blend, m, x, y, z, cam, 0.45f, DawnFx.DAWN, 0.25f * a);
        }
        float arrive = StormFx.smooth(0.55f, 0.75f, t) * (1f - StormFx.smooth(0.8f, 1f, t));
        StormFx.glowSprite(blend, m, end.x, end.y + 0.5f, end.z, cam, 1.4f, DawnFx.DAWN, 0.3f * arrive);
        StormFx.glowSprite(add, m, end.x, end.y + 0.5f, end.z, cam, 0.5f, DawnFx.DAWN_CORE, 0.6f * arrive);
    }

    private static void gather(VertexConsumer blend, VertexConsumer add, Matrix4f m, Vector3f cam, float t) {
        float build = StormFx.smooth(0.2f, 0.7f, t) * (1f - StormFx.smooth(0.75f, 1f, t));
        column(blend, add, m, cam, build);
        for (int i = 0; i < MOTES; i++) {
            float h1 = StormFx.hash(i * 2.3f), h2 = StormFx.hash(i * 4.7f + 1f);
            float p = Mth.clamp((t - 0.25f * h1) / 0.55f, 0f, 1f);
            if (p <= 0f || p >= 1f) continue;
            float e = p * p;
            float ang = h2 * Mth.TWO_PI + p * 1.5f;
            float r = 1.6f * (1f - e);
            float y = 0.2f + 1.6f * StormFx.hash(i * 7.9f);
            float a = Mth.sin(p * Mth.PI);
            DawnFx.mote(add, m, Mth.cos(ang) * r, y, Mth.sin(ang) * r, cam, 0.15f, DawnFx.DAWN_CORE, 0.8f * a);
        }
    }
}
