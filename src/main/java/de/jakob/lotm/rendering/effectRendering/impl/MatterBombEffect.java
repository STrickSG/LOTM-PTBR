package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class MatterBombEffect extends ActiveEffect {

    private static final float[] SHOCK = {0.62f, 0.76f, 1.00f};

    public MatterBombEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    private BlockState block() {
        float id = params != null && params.length > 6 ? params[6] : -1;
        BlockState state = id >= 0 ? Block.stateById((int) id) : Blocks.STONE.defaultBlockState();
        return state.isAir() ? Blocks.STONE.defaultBlockState() : state;
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || tick >= maxDuration) return;
        Vec3 start = getStartPos(), end = getEndPos();
        Vec3 dirD = end.subtract(start);
        double total = dirD.length();
        if (total < 1.0e-3) return;
        Vec3 dir = dirD.scale(1 / total);
        float speed = (float) (total / maxDuration);
        Vec3 pos = start.add(dir.scale(Math.min(total, speed * tick)));
        float travelled = speed * tick;
        Vector3f d = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z);
        Vector3f cam = StormFx.camera(pos.x, pos.y, pos.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        poseStack.translate(pos.x, pos.y, pos.z);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(tick * 37f));
        poseStack.mulPose(Axis.XP.rotationDegrees(tick * 23f));
        poseStack.scale(0.7f, 0.7f, 0.7f);
        poseStack.translate(-0.5, -0.5, -0.5);
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(pos));
        mc.getBlockRenderer().renderSingleBlock(block(), poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        buffers.endBatch();

        Matrix4f m = poseStack.last().pose();
        Quaternionf toDir = new Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z);
        float appear = StormFx.smooth(0f, 2f, tick);
        float fade = 1f - StormFx.smooth(maxDuration - 4f, maxDuration, tick);
        float alpha = appear * fade;
        StormFx.twoPass(buffers, (blend, add) -> {
            if (blend != null) {
                cone(blend, m, toDir, tick, 1.1f, 5.5f, 1.8f, 0.10f * alpha, new float[]{0.55f, 0.6f, 0.75f});
            } else {
                StormFx.glowSprite(add, m, 0, 0, 0, cam, 1.1f, SHOCK, 0.35f * alpha);
                front(add, m, toDir, tick, alpha);
                cone(add, m, toDir, tick, 0.9f, 4.0f, 1.3f, 0.16f * alpha, SHOCK);
                cone(add, m, toDir, tick + 7, 1.4f, 7.0f, 2.3f, 0.08f * alpha, SHOCK);
                wake(add, m, cam, d, Math.min(14f, travelled), alpha);
            }
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    private void front(VertexConsumer c, Matrix4f m, Quaternionf toDir, float t, float alpha) {
        int seg = 32;
        float r = 0.95f + 0.08f * Mth.sin(t * 2.1f), w = 0.18f;
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            Vector3f i0 = toDir.transform(new Vector3f(Mth.cos(a0) * r, 0.2f, Mth.sin(a0) * r));
            Vector3f i1 = toDir.transform(new Vector3f(Mth.cos(a1) * r, 0.2f, Mth.sin(a1) * r));
            Vector3f o0 = toDir.transform(new Vector3f(Mth.cos(a0) * (r + w), 0.1f, Mth.sin(a0) * (r + w)));
            Vector3f o1 = toDir.transform(new Vector3f(Mth.cos(a1) * (r + w), 0.1f, Mth.sin(a1) * (r + w)));
            int in = StormFx.argb(SHOCK, 0.5f * alpha), out = StormFx.argb(SHOCK, 0f);
            StormFx.quad(c, m, i0.x, i0.y, i0.z, in, i1.x, i1.y, i1.z, in, o1.x, o1.y, o1.z, out, o0.x, o0.y, o0.z, out);
        }
    }

    private void cone(VertexConsumer c, Matrix4f m, Quaternionf toDir, float t, float r0, float length, float r1, float a, float[] rgb) {
        int seg = 28, rings = 8;
        for (int h = 0; h < rings; h++) {
            float f0 = h / (float) rings, f1 = (h + 1) / (float) rings;
            float y0 = -0.3f - f0 * length, y1 = -0.3f - f1 * length;
            float ra = Mth.lerp(f0, r0, r1), rb = Mth.lerp(f1, r0, r1);
            float rib0 = 0.6f + 0.4f * Mth.sin(f0 * 18f + t * 1.6f), rib1 = 0.6f + 0.4f * Mth.sin(f1 * 18f + t * 1.6f);
            int c0 = StormFx.argb(rgb, a * (1f - f0) * rib0), c1 = StormFx.argb(rgb, a * (1f - f1) * rib1);
            for (int i = 0; i < seg; i++) {
                float a0 = i * Mth.TWO_PI / seg + t * 0.2f, a1 = (i + 1) * Mth.TWO_PI / seg + t * 0.2f;
                Vector3f p00 = toDir.transform(new Vector3f(Mth.cos(a0) * ra, y0, Mth.sin(a0) * ra));
                Vector3f p01 = toDir.transform(new Vector3f(Mth.cos(a1) * ra, y0, Mth.sin(a1) * ra));
                Vector3f p11 = toDir.transform(new Vector3f(Mth.cos(a1) * rb, y1, Mth.sin(a1) * rb));
                Vector3f p10 = toDir.transform(new Vector3f(Mth.cos(a0) * rb, y1, Mth.sin(a0) * rb));
                StormFx.quad(c, m, p00.x, p00.y, p00.z, c0, p01.x, p01.y, p01.z, c0, p11.x, p11.y, p11.z, c1, p10.x, p10.y, p10.z, c1);
            }
        }
    }

    private void wake(VertexConsumer c, Matrix4f m, Vector3f cam, Vector3f d, float length, float alpha) {
        if (length < 0.5f) return;
        int n = 12;
        Vector3f[] p = new Vector3f[n];
        float[] w = new float[n];
        int[] col = new int[n];
        for (int i = 0; i < n; i++) {
            float f = i / (float) (n - 1);
            p[i] = new Vector3f(d).mul(-f * length);
            w[i] = 1.1f * (1f - f);
            col[i] = StormFx.argb(SHOCK, 0.3f * (1f - f) * alpha);
        }
        StormFx.ribbon(c, m, p, n, cam, w, col);
    }
}
