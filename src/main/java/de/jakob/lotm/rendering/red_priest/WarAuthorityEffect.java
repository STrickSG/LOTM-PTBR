package de.jakob.lotm.rendering.red_priest;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Authority of War: a war-drum shockwave. A crimson ring sweeps across the ground to the edge of the war zone with an
 * ember front behind it, and sparks of war rise where it passes. params: 0 = radius.
 */
public class WarAuthorityEffect extends ActiveEffect {

    public static final int DURATION = 60;
    private static final int SPARKS = 90;

    public WarAuthorityEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float radius = params != null && params[0] > 0 ? params[0] : 48f;
        Vector3f cam = StormFx.camera(getX(), getY(), getZ());
        float seed = (float) (getX() * 0.13 + getZ() * 0.29);

        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vector3f u = new Vector3f(1, 0, 0), v = new Vector3f(0, 0, 1);
        StormFx.twoPass(buffers, (blend, add) -> {
            for (int wave = 0; wave < 2; wave++) {
                float t = Mth.clamp((tick - wave * 8) / 36f, 0, 1);
                if (t <= 0 || t >= 1) continue;
                float r = radius * (1 - (1 - t) * (1 - t));
                float alpha = (1 - t) * (wave == 0 ? 1f : 0.55f);
                Vector3f c = new Vector3f(0, 0.12f, 0);
                WarFx.softRing(blend, m, c, u, v, r, 2.4f + 2f * t, WarFx.BLOOD, 0.4f * alpha, 128);
                WarFx.softRing(add, m, c, u, v, r, 0.6f, WarFx.CRIMSON, 0.75f * alpha, 128);
                WarFx.softRing(add, m, c, u, v, r - 1.2f, 0.25f, WarFx.EMBER, 0.5f * alpha, 128);
            }
            for (int i = 0; i < SPARKS; i++) {
                float h = WarFx.hash(seed + i * 1.37f);
                float dist = radius * Mth.sqrt(WarFx.hash(seed + i * 2.91f));
                float passAt = 36f * (1 - Mth.sqrt(1 - dist / radius));
                float age = tick - passAt;
                if (age < 0 || age > 22) continue;
                float k = age / 22f;
                float ang = h * Mth.TWO_PI;
                float x = Mth.cos(ang) * dist, z = Mth.sin(ang) * dist;
                float y = 0.2f + k * (2.5f + 3f * WarFx.hash(seed + i * 4.3f));
                float a = Mth.sin(k * Mth.PI);
                StormFx.glowSprite(blend, m, x, y, z, cam, 0.35f, WarFx.BLOOD, 0.35f * a);
                StormFx.glowSprite(add, m, x, y, z, cam, 0.14f, i % 3 == 0 ? WarFx.EMBER_PALE : WarFx.EMBER, 0.8f * a);
            }
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }
}
