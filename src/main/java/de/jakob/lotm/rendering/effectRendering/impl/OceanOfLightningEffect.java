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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public class OceanOfLightningEffect extends ActiveEffect {

    private static final Set<OceanOfLightningEffect> LIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final float[] LIQUID = {0.15f, 0.09f, 0.42f};
    private static final float[] SHINE = {0.50f, 0.45f, 1.00f};

    private int[] cx, cy, cz;
    private float[] drainedAt;
    private int count = -1;
    private final Vector3f[] path = new Vector3f[9];

    public OceanOfLightningEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
        synchronized (LIVE) {
            LIVE.add(this);
        }
    }

    public static void drain(Vec3 pos) {
        synchronized (LIVE) {
            for (OceanOfLightningEffect ocean : LIVE) ocean.drainAround(pos);
        }
    }

    private void drainAround(Vec3 pos) {
        if (count <= 0 || isFinished()) return;
        int bx = Mth.floor(pos.x - getX()), by = Mth.floor(pos.y - getY()), bz = Mth.floor(pos.z - getZ());
        for (int i = 0; i < count; i++) {
            if (drainedAt[i] >= 0) continue;
            if (Math.abs(cx[i] - bx) <= 1 && Math.abs(cz[i] - bz) <= 1 && Math.abs(cy[i] - by) <= 2) drainedAt[i] = currentTick;
        }
    }

    private float radius() {
        float r = params != null && params.length > 0 ? params[0] : -1;
        return r > 0 ? r : 18f;
    }

    private void build(ClientLevel level) {
        int R = Math.round(radius());
        BlockPos center = BlockPos.containing(getX(), getY(), getZ());
        int max = (2 * R + 1) * (2 * R + 1);
        cx = new int[max];
        cy = new int[max];
        cz = new int[max];
        int n = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                if (x * x + z * z > R * R) continue;
                for (int y = center.getY() + 6; y >= center.getY() - 10; y--) {
                    pos.set(center.getX() + x, y, center.getZ() + z);
                    above.set(pos.getX(), y + 1, pos.getZ());
                    if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                            && level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                        cx[n] = x;
                        cy[n] = y + 1 - center.getY();
                        cz[n] = z;
                        n++;
                        break;
                    }
                }
            }
        }
        drainedAt = new float[n];
        java.util.Arrays.fill(drainedAt, -1f);
        count = n;
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (count < 0) build(mc.level);
        if (count == 0) return;
        float alpha = 1f - StormFx.smooth(maxDuration - 30f, maxDuration, tick);
        if (alpha <= 0.01f) return;
        float R = radius();
        float spread = R * StormFx.smooth(0f, 12f, tick) + 1.5f;
        double ox = Math.floor(getX()), oy = Math.floor(getY()), oz = Math.floor(getZ());
        Vector3f cam = StormFx.camera(ox, oy, oz);
        poseStack.pushPose();
        poseStack.translate(ox, oy, oz);
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        StormFx.twoPass(buffers, (blend, add) -> {
            sheet(blend != null ? blend : add, blend == null, m, tick, R, spread, alpha);
            if (add != null) arcs(add, m, cam, tick, spread, alpha);
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    private float cellMask(int i, float tick, float R, float spread) {
        float d = Mth.sqrt(cx[i] * cx[i] + cz[i] * cz[i]);
        float reveal = 1f - StormFx.smooth(spread - 2f, spread, d);
        float edge = 1f - StormFx.smooth(R - 2.5f, R + 0.5f, d);
        float drained = drainedAt[i] < 0 ? 1f : 1f - StormFx.smooth(0f, 6f, tick - drainedAt[i]);
        return reveal * (0.45f + 0.55f * edge) * drained;
    }

    private static float flow(float x, float z, float t) {
        float w = Mth.sin(x * 0.55f + t * 0.13f + Mth.sin(z * 0.21f) * 1.5f) * Mth.sin(z * 0.47f - t * 0.11f + Mth.sin(x * 0.18f) * 1.5f);
        float n = StormFx.noise(x * 0.22f + t * 0.015f, z * 0.22f - t * 0.01f, 0);
        return Mth.clamp(0.5f + 0.35f * w + 0.4f * (n - 0.5f), 0f, 1f);
    }

    private void sheet(VertexConsumer c, boolean additive, Matrix4f m, float t, float R, float spread, float alpha) {
        for (int i = 0; i < count; i++) {
            float mask = cellMask(i, t, R, spread) * alpha;
            if (mask <= 0.01f) continue;
            float x0 = cx[i], x1 = cx[i] + 1, z0 = cz[i], z1 = cz[i] + 1, y = cy[i] + 0.07f;
            StormFx.quad(c, m, x0, y, z0, color(x0, z0, t, mask, additive), x0, y, z1, color(x0, z1, t, mask, additive),
                    x1, y, z1, color(x1, z1, t, mask, additive), x1, y, z0, color(x1, z0, t, mask, additive));
        }
    }

    private static int color(float x, float z, float t, float mask, boolean additive) {
        float v = flow(x, z, t);
        if (additive) {
            float band = v * v * v;
            return StormFx.argb(SHINE, (0.08f + 0.5f * band) * mask);
        }
        return StormFx.argb(LIQUID[0] + v * 0.06f, LIQUID[1] + v * 0.05f, LIQUID[2] + v * 0.12f, 0.5f * mask);
    }

    private void arcs(VertexConsumer add, Matrix4f m, Vector3f cam, float t, float spread, float alpha) {
        float bucket = Mth.floor(t / 2f);
        float life = 1f - (t - bucket * 2f) / 2f;
        for (int k = 0; k < 6; k++) {
            float seed = bucket * 7.7f + k * 1.31f;
            int i = (int) (StormFx.hash(seed) * count);
            if (i >= count || drainedAt[i] >= 0) continue;
            if (Mth.sqrt(cx[i] * cx[i] + cz[i] * cz[i]) > spread - 1f) continue;
            float a = StormFx.hash(seed + 1) * Mth.TWO_PI, len = 1.2f + StormFx.hash(seed + 2) * 2.2f;
            Vector3f from = new Vector3f(cx[i] + 0.5f, cy[i] + 0.12f, cz[i] + 0.5f);
            Vector3f to = new Vector3f(from.x + Mth.cos(a) * len, from.y + 0.05f, from.z + Mth.sin(a) * len);
            StormFx.jag(from, to, 8, 0.22f, seed * 3.1f, path);
            for (int p = 1; p < 8; p++) path[p].y = Math.max(path[p].y, from.y + 0.04f);
            StormFx.bolt(add, m, path, 9, cam, 0.035f, life * alpha);
        }
    }
}
