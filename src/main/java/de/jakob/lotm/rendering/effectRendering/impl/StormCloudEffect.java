package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class StormCloudEffect extends ActiveEffect {

    public StormCloudEffect(Location location, int duration, boolean infinite) {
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
        float alpha = StormFx.smooth(0f, 30f, tick) * (1f - StormFx.smooth(maxDuration - 40f, maxDuration, tick));
        if (alpha <= 0.01f) return;
        float R = param(0, 40f), flashes = param(1, 0.55f);
        float seed = (float) (getX() * 0.13 + getZ() * 0.07);
        Vector3f cam = StormFx.camera(getX(), getY(), getZ());
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> StormFx.cloudDeck(blend, add, m, cam, 0f, R, tick, alpha, seed, flashes));
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }
}
