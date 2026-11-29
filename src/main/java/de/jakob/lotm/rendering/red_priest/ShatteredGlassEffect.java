package de.jakob.lotm.rendering.red_priest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Destruction Authority: reality cracks like a great pane of glass and breaks apart.
 * params: 0 = size (pane diameter, or area radius), 1 = mode (0 on a target, 1 on an area), 2 = struck the weak point,
 * 3/4 = horizontal direction toward the caster (the target pane faces it).
 * <p>
 * On a target the vertical pane cracks from its centre outward, flashes and falls apart in tumbling shards. On an area
 * a vast horizontal pane cracks over the ground and sinks, its shards raining down while pressure rings press the
 * area flat (the server crushes the blocks in step).
 */
public class ShatteredGlassEffect extends ActiveEffect {

    public static final int DURATION = 150;

    private static final int SPOKES = 13;
    private static final float[] RINGS = {0f, 0.17f, 0.4f, 0.68f, 1f};
    private static final float CRACK_START = 2f, CRACK_END = 11f, BREAK = 14f;

    private final float seedBase;
    private float[][] radius;
    private float[] spokeAngle;

    public ShatteredGlassEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
        Vec3 p = location.getPosition();
        seedBase = (float) ((p.x * 0.913 + p.y * 1.71 + p.z * 0.377) % 1000);
    }

    private float param(int i, float fallback) {
        return params != null && params.length > i && params[i] != -1f ? params[i] : fallback;
    }

    private void build() {
        if (radius != null) return;
        spokeAngle = new float[SPOKES + 1];
        for (int k = 0; k < SPOKES; k++) {
            spokeAngle[k] = (k + (WarFx.hash(seedBase + k * 2.3f) - 0.5f) * 0.55f) * Mth.TWO_PI / SPOKES;
        }
        spokeAngle[SPOKES] = spokeAngle[0] + Mth.TWO_PI;
        radius = new float[SPOKES + 1][RINGS.length];
        for (int k = 0; k <= SPOKES; k++) {
            for (int j = 0; j < RINGS.length; j++) {
                int kk = k % SPOKES;
                float jitter = j == 0 || j == RINGS.length - 1 ? 0 : (WarFx.hash(seedBase + kk * 5.1f + j * 1.7f) - 0.5f) * 0.12f;
                radius[k][j] = RINGS[j] + jitter;
            }
        }
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        build();
        boolean area = param(1, 0) > 0.5f;
        if (!area && tick > 75) return;
        boolean weak = param(2, 0) > 0.5f;
        float size = param(0, area ? 14f : 2.4f);

        Vector3f normal, u, v;
        float half;
        Vector3f origin;
        if (area) {
            normal = new Vector3f(0, 1, 0);
            u = new Vector3f(1, 0, 0);
            v = new Vector3f(0, 0, 1);
            half = size;
            origin = new Vector3f(0, 14f - 10f * WarFx.smooth(BREAK, 60f, tick), 0);
        } else {
            float fx = param(3, 0), fz = param(4, 1);
            normal = new Vector3f(fx, 0, fz);
            if (normal.lengthSquared() < 1.0e-4f) normal.set(0, 0, 1);
            normal.normalize();
            u = new Vector3f(0, 1, 0).cross(normal).normalize();
            v = new Vector3f(0, 1, 0);
            half = size * 0.5f;
            origin = new Vector3f(normal).mul(0.6f);
        }

        Vector3f cam = StormFx.camera(getX(), getY(), getZ());
        poseStack.pushPose();
        poseStack.translate(getX(), getY(), getZ());
        Matrix4f m = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        final Vector3f fo = origin;
        StormFx.twoPass(buffers, (blend, add) -> {
            shards(blend, add, m, tick, fo, normal, u, v, half, area, weak);
            if (area) pressure(blend, add, m, tick, size);
            flash(add, m, cam, tick, fo, half, weak, area);
        });
        buffers.endBatch(StormFx.BLEND);
        buffers.endBatch(StormFx.ADD);
        poseStack.popPose();
    }

    private static Vector3f at(Vector3f origin, Vector3f u, Vector3f v, float half, float a, float r) {
        return WarFx.point(origin, u, v, Mth.cos(a) * r * half, Mth.sin(a) * r * half);
    }

    private void shards(VertexConsumer blend, VertexConsumer add, Matrix4f m, float tick, Vector3f origin, Vector3f normal,
                        Vector3f u, Vector3f v, float half, boolean area, boolean weak) {
        float appear = WarFx.smooth(0f, 4f, tick);
        float grow = WarFx.smooth(CRACK_START, CRACK_END, tick);
        float broken = Math.max(0, tick - BREAK);
        float fall = area ? 110f : 55f;
        float fade = 1f - WarFx.smooth(fall * 0.55f, fall, broken);
        if (appear * fade <= 0.01f) return;

        float[] edgeRgb = weak ? WarFx.EMBER_PALE : WarFx.GLASS_EDGE;
        for (int k = 0; k < SPOKES; k++) {
            for (int j = 0; j < RINGS.length - 1; j++) {
                float a0 = spokeAngle[k], a1 = spokeAngle[k + 1];
                float r00 = radius[k][j], r10 = radius[k + 1][j], r01 = radius[k][j + 1], r11 = radius[k + 1][j + 1];
                Vector3f p0 = at(origin, u, v, half, a0, r00), p1 = at(origin, u, v, half, a1, r10);
                Vector3f p2 = at(origin, u, v, half, a1, r11), p3 = at(origin, u, v, half, a0, r01);

                if (broken > 0) {
                    float seed = seedBase + k * 13.7f + j * 3.1f;
                    Vector3f center = new Vector3f(p0).add(p1).add(p2).add(p3).mul(0.25f);
                    Vector3f radial = new Vector3f(center).sub(origin);
                    if (radial.lengthSquared() > 1.0e-6f) radial.normalize();
                    float drift = 0.02f + 0.05f * WarFx.hash(seed);
                    Vector3f offset = area
                            ? new Vector3f(radial).mul(drift * broken * 0.3f).add(0, -0.004f * broken * broken * (0.6f + WarFx.hash(seed + 1)), 0)
                            : new Vector3f(normal).mul(drift * broken).add(new Vector3f(radial).mul(0.03f * broken)).add(0, -0.006f * broken * broken, 0);
                    Vector3f axis = new Vector3f(WarFx.hash(seed + 2) - 0.5f, WarFx.hash(seed + 3) - 0.5f, WarFx.hash(seed + 4) - 0.5f);
                    if (axis.lengthSquared() < 1.0e-4f) axis.set(0, 1, 0);
                    axis.normalize();
                    Quaternionf spin = new Quaternionf().rotateAxis(broken * (0.05f + 0.12f * WarFx.hash(seed + 5)), axis.x, axis.y, axis.z);
                    for (Vector3f p : new Vector3f[]{p0, p1, p2, p3}) {
                        p.sub(center).rotate(spin).add(center).add(offset);
                    }
                }

                float centerDist = (r00 + r10 + r01 + r11) * 0.25f;
                float tint = 0.1f + 0.12f * WarFx.hash(seedBase + k + j * 7);
                int fill = WarFx.argb(WarFx.GLASS, (0.12f + tint) * appear * fade);
                int fillDeep = WarFx.argb(weak ? WarFx.CRIMSON : WarFx.BLOOD, 0.1f * appear * fade * grow);
                StormFx.quad(blend, m, p0.x, p0.y, p0.z, fill, p1.x, p1.y, p1.z, fill, p2.x, p2.y, p2.z, fillDeep, p3.x, p3.y, p3.z, fillDeep);

                float crackAlpha = WarFx.smooth(centerDist - 0.15f, centerDist + 0.05f, grow) * fade;
                if (crackAlpha <= 0.01f || add == null) continue;
                float w = (area ? 0.08f : 0.022f) * (half / (area ? 14f : 1.2f)) * (1.2f - centerDist * 0.6f);
                edge(add, m, p0, p3, normal, w, WarFx.argb(edgeRgb, 0.95f * crackAlpha));
                edge(add, m, p3, p2, normal, w * 0.8f, WarFx.argb(edgeRgb, 0.75f * crackAlpha));
            }
        }
    }

    private static void edge(VertexConsumer add, Matrix4f m, Vector3f a, Vector3f b, Vector3f normal, float width, int color) {
        Vector3f side = new Vector3f(b).sub(a).cross(normal);
        if (side.lengthSquared() < 1.0e-8f) return;
        side.normalize(width * 0.5f);
        WarFx.line(add, m, a, b, side, color, color);
    }

    private static void flash(VertexConsumer add, Matrix4f m, Vector3f cam, float tick, Vector3f origin, float half, boolean weak, boolean area) {
        if (add == null) return;
        float k = WarFx.smooth(BREAK - 3, BREAK, tick) * (1 - WarFx.smooth(BREAK, BREAK + 8, tick));
        if (k <= 0.01f) return;
        float[] rgb = weak ? WarFx.EMBER_PALE : WarFx.GLASS_EDGE;
        StormFx.glowSprite(add, m, origin.x, origin.y, origin.z, cam, half * (area ? 0.6f : 1.4f), rgb, 0.9f * k);
        if (weak) StormFx.glowSprite(add, m, origin.x, origin.y, origin.z, cam, half * 2.2f, WarFx.CRIMSON, 0.5f * k);
    }

    private static void pressure(VertexConsumer blend, VertexConsumer add, Matrix4f m, float tick, float radius) {
        float active = WarFx.smooth(BREAK, BREAK + 10, tick) * (1 - WarFx.smooth(DURATION - 30, DURATION - 5, tick));
        if (active <= 0.01f) return;
        Vector3f u = new Vector3f(1, 0, 0), v = new Vector3f(0, 0, 1);
        for (int i = 0; i < 4; i++) {
            float phase = ((tick - BREAK) / 22f + i / 4f) % 1f;
            float y = Mth.lerp(phase, 12f, 0.1f);
            float alpha = active * Mth.sin(phase * Mth.PI);
            Vector3f c = new Vector3f(0, y, 0);
            WarFx.softRing(blend, m, c, u, v, radius * (1.02f - 0.05f * phase), radius * 0.12f, WarFx.BLOOD, 0.22f * alpha, 72);
            WarFx.softRing(add, m, c, u, v, radius * (1.02f - 0.05f * phase), radius * 0.03f, WarFx.CRIMSON, 0.4f * alpha, 72);
        }
        WarFx.disc(blend, m, new Vector3f(0, 0.08f, 0), u, v, radius, WarFx.argb(WarFx.BLOOD, 0.25f * active), WarFx.argb(WarFx.BLOOD, 0.05f * active), 64);
    }
}
