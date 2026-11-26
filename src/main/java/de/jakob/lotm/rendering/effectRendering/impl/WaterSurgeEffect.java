package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class WaterSurgeEffect extends ActiveEffect {

    private static final int SIDES = 6;
    private static final float COLUMN_R = 0.85f;
    private static final float SEGMENT = 7.5f;

    private int[] cx, cy, cz;
    private int count = -1;

    public WaterSurgeEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    private float param(int i, float fallback) {
        float v = params != null && params.length > i ? params[i] : -1;
        return v > 0 ? v : fallback;
    }

    private void build(ClientLevel level) {
        int R = Math.round(param(0, 40f));
        int ox = Mth.floor(getX()), oy = Mth.floor(getY()), oz = Mth.floor(getZ());
        int max = (R + 1) * (R + 1) + 8;
        cx = new int[max];
        cy = new int[max];
        cz = new int[max];
        int n = 0;
        for (int x = -R; x <= R; x += 2) {
            for (int z = -R; z <= R; z += 2) {
                if (x * x + z * z > R * R || ((x + z) / 2 & 1) != 0 || n >= max) continue;
                int bx = ox + x, bz = oz + z;
                BlockPos top = new BlockPos(bx, level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) - 1, bz);
                if (!level.getFluidState(top).is(FluidTags.WATER) || !level.canSeeSky(top.above())) continue;
                cx[n] = x;
                cy[n] = top.getY() + 1 - oy;
                cz[n] = z;
                n++;
            }
        }
        count = n;
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (count < 0) build(mc.level);
        if (count == 0) return;
        float maxH = param(1, 45f);
        float collapse = 1f - StormFx.smooth(maxDuration - 30f, maxDuration, tick);
        float height = Math.min(maxH, tick / 2f) * collapse;
        if (height < 0.2f) return;
        double ox = Math.floor(getX()), oy = Math.floor(getY()), oz = Math.floor(getZ());
        Vector3f cam = StormFx.camera(ox, oy, oz);
        poseStack.pushPose();
        poseStack.translate(ox, oy, oz);
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> {
            for (int i = 0; i < count; i++) {
                float seed = cx[i] * 0.37f + cz[i] * 1.91f;
                float h = height * (0.86f + 0.14f * StormFx.hash(seed));
                float x = cx[i] + 0.5f, y = cy[i] - 0.1f, z = cz[i] + 0.5f;
                if (blend != null) column(blend, m, x, y, z, h, tick, seed, collapse);
                else crown(add, m, cam, x, y + h, z, tick, seed, collapse);
            }
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    private void column(VertexConsumer c, Matrix4f m, float x, float y, float z, float h, float t, float seed, float collapse) {
        int segs = Math.max(1, Mth.ceil(h / SEGMENT));
        float turn = StormFx.hash(seed + 3) * Mth.TWO_PI;
        for (int s = 0; s < segs; s++) {
            float y0 = y + h * s / segs, y1 = y + h * (s + 1) / segs;
            float f0 = s / (float) segs, f1 = (s + 1) / (float) segs;
            float r0 = COLUMN_R * (1.25f - 0.25f * f0), r1 = COLUMN_R * (1.25f - 0.25f * f1);
            for (int k = 0; k < SIDES; k++) {
                float a0 = turn + k * Mth.TWO_PI / SIDES, a1 = turn + (k + 1) * Mth.TWO_PI / SIDES;
                int c0 = waterColor(y0, f0, t, seed + k, collapse), c1 = waterColor(y1, f1, t, seed + k, collapse);
                StormFx.quad(c, m, x + Mth.cos(a0) * r0, y0, z + Mth.sin(a0) * r0, c0, x + Mth.cos(a1) * r0, y0, z + Mth.sin(a1) * r0, c0,
                        x + Mth.cos(a1) * r1, y1, z + Mth.sin(a1) * r1, c1, x + Mth.cos(a0) * r1, y1, z + Mth.sin(a0) * r1, c1);
            }
        }
        int foam = StormFx.argb(StormFx.FOAM, 0.4f * collapse), clear = StormFx.argb(StormFx.FOAM, 0f);
        float rr = COLUMN_R * 2.4f;
        for (int k = 0; k < SIDES * 2; k++) {
            float a0 = k * Mth.TWO_PI / (SIDES * 2), a1 = (k + 1) * Mth.TWO_PI / (SIDES * 2);
            StormFx.quad(c, m, x + Mth.cos(a0) * COLUMN_R, y + 0.15f, z + Mth.sin(a0) * COLUMN_R, foam,
                    x + Mth.cos(a1) * COLUMN_R, y + 0.15f, z + Mth.sin(a1) * COLUMN_R, foam,
                    x + Mth.cos(a1) * rr, y + 0.12f, z + Mth.sin(a1) * rr, clear,
                    x + Mth.cos(a0) * rr, y + 0.12f, z + Mth.sin(a0) * rr, clear);
        }
    }

    private static int waterColor(float y, float f, float t, float seed, float collapse) {
        float band = 0.5f + 0.5f * Mth.sin(y * 0.55f - t * 0.6f + seed);
        float a = (0.30f + 0.16f * band) * (1f - 0.25f * f) * collapse;
        return StormFx.argb(StormFx.WATER[0] + 0.12f * band, StormFx.WATER[1] + 0.14f * band, StormFx.WATER[2] + 0.12f * band, a);
    }

    private void crown(VertexConsumer add, Matrix4f m, Vector3f cam, float x, float y, float z, float t, float seed, float collapse) {
        float pulse = 0.8f + 0.2f * Mth.sin(t * 0.5f + seed);
        StormFx.glowSprite(add, m, x, y + 0.2f, z, cam, COLUMN_R * 1.9f * pulse, StormFx.FOAM, 0.22f * collapse);
    }
}
