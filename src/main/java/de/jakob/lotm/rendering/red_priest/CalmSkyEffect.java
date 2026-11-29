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
 * Calm the Weather: the sky clears outward from the Red Priest. A pale halo spreads at cloud height and a few soft
 * shafts of daylight fall around the caster before fading. params: 0 = radius.
 */
public class CalmSkyEffect extends ActiveEffect {

    public static final int DURATION = 90;
    private static final int SHAFTS = 7;

    public CalmSkyEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float radius = params != null && params[0] > 0 ? params[0] : 128f;
        float seed = (float) (getX() * 0.21 + getZ() * 0.47);
        float life = Mth.clamp(tick / DURATION, 0, 1);

        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vector3f u = new Vector3f(1, 0, 0), v = new Vector3f(0, 0, 1);
        StormFx.twoPass(buffers, (blend, add) -> {
            float spread = 1 - (1 - life) * (1 - life);
            float alpha = Mth.sin(Mth.clamp(life * 1.15f, 0, 1) * Mth.PI);
            Vector3f sky = new Vector3f(0, 28, 0);
            WarFx.softRing(blend, m, sky, u, v, radius * spread, radius * 0.25f, WarFx.SKY, 0.16f * alpha, 128);
            WarFx.softRing(add, m, sky, u, v, radius * spread, radius * 0.06f, WarFx.DAWN_GOLD, 0.22f * alpha, 128);

            for (int i = 0; i < SHAFTS; i++) {
                float h = WarFx.hash(seed + i * 2.7f);
                float start = 6 + 30 * h;
                float k = Mth.clamp((tick - start) / 45f, 0, 1);
                float a = Mth.sin(k * Mth.PI) * 0.35f;
                if (a <= 0.01f) continue;
                float ang = h * Mth.TWO_PI + i;
                float dist = 3 + 9 * WarFx.hash(seed + i * 5.3f);
                float x = Mth.cos(ang) * dist, z = Mth.sin(ang) * dist;
                float w = 0.8f + 1.2f * WarFx.hash(seed + i * 7.9f);
                float sx = -Mth.sin(ang) * w, sz = Mth.cos(ang) * w;
                int top = WarFx.argb(WarFx.DAWN_GOLD, 0f), mid = WarFx.argb(WarFx.DAWN_GOLD, a), bottom = WarFx.argb(WarFx.DAWN_GOLD, a * 0.25f);
                StormFx.quad(add, m, x - sx, 26f, z - sz, top, x + sx, 26f, z + sz, top, x + sx * 0.6f, 6f, z + sz * 0.6f, mid, x - sx * 0.6f, 6f, z - sz * 0.6f, mid);
                StormFx.quad(add, m, x - sx * 0.6f, 6f, z - sz * 0.6f, mid, x + sx * 0.6f, 6f, z + sz * 0.6f, mid, x + sx * 0.4f, 0f, z + sz * 0.4f, bottom, x - sx * 0.4f, 0f, z - sz * 0.4f, bottom);
            }
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }
}
