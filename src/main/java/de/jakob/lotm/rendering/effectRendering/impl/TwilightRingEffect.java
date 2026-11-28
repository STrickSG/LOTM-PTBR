package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.twilight.DawnFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Sent every second; each breath lasts 30 ticks so they overlap into a steady glow. params: 0 = radius. */
public class TwilightRingEffect extends ActiveEffect {

    private static final int ASH = 26;

    public TwilightRingEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float R = params != null && params[0] > 0 ? params[0] : 50f;
        float t = Mth.clamp(tick / Math.max(1, maxDuration), 0f, 1f);
        float a = Mth.sin(t * Mth.PI) * 0.7f;
        if (a <= 0.01f) return;
        Vector3f cam = StormFx.camera(getX(), getY(), getZ());
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        float seed = (float) (getX() * 0.37 + getZ() * 0.11);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> {
            DawnFx.curtain(blend, m, R, -0.5f, 4.5f, DawnFx.TWILIGHT_DEEP, 0.16f * a, 160);
            DawnFx.groundRing(blend, m, 0.1f, R, 1.6f, DawnFx.TWILIGHT, 0.22f * a, 160);
            DawnFx.groundRing(add, m, 0.12f, R, 0.3f, DawnFx.TWILIGHT_GOLD, 0.30f * a, 160);
            for (int i = 0; i < ASH; i++) {
                float h = StormFx.hash(seed + i * 1.91f);
                float ang = h * Mth.TWO_PI;
                float rise = t * (1.5f + 2.5f * StormFx.hash(seed + i * 3.7f));
                float x = Mth.cos(ang) * R, z = Mth.sin(ang) * R;
                StormFx.glowSprite(blend, m, x, 0.3f + rise, z, cam, 0.35f, DawnFx.ASH, 0.5f * a);
                StormFx.glowSprite(add, m, x, 0.3f + rise * 1.2f, z, cam, 0.12f, DawnFx.TWILIGHT, 0.6f * a);
            }
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }
}
