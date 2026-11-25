package de.jakob.lotm.entity.client.ability_entities.demoness_pathway.chaos_vortex;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.entity.custom.ability_entities.demoness_pathway.ChaosVortexEntity;
import de.jakob.lotm.rendering.demoness.ChaosFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ChaosVortextRenderer extends EntityRenderer<ChaosVortexEntity> {

    private static final float MOUTH = 8.0f;
    private static final float DEPTH = 8.5f;
    private static final float FORWARD = DEPTH * 0.55f;
    private static final int RINGS = 16;
    private static final int SEGMENTS = 48;
    private static final int ARMS = 5;
    private static final int ARM_STEPS = 56;
    private static final int THREADS = 6;
    private static final int SHARDS = 84;

    public ChaosVortextRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(ChaosVortexEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float age = entity.tickCount + partialTicks;
        int life = Math.max(40, entity.getLifetime());
        float grow = 1f - (float) Math.pow(1f - Mth.clamp(age / 26f, 0f, 1f), 3);
        float collapse = Mth.clamp((life - age) / 22f, 0f, 1f);
        float scale = grow * (collapse * collapse * (3 - 2 * collapse));
        if (scale <= 0.01f) return;
        float implode = 1f - collapse;
        float spin = age * 0.085f + implode * implode * 7f;

        Vec3 view = entity.getViewVector(partialTicks);
        poseStack.pushPose();
        poseStack.translate(view.x * FORWARD * scale, view.y * FORWARD * scale, view.z * FORWARD * scale);
        poseStack.mulPose(new Quaternionf().rotationTo(0, 0, 1, (float) -view.x, (float) -view.y, (float) -view.z));
        poseStack.mulPose(new Quaternionf().rotationXYZ(Mth.sin(age * 0.031f) * 0.05f, Mth.sin(age * 0.023f + 1) * 0.05f, 0));
        Matrix4f m = poseStack.last().pose();
        ChaosFx.twoPass(bufferSource, (blend, add) -> {
            throat(blend, add, m, scale, spin, age);
            arms(blend, add, m, scale, spin, age);
            if (blend != null) threads(blend, m, scale, spin, age);
            shards(blend, add, m, scale, spin, age, implode);
            if (add != null) rim(add, m, scale, spin, age);
        });

        poseStack.popPose();
    }

    private static float depthAt(float u) {
        if (u >= 1f) return -(u - 1f) * 0.35f;
        float k = 1f - u;
        return DEPTH * k * k * (1.4f - 0.4f * k);
    }

    private static float windAngle(float u) {
        return -(float) Math.log(Math.max(u, 0.04f)) * 2.3f;
    }

    private static void throat(VertexConsumer blend, VertexConsumer add, Matrix4f m, float scale, float spin, float age) {
        float[] c = new float[3];
        for (int ring = 0; ring < RINGS; ring++) {
            float u0 = 1f - ring / (float) RINGS * 0.94f;
            float u1 = 1f - (ring + 1) / (float) RINGS * 0.94f;
            float z0 = depthAt(u0) * scale, z1 = depthAt(u1) * scale;
            float dark0 = ChaosFx.smooth(1f, 0.55f, u0) * 0.93f;
            float dark1 = ChaosFx.smooth(1f, 0.55f, u1) * 0.93f;
            float twist0 = spin * (1f + (1f - u0) * 1.6f), twist1 = spin * (1f + (1f - u1) * 1.6f);
            for (int s = 0; s < SEGMENTS; s++) {
                float a0 = s * Mth.TWO_PI / SEGMENTS, a1 = (s + 1) * Mth.TWO_PI / SEGMENTS;
                float r00 = radius(u0, a0, age, scale), r01 = radius(u0, a1, age, scale);
                float r10 = radius(u1, a0, age, scale), r11 = radius(u1, a1, age, scale);
                float x00 = Mth.cos(a0 + twist0) * r00, y00 = Mth.sin(a0 + twist0) * r00;
                float x01 = Mth.cos(a1 + twist0) * r01, y01 = Mth.sin(a1 + twist0) * r01;
                float x10 = Mth.cos(a0 + twist1) * r10, y10 = Mth.sin(a0 + twist1) * r10;
                float x11 = Mth.cos(a1 + twist1) * r11, y11 = Mth.sin(a1 + twist1) * r11;
                int v0 = ChaosFx.argb(ChaosFx.VOID_R, ChaosFx.VOID_G, ChaosFx.VOID_B, dark0 * scale);
                int v1 = ChaosFx.argb(ChaosFx.VOID_R, ChaosFx.VOID_G, ChaosFx.VOID_B, dark1 * scale);
                ChaosFx.quad(blend, m, x00, y00, z0, v0, x01, y01, z0, v0, x11, y11, z1, v1, x10, y10, z1, v1);

                float st0 = striation(a0, u0, spin), st1 = striation(a1, u0, spin);
                float st2 = striation(a1, u1, spin), st3 = striation(a0, u1, spin);
                if (st0 + st1 + st2 + st3 < 0.04f) continue;
                float fade0 = 0.32f * scale * ChaosFx.smooth(0.05f, 0.4f, u0), fade1 = 0.32f * scale * ChaosFx.smooth(0.05f, 0.4f, u1);
                ChaosFx.quad(add, m,
                        x00, y00, z0, sheen(c, u0 * 1.4f + a0 / Mth.TWO_PI * 0.5f + age * 0.006f, st0 * fade0),
                        x01, y01, z0, sheen(c, u0 * 1.4f + a1 / Mth.TWO_PI * 0.5f + age * 0.006f, st1 * fade0),
                        x11, y11, z1, sheen(c, u1 * 1.4f + a1 / Mth.TWO_PI * 0.5f + age * 0.006f, st2 * fade1),
                        x10, y10, z1, sheen(c, u1 * 1.4f + a0 / Mth.TWO_PI * 0.5f + age * 0.006f, st3 * fade1));
            }
        }
        float u = 0.06f;
        float z = depthAt(u) * scale + 0.01f;
        int black = ChaosFx.argb(0, 0, 0, 0.97f * scale);
        for (int s = 0; s < SEGMENTS; s++) {
            float a0 = s * Mth.TWO_PI / SEGMENTS, a1 = (s + 1) * Mth.TWO_PI / SEGMENTS;
            float r = MOUTH * u * scale * 1.05f;
            ChaosFx.quad(blend, m, 0, 0, z, black, 0, 0, z, black, Mth.cos(a1) * r, Mth.sin(a1) * r, z, black, Mth.cos(a0) * r, Mth.sin(a0) * r, z, black);
        }
    }

    private static float radius(float u, float angle, float age, float scale) {
        float wobble = Mth.sin(angle * 3 + age * 0.17f + u * 5) * 0.14f + Mth.sin(angle * 7 - age * 0.29f) * 0.06f;
        return (MOUTH * u + wobble * u) * scale;
    }

    private static float striation(float angle, float u, float spin) {
        float s = 0.5f + 0.5f * Mth.sin(angle * 5 - windAngle(u) * 2.2f + spin * 2.5f);
        s *= s;
        return s * s * s;
    }

    private static int sheen(float[] c, float t, float alpha) {
        ChaosFx.sheen(t, c);
        return ChaosFx.argb(c[0], c[1], c[2], alpha);
    }

    private static void arms(VertexConsumer blend, VertexConsumer add, Matrix4f m, float scale, float spin, float age) {
        float[] c = new float[3];
        for (int arm = 0; arm < ARMS * 2; arm++) {
            boolean smoke = arm % 2 == 1;
            float phase = arm * Mth.TWO_PI / (ARMS * 2) + ChaosFx.hash(arm) * 0.4f;
            float reach = smoke ? 1.85f : 1.6f;
            Vector3f prev = null, prevSide = null;
            int prevCol = 0;
            for (int i = 0; i <= ARM_STEPS; i++) {
                float t = i / (float) ARM_STEPS;
                float u = reach - t * (reach - 0.08f);
                float angle = phase + spin * 1.2f + windAngle(u) * (smoke ? 0.9f : 1f);
                float r = MOUTH * u * scale;
                Vector3f p = new Vector3f(Mth.cos(angle) * r, Mth.sin(angle) * r, depthAt(u) * scale - 0.05f);
                float width = (smoke ? 0.75f : 0.32f) * Math.min(1f, u) * scale + 0.04f;
                Vector3f side = new Vector3f(Mth.cos(angle), Mth.sin(angle), 0).mul(width);
                float ends = ChaosFx.smooth(0f, 0.18f, t) * ChaosFx.smooth(1f, 0.75f, t);
                int col;
                if (smoke) {
                    col = ChaosFx.argb(ChaosFx.SMOKE_R, ChaosFx.SMOKE_G, ChaosFx.SMOKE_B, 0.55f * ends * scale);
                } else {
                    ChaosFx.sheen(arm * 0.13f + u * 0.8f + age * 0.005f, c);
                    col = ChaosFx.argb(c[0], c[1], c[2], 0.5f * ends * scale);
                }
                if (prev != null) ChaosFx.strip(smoke ? blend : add, m, prev, p, prevSide, side, prevCol, col);
                prev = p;
                prevSide = side;
                prevCol = col;
            }
        }
    }

    private static void threads(VertexConsumer blend, Matrix4f m, float scale, float spin, float age) {
        for (int k = 0; k < THREADS; k++) {
            float seed = k * 7.31f;
            float phase = k * Mth.TWO_PI / THREADS + ChaosFx.hash(seed) * 0.6f;
            float reach = 2.3f + ChaosFx.hash(seed + 1) * 0.6f;
            float wind = 0.8f + ChaosFx.hash(seed + 2) * 0.5f;
            Vector3f prev = null, prevSide = null;
            int prevCol = 0;
            for (int i = 0; i <= 48; i++) {
                float t = i / 48f;
                float u = reach - t * (reach - 0.12f);
                float angle = phase + spin * 0.9f + windAngle(u) * wind;
                float r = MOUTH * u * scale;
                float sway = Mth.sin(t * 9 + age * 0.12f + seed) * 0.12f * u;
                Vector3f p = new Vector3f(Mth.cos(angle) * (r + sway), Mth.sin(angle) * (r + sway), depthAt(u) * scale - 0.1f);
                Vector3f side = new Vector3f(Mth.cos(angle), Mth.sin(angle), 0).mul(0.028f * scale + 0.004f);
                float a = 0.42f * scale * ChaosFx.smooth(0f, 0.25f, t) * ChaosFx.smooth(1f, 0.8f, t);
                int col = ChaosFx.argb(0.86f, 0.76f, 1f, a);
                if (prev != null) ChaosFx.strip(blend, m, prev, p, prevSide, side, prevCol, col);
                prev = p;
                prevSide = side;
                prevCol = col;
            }
        }
    }

    private static void shards(VertexConsumer blend, VertexConsumer add, Matrix4f m, float scale, float spin, float age, float implode) {
        for (int k = 0; k < SHARDS; k++) {
            float seed = k * 3.17f + 0.5f;
            float speed = 0.0045f + ChaosFx.hash(seed) * 0.006f;
            float cycle = (age * speed * (1f + implode * 3f) + ChaosFx.hash(seed + 1)) % 1f;
            float u = 2.4f * (float) Math.pow(1f - cycle, 1.4f) + 0.05f;
            float angle = ChaosFx.hash(seed + 2) * Mth.TWO_PI + spin * 1.3f + windAngle(u);
            float r = MOUTH * u * scale;
            float lift = (ChaosFx.hash(seed + 3) - 0.5f) * 1.6f * Math.min(1.5f, u) * scale;
            float x = Mth.cos(angle) * r, y = Mth.sin(angle) * r, z = depthAt(u) * scale + lift * 0.5f - 0.1f;
            float size = (0.12f + ChaosFx.hash(seed + 4) * 0.22f) * (0.35f + 0.65f * Math.min(1f, u)) * scale;
            float alpha = ChaosFx.smooth(0f, 0.08f, cycle) * ChaosFx.smooth(1f, 0.82f, cycle) * scale;
            ChaosFx.shard(blend, add, m, x, y, z, size, ChaosFx.tumble(seed, age), ChaosFx.material(seed), alpha,
                    age * 0.21f + seed * 9f, seed);
        }
    }

    private static void rim(VertexConsumer add, Matrix4f m, float scale, float spin, float age) {
        float[] c = new float[3];
        for (int s = 0; s < SEGMENTS * 2; s++) {
            float a0 = s * Mth.TWO_PI / (SEGMENTS * 2), a1 = (s + 1) * Mth.TWO_PI / (SEGMENTS * 2);
            float r0 = radius(1f, a0, age, scale), r1 = radius(1f, a1, age, scale);
            float w = 0.1f * scale;
            float pulse0 = 0.25f + 0.2f * Mth.sin(a0 * 4 - spin * 3), pulse1 = 0.25f + 0.2f * Mth.sin(a1 * 4 - spin * 3);
            int c0 = sheen(c, a0 / Mth.TWO_PI + age * 0.01f, pulse0 * scale);
            int c1 = sheen(c, a1 / Mth.TWO_PI + age * 0.01f, pulse1 * scale);
            float t0 = a0 + spin, t1 = a1 + spin;
            ChaosFx.quad(add, m,
                    Mth.cos(t0) * (r0 - w), Mth.sin(t0) * (r0 - w), 0.02f, c0,
                    Mth.cos(t1) * (r1 - w), Mth.sin(t1) * (r1 - w), 0.02f, c1,
                    Mth.cos(t1) * (r1 + w), Mth.sin(t1) * (r1 + w), -0.02f, c1,
                    Mth.cos(t0) * (r0 + w), Mth.sin(t0) * (r0 + w), -0.02f, c0);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(ChaosVortexEntity entity) {
        return null;
    }

    @Override
    protected int getBlockLightLevel(ChaosVortexEntity entity, BlockPos pos) {
        return 15;
    }
}
