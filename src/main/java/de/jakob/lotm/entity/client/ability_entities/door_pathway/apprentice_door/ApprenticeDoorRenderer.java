package de.jakob.lotm.entity.client.ability_entities.door_pathway.apprentice_door;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.ApprenticeDoorEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

@OnlyIn(Dist.CLIENT)
public class ApprenticeDoorRenderer extends EntityRenderer<ApprenticeDoorEntity> {

    static final int SWING_START = 4;
    static final int SWING_END = 16;
    static final int CLOSE_TICKS = 12;
    private static final int FADE_TICKS = 5;

    private static final float OPEN_ANGLE = 105f;

    private static final float APERTURE_ALPHA = 0.5f;

    private static final float DOOR_HALF_WIDTH = 0.5f;
    private static final float DOOR_HEIGHT = 2.0f;
    private static final float FRAME_THICKNESS = 0.1f;
    private static final float FRAME_DEPTH = 0.07f;

    private static final float[] WHITE = {1.00f, 1.00f, 1.00f};
    private static final float[] PALE = {0.80f, 0.93f, 1.00f};
    private static final float[] BLUE = {0.40f, 0.68f, 1.00f};
    private static final float[] DEEP = {0.16f, 0.38f, 0.85f};

    public ApprenticeDoorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ApprenticeDoorEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {

        if (entity.getOwnerUUID() != null && Minecraft.getInstance().player != null
                && !Minecraft.getInstance().player.getUUID().equals(entity.getOwnerUUID())) {
            return;
        }

        int total = entity.getTotalDuration();
        if (total <= 0)
            return;

        float age = entity.tickCount + partialTicks;

        float fade = Mth.clamp(age / FADE_TICKS, 0f, 1f) * Mth.clamp((total - age) / (FADE_TICKS - 1f), 0f, 1f);
        if (fade <= 0f)
            return;

        float open = openAmount(age, total);
        float glow = Mth.clamp(open, 0f, 1f);
        float pulse = 0.92f + 0.08f * Mth.sin(age * 0.35f);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));

        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());

        drawHalo(vc, poseStack, fade * (0.3f + 0.7f * glow) * pulse);
        drawAperture(vc, poseStack, fade * glow * pulse);
        drawLightSpill(vc, poseStack, fade * glow * pulse, glow);
        VertexConsumer solid = buffer.getBuffer(RenderType.debugQuads());
        drawLeaf(solid, poseStack, fade, open);
        drawFrame(solid, poseStack, fade);

        poseStack.popPose();

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private static float openAmount(float age, int total) {
        float opening = Mth.clamp((age - SWING_START) / (SWING_END - SWING_START), 0f, 1f);
        float eased = easeOutBack(opening);

        float closing = Mth.clamp((age - (total - CLOSE_TICKS)) / (CLOSE_TICKS - FADE_TICKS), 0f, 1f);
        float shut = 1f - closing * closing * closing;

        return eased * shut;
    }

    private static float easeOutBack(float t) {
        float c1 = 1.2f;
        float c3 = c1 + 1f;
        float u = t - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }


    private void drawAperture(VertexConsumer vc, PoseStack poseStack, float intensity) {
        if (intensity <= 0.01f)
            return;
        Matrix4f m = poseStack.last().pose();

        int cols = 4;
        int rows = 10;
        float w = DOOR_HALF_WIDTH * 2f;
        for (int cx = 0; cx < cols; cx++) {
            for (int cy = 0; cy < rows; cy++) {
                float u0 = (float) cx / cols, u1 = (float) (cx + 1) / cols;
                float v0 = (float) cy / rows, v1 = (float) (cy + 1) / rows;
                quad(vc, m,
                        -DOOR_HALF_WIDTH + u0 * w, v0 * DOOR_HEIGHT, 0f, apertureColor(u0, v0, intensity),
                        -DOOR_HALF_WIDTH + u1 * w, v0 * DOOR_HEIGHT, 0f, apertureColor(u1, v0, intensity),
                        -DOOR_HALF_WIDTH + u1 * w, v1 * DOOR_HEIGHT, 0f, apertureColor(u1, v1, intensity),
                        -DOOR_HALF_WIDTH + u0 * w, v1 * DOOR_HEIGHT, 0f, apertureColor(u0, v1, intensity));
            }
        }
    }

    private static float[] apertureColor(float u, float v, float intensity) {
        float edgeX = Math.abs(u - 0.5f) * 2f;
        float edgeY = Math.abs(v - 0.5f) * 2f;
        float core = Mth.clamp(1f - (edgeX * edgeX * 0.6f + edgeY * edgeY * edgeY * 0.5f), 0f, 1f);
        float[] c = lerp(BLUE, PALE, core);
        return new float[]{c[0], c[1], c[2], intensity * APERTURE_ALPHA * (0.6f + 0.4f * core)};
    }

    private void drawLightSpill(VertexConsumer vc, PoseStack poseStack, float intensity, float glow) {
        if (intensity <= 0.01f)
            return;
        Matrix4f m = poseStack.last().pose();

        float length = 0.4f + 2.0f * glow;
        float farHalf = DOOR_HALF_WIDTH + 0.15f + 0.9f * glow;
        float y = 0.02f;

        float[] near = {BLUE[0], BLUE[1], BLUE[2], 0.28f * intensity};
        float[] mid = {BLUE[0], BLUE[1], BLUE[2], 0.14f * intensity};
        float[] far = {DEEP[0], DEEP[1], DEEP[2], 0f};
        float midHalf = (DOOR_HALF_WIDTH + farHalf) * 0.5f;
        float midZ = length * 0.45f;

        quad(vc, m,
                -DOOR_HALF_WIDTH, y, 0.04f, near,
                DOOR_HALF_WIDTH, y, 0.04f, near,
                midHalf, y, midZ, mid,
                -midHalf, y, midZ, mid);
        quad(vc, m,
                -midHalf, y, midZ, mid,
                midHalf, y, midZ, mid,
                farHalf, y, length, far,
                -farHalf, y, length, far);
    }

    private void drawHalo(VertexConsumer vc, PoseStack poseStack, float intensity) {
        if (intensity <= 0.01f)
            return;
        Matrix4f m = poseStack.last().pose();

        float spread = 0.4f;
        float ix = DOOR_HALF_WIDTH + FRAME_THICKNESS;
        float iy = DOOR_HEIGHT + FRAME_THICKNESS;
        float ox = ix + spread;
        float oy = iy + spread;
        float[] in = {DEEP[0], DEEP[1], DEEP[2], 0.3f * intensity};
        float[] out = {DEEP[0], DEEP[1], DEEP[2], 0f};
        float z = -0.02f;

        quad(vc, m, -ox, -spread * 0.5f, z, out, -ix, 0f, z, in, -ix, iy, z, in, -ox, oy, z, out);
        quad(vc, m, ix, 0f, z, in, ox, -spread * 0.5f, z, out, ox, oy, z, out, ix, iy, z, in);
        quad(vc, m, -ix, iy, z, in, ix, iy, z, in, ox, oy, z, out, -ox, oy, z, out);
        quad(vc, m, -ox, -spread * 0.5f, z, out, ox, -spread * 0.5f, z, out, ix, 0f, z, in, -ix, 0f, z, in);
    }

    private void drawFrame(VertexConsumer vc, PoseStack poseStack, float fade) {
        Matrix4f m = poseStack.last().pose();
        float[] c = {0.38f, 0.66f, 1.0f, 0.96f * fade};

        float t = FRAME_THICKNESS;
        float hw = DOOR_HALF_WIDTH;
        float d = FRAME_DEPTH;

        box(vc, m, -hw - t, 0f, -d, -hw, DOOR_HEIGHT, d, c);
        box(vc, m, hw, 0f, -d, hw + t, DOOR_HEIGHT, d, c);
        box(vc, m, -hw - t, DOOR_HEIGHT, -d, hw + t, DOOR_HEIGHT + t, d, c);

        float[] key = {PALE[0], PALE[1], PALE[2], fade};
        box(vc, m, -0.09f, DOOR_HEIGHT + t, -d - 0.02f, 0.09f, DOOR_HEIGHT + t + 0.07f, d + 0.02f, key);
    }

    private void drawLeaf(VertexConsumer vc, PoseStack poseStack, float fade, float open) {
        poseStack.pushPose();
        poseStack.translate(-DOOR_HALF_WIDTH, 0f, 0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(-OPEN_ANGLE * open));
        Matrix4f m = poseStack.last().pose();

        float w = DOOR_HALF_WIDTH * 2f - 0.02f;
        float h = DOOR_HEIGHT - 0.02f;
        float thick = 0.03f;

        float[] body = {0.12f, 0.30f, 0.74f, 0.93f * fade};
        box(vc, m, 0.01f, 0.01f, -thick, w, h, thick, body);

        float[] line = {0.72f, 0.88f, 1.0f, fade};
        float[] panelFill = {0.22f, 0.46f, 0.92f, 0.95f * fade};
        float margin = 0.09f;
        float gap = 0.06f;
        float panelW = (w - margin * 2f - gap) / 2f;
        float lowerBottom = 0.12f, lowerTop = 1.0f;
        float upperBottom = 1.1f, upperTop = h - 0.12f;

        for (int col = 0; col < 2; col++) {
            float x0 = margin + col * (panelW + gap);
            float x1 = x0 + panelW;
            panel(vc, m, x0, lowerBottom, x1, lowerTop, thick, line, panelFill);
            panel(vc, m, x0, upperBottom, x1, upperTop, thick, line, panelFill);
        }

        float[] knob = {WHITE[0], WHITE[1], WHITE[2], fade};
        box(vc, m, w - 0.14f, 0.92f, -thick - 0.05f, w - 0.07f, 0.99f, thick + 0.05f, knob);

        poseStack.popPose();
    }

    private static void panel(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1,
                              float halfThick, float[] line, float[] fill) {
        float z = halfThick + 0.004f;
        float lw = 0.015f;
        for (float side : new float[]{z, -z}) {
            quad(vc, m, x0, y0, side, fill, x1, y0, side, fill, x1, y1, side, fill, x0, y1, side, fill);
            quad(vc, m, x0, y0, side, line, x1, y0, side, line, x1, y0 + lw, side, line, x0, y0 + lw, side, line);
            quad(vc, m, x0, y1 - lw, side, line, x1, y1 - lw, side, line, x1, y1, side, line, x0, y1, side, line);
            quad(vc, m, x0, y0, side, line, x0 + lw, y0, side, line, x0 + lw, y1, side, line, x0, y1, side, line);
            quad(vc, m, x1 - lw, y0, side, line, x1, y0, side, line, x1, y1, side, line, x1 - lw, y1, side, line);
        }
    }


    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x1, float y1, float z1, float[] c1,
                             float x2, float y2, float z2, float[] c2,
                             float x3, float y3, float z3, float[] c3,
                             float x4, float y4, float z4, float[] c4) {
        vertex(vc, m, x1, y1, z1, c1);
        vertex(vc, m, x2, y2, z2, c2);
        vertex(vc, m, x3, y3, z3, c3);
        vertex(vc, m, x4, y4, z4, c4);

        vertex(vc, m, x4, y4, z4, c4);
        vertex(vc, m, x3, y3, z3, c3);
        vertex(vc, m, x2, y2, z2, c2);
        vertex(vc, m, x1, y1, z1, c1);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, float[] c) {
        vc.addVertex(m, x, y, z).setColor(c[0], c[1], c[2], c[3]);
    }

    private static void box(VertexConsumer vc, Matrix4f m,
                            float x0, float y0, float z0, float x1, float y1, float z1, float[] c) {
        quad(vc, m, x0, y0, z1, c, x1, y0, z1, c, x1, y1, z1, c, x0, y1, z1, c);
        quad(vc, m, x0, y0, z0, c, x1, y0, z0, c, x1, y1, z0, c, x0, y1, z0, c);
        quad(vc, m, x0, y0, z0, c, x0, y0, z1, c, x0, y1, z1, c, x0, y1, z0, c);
        quad(vc, m, x1, y0, z0, c, x1, y0, z1, c, x1, y1, z1, c, x1, y1, z0, c);
        quad(vc, m, x0, y1, z0, c, x1, y1, z0, c, x1, y1, z1, c, x0, y1, z1, c);
        quad(vc, m, x0, y0, z0, c, x1, y0, z0, c, x1, y0, z1, c, x0, y0, z1, c);
    }

    private static float[] lerp(float[] a, float[] b, float t) {
        return new float[]{
                a[0] + (b[0] - a[0]) * t,
                a[1] + (b[1] - a[1]) * t,
                a[2] + (b[2] - a[2]) * t
        };
    }

    @Override
    protected int getBlockLightLevel(ApprenticeDoorEntity entity, net.minecraft.core.BlockPos blockPos) {
        return 15; // Always fully lit for ethereal effect
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull ApprenticeDoorEntity entity) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/apprentice_door/apprentice_door.png");
    }
}
