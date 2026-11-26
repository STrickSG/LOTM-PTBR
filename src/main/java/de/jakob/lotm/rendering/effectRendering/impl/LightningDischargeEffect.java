package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class LightningDischargeEffect extends ActiveEffect {

    public static final int DURATION = 12;
    private final Vector3f[] path = new Vector3f[11];

    public LightningDischargeEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
        OceanOfLightningEffect.drain(location.getPosition());
    }

    private float height() {
        float h = params != null && params.length > 0 ? params[0] : -1;
        return h > 0 ? h : 1.8f;
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float h = height();
        float fade = 1f - StormFx.smooth(4f, DURATION, tick);
        if (fade <= 0.01f) return;
        Vector3f cam = StormFx.camera(getX(), getY(), getZ());
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        var add = buffers.getBuffer(StormFx.ADD);
        float bucket = Mth.floor(tick / 2f);
        float flicker = 0.6f + 0.4f * StormFx.hash(bucket * 3.7f + (float) getX());
        float width = Math.max(0.4f, h * 0.28f);
        for (int k = 0; k < 4; k++) {
            float seed = bucket * 5.3f + k * 2.9f + (float) getZ();
            float a = StormFx.hash(seed) * Mth.TWO_PI;
            float top = h * (0.55f + 0.45f * StormFx.hash(seed + 1)) * StormFx.smooth(0f, 3f, tick + 1);
            Vector3f from = new Vector3f(Mth.cos(a) * width * 1.6f, 0.05f, Mth.sin(a) * width * 1.6f);
            Vector3f to = new Vector3f(Mth.cos(a + 1.2f) * width * 0.6f, top, Mth.sin(a + 1.2f) * width * 0.6f);
            StormFx.jag(from, to, 10, 0.18f + h * 0.05f, seed * 1.7f, path);
            StormFx.bolt(add, m, path, 11, cam, 0.045f, fade * flicker);
        }
        StormFx.glowDisc(add, m, 0, 0.08f, 0, width * 2.6f, StormFx.BOLT_GLOW, 0.45f * fade);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }
}
