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

/** params: 0 = mode (0 = Reborn, 1 = Imbue). */
public class TwilightFlareEffect extends ActiveEffect {

    public TwilightFlareEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean imbue = params != null && params[0] >= 0.5f;
        float t = Mth.clamp(tick / Math.max(1, maxDuration), 0f, 1f);
        Vector3f cam = StormFx.camera(getX(), getY(), getZ());
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> {
            if (imbue) {
                float a = StormFx.smooth(0f, 0.15f, t) * (1f - StormFx.smooth(0.4f, 1f, t));
                StormFx.glowSprite(blend, m, 0, 0, 0, cam, 0.9f + 0.4f * t, DawnFx.TWILIGHT, 0.35f * a);
                StormFx.glowSprite(add, m, 0, 0, 0, cam, 0.35f, DawnFx.TWILIGHT_GOLD, 0.6f * a);
                return;
            }
            float swell = StormFx.smooth(0f, 0.3f, t);
            float sink = StormFx.smooth(0.3f, 0.85f, t);
            float a = swell * (1f - StormFx.smooth(0.7f, 1f, t));
            float y = 1.0f - 1.6f * sink;
            StormFx.glowSprite(blend, m, 0, y, 0, cam, 2.6f * (0.6f + 0.4f * swell), DawnFx.TWILIGHT, 0.32f * a);
            StormFx.glowSprite(blend, m, 0, y, 0, cam, 1.3f, DawnFx.TWILIGHT_GOLD, 0.45f * a);
            StormFx.glowSprite(add, m, 0, y, 0, cam, 0.6f, DawnFx.DAWN_PALE, 0.45f * a);
            float ring = StormFx.smooth(0.25f, 1f, t);
            DawnFx.groundRing(blend, m, 0.05f, 0.5f + 5f * ring, 0.8f, DawnFx.TWILIGHT_DEEP, 0.3f * (1f - ring), 64);
            for (int i = 0; i < 18; i++) {
                float h = StormFx.hash(i * 2.17f), ang = h * Mth.TWO_PI;
                float r = 0.4f + 2.2f * ring * StormFx.hash(i * 5.3f);
                StormFx.glowSprite(blend, m, Mth.cos(ang) * r, 0.2f + 2.2f * t * StormFx.hash(i * 7.1f), Mth.sin(ang) * r, cam, 0.25f, DawnFx.ASH, 0.5f * a);
            }
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }
}
