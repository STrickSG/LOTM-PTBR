package de.jakob.lotm.rendering.effectRendering.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.rendering.effectRendering.ActiveEffect;
import de.jakob.lotm.rendering.vfxkit.VfxRenderTypes;
import de.jakob.lotm.util.data.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class MarionetteThreadsEffect extends ActiveEffect {

    private static final float[] DEFAULT_COLOR = {0.72f, 0.78f, 1.0f};
    private static final int SEGMENTS = 28;
    private static final float CORE_WIDTH = 0.007f;
    private static final float GLOW_WIDTH = 0.045f;

    private static final List<Drawn> drawnThisFrame = new ArrayList<>();
    private static float drawnFrame = -1;

    private final float[] color = DEFAULT_COLOR.clone();

    public MarionetteThreadsEffect(Location location, int duration, boolean infinite) {
        super(location, duration, infinite);
    }

    private boolean colorInitialized = false;
    private void initializeColor() {
        if (colorInitialized) {
            return;
        }

        colorInitialized = true;

        float[] p = getParams();
        if(p.length < 9 || p[6] < 0 || p[7] < 0 || p[8] < 0) {
            return;
        }
        color[0] = p[6];
        color[1] = p[7];
        color[2] = p[8];
    }

    @Override
    protected void render(PoseStack poseStack, float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        initializeColor();

        Vec3 startPos = getStartPos();
        Vec3 endPos = getEndPos();
        float length = (float) startPos.distanceTo(endPos);
        if (length < 0.05f) return;

        float time = (mc.level.getGameTime() % 24000L) + mc.getTimer().getGameTimeDeltaPartialTick(false);
        if (time != drawnFrame || drawnThisFrame.stream().anyMatch(d -> d.owner == this)) {
            drawnFrame = time;
            drawnThisFrame.clear();
        }
        for (Drawn drawn : drawnThisFrame) {
            if (drawn.start.distanceToSqr(startPos) < 0.6 && drawn.end.distanceToSqr(endPos) < 0.6) return;
        }
        drawnThisFrame.add(new Drawn(this, startPos, endPos));

        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(VfxRenderTypes.ADD);
        Matrix4f matrix = poseStack.last().pose();

        Vector3f start = new Vector3f((float) startPos.x, (float) startPos.y, (float) startPos.z);
        Vector3f end   = new Vector3f((float) endPos.x, (float) endPos.y, (float) endPos.z);

        Vector3f dir = new Vector3f(end).sub(start).normalize();
        Vector3f side = Math.abs(dir.y) > 0.99f ? new Vector3f(1, 0, 0) : new Vector3f(dir).cross(0, 1, 0).normalize();

        float sag = Math.min(0.6f, length * 0.04f);

        drawStrand(consumer, matrix, cam, start, end, side, length, sag, time, 0f, 0f, 1f);
        drawStrand(consumer, matrix, cam, start, end, side, length, sag, time, 0.09f, 1.7f, 0.35f);
        drawStrand(consumer, matrix, cam, start, end, side, length, sag, time, -0.07f, 4.1f, 0.25f);

        buffers.endBatch(VfxRenderTypes.ADD);
    }

    private void drawStrand(VertexConsumer consumer, Matrix4f matrix, Vec3 cam, Vector3f start, Vector3f end,
                            Vector3f side, float length, float sag, float time, float drift, float phase, float strength) {
        Vector3f[] points = new Vector3f[SEGMENTS + 1];
        float[] alphas = new float[SEGMENTS + 1];

        for (int i = 0; i <= SEGMENTS; i++) {
            float s = i / (float) SEGMENTS;
            float envelope = Mth.sin(s * (float) Math.PI);

            Vector3f p = new Vector3f(start).lerp(end, s);
            p.y -= sag * envelope;

            float sway = Mth.sin(time * 0.06f + phase + s * 3.1f) * 0.035f + drift * Mth.sin(time * 0.045f + phase * 2f);
            p.add(new Vector3f(side).mul(sway * envelope));
            p.y += Mth.cos(time * 0.05f + phase + s * 2.3f) * 0.02f * envelope;
            points[i] = p;

            float flow = 0.5f + 0.5f * Mth.sin(s * length * 0.6f - time * 0.12f + phase);
            float breathe = 0.9f + 0.1f * Mth.sin(time * 0.05f + phase);
            float ends = Mth.clamp(s / 0.06f, 0f, 1f) * Mth.clamp((1f - s) / 0.04f, 0f, 1f);
            alphas[i] = (0.6f + 0.4f * flow) * breathe * ends * strength;
        }

        for (int i = 0; i < SEGMENTS; i++) {
            Vector3f a = points[i];
            Vector3f b = points[i + 1];
            Vector3f seg = new Vector3f(b).sub(a);
            Vector3f toCam = new Vector3f((float) cam.x - a.x, (float) cam.y - a.y, (float) cam.z - a.z);
            float camDist = toCam.length();
            Vector3f perp = seg.cross(toCam).normalize();
            if (!Float.isFinite(perp.x)) continue;

            float coreWidth = Math.max(CORE_WIDTH, camDist * 0.0012f);
            float thin = CORE_WIDTH / coreWidth;
            float aA = alphas[i];
            float aB = alphas[i + 1];

            quad(consumer, matrix, a, b, perp, Math.max(GLOW_WIDTH, coreWidth * 4f),
                    color[0], color[1], color[2], aA * 0.25f, aB * 0.25f);
            quad(consumer, matrix, a, b, perp, coreWidth,
                    Mth.lerp(0.55f, color[0], 1f), Mth.lerp(0.55f, color[1], 1f), Mth.lerp(0.55f, color[2], 1f),
                    aA * 0.85f * Math.max(0.35f, thin), aB * 0.85f * Math.max(0.35f, thin));
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, Vector3f a, Vector3f b, Vector3f perp,
                             float halfWidth, float r, float g, float bl, float alphaA, float alphaB) {
        float px = perp.x * halfWidth;
        float py = perp.y * halfWidth;
        float pz = perp.z * halfWidth;
        consumer.addVertex(matrix, a.x - px, a.y - py, a.z - pz).setColor(r, g, bl, alphaA);
        consumer.addVertex(matrix, a.x + px, a.y + py, a.z + pz).setColor(r, g, bl, alphaA);
        consumer.addVertex(matrix, b.x + px, b.y + py, b.z + pz).setColor(r, g, bl, alphaB);
        consumer.addVertex(matrix, b.x - px, b.y - py, b.z - pz).setColor(r, g, bl, alphaB);
    }

    private record Drawn(MarionetteThreadsEffect owner, Vec3 start, Vec3 end) {
    }
}
