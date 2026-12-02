package de.jakob.lotm.rendering.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Drawn in head model pixels (y down, face at z = -4, hat layer at ±4.5), so everything sits just outside the hat layer. */
public final class ChainGlassesRenderer {

    private static final float LENS_X = 2.0f, LENS_Y = -3.5f;
    private static final float LENS_RX = 1.55f, LENS_RY = 1.38f;
    private static final float RIM = 0.1f;
    private static final float FRONT_Z = -4.8f, BACK_Z = -4.64f;
    private static final float GLASS_Z = -4.72f;
    private static final float ARM_X = 4.72f;
    private static final int RIM_SEGMENTS = 28;

    private static final float[] GOLD = {0.93f, 0.74f, 0.34f};

    private ChainGlassesRenderer() {
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, ModelPart head,
                              int light, float age, float limbSwing, float limbSwingAmount) {
        int overlay = OverlayTexture.NO_OVERLAY;
        pose.pushPose();
        head.translateAndRotate(pose);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        PoseStack.Pose p = pose.last();

        VertexConsumer metal = buffers.getBuffer(CosmeticDraw.solid());
        for (int side = -1; side <= 1; side += 2) {
            rim(p, metal, side * LENS_X, light, overlay);
            frameSide(p, metal, side, light, overlay);
        }
        bridge(p, metal, light, overlay);

        // the chain hangs with gravity: world down expressed in head space (head pitch only, yaw keeps it vertical)
        Vector3f down = new Vector3f(0, Mth.cos(head.xRot), -Mth.sin(head.xRot));
        float sway = Mth.sin(age * 0.09f) * 0.35f + Mth.sin(limbSwing * 0.6662f * 2f) * 0.55f * limbSwingAmount;
        float bounce = Math.abs(Mth.sin(limbSwing * 0.6662f)) * 0.35f * limbSwingAmount;
        for (int side = -1; side <= 1; side += 2) {
            Vector3f from = new Vector3f(side * (ARM_X + 0.24f), -3.62f, -4.5f);
            Vector3f to = new Vector3f(side * (ARM_X + 0.24f), -3.0f, 1.75f);
            Vector3f control = new Vector3f(from).add(to).mul(0.5f).add(new Vector3f(down).mul(5.2f + bounce)).add(0, 0, sway * side);
            CosmeticDraw.chain(p, metal, from, to, control, new Vector3f(side, 0, 0), 0.34f, 0.08f, 0.035f, GOLD, light, overlay);
        }

        VertexConsumer glass = buffers.getBuffer(CosmeticDraw.glass());
        for (int side = -1; side <= 1; side += 2) lens(p, glass, side * LENS_X, light, overlay);
        pose.popPose();
    }

    private static float ex(float cx, float angle, float grow) {
        return cx + Mth.cos(angle) * (LENS_RX + grow);
    }

    private static float ey(float angle, float grow) {
        return LENS_Y + Mth.sin(angle) * (LENS_RY + grow);
    }

    private static void rim(PoseStack.Pose p, VertexConsumer vc, float cx, int light, int overlay) {
        float highlight = cx < 0 ? Mth.PI * 1.25f : Mth.PI * 1.75f;
        for (int i = 0; i < RIM_SEGMENTS; i++) {
            float a0 = Mth.TWO_PI * i / RIM_SEGMENTS, a1 = Mth.TWO_PI * (i + 1) / RIM_SEGMENTS;
            float am = (a0 + a1) * 0.5f;
            float k = 0.86f + 0.3f * (float) Math.pow(Math.max(0, Mth.cos(am - highlight)), 2);
            int argb = CosmeticDraw.argb(GOLD[0] * k, GOLD[1] * k, GOLD[2] * k, 1f);
            float ox0 = ex(cx, a0, RIM), oy0 = ey(a0, RIM), ox1 = ex(cx, a1, RIM), oy1 = ey(a1, RIM);
            float ix0 = ex(cx, a0, -RIM), iy0 = ey(a0, -RIM), ix1 = ex(cx, a1, -RIM), iy1 = ey(a1, -RIM);
            float nx = Mth.cos(am), ny = Mth.sin(am);
            CosmeticDraw.quad(p, vc, ix0, iy0, FRONT_Z, ox0, oy0, FRONT_Z, ox1, oy1, FRONT_Z, ix1, iy1, FRONT_Z, 0, 0, -1, argb, light, overlay);
            CosmeticDraw.quad(p, vc, ix0, iy0, BACK_Z, ix1, iy1, BACK_Z, ox1, oy1, BACK_Z, ox0, oy0, BACK_Z, 0, 0, 1, argb, light, overlay);
            CosmeticDraw.quad(p, vc, ox0, oy0, FRONT_Z, ox0, oy0, BACK_Z, ox1, oy1, BACK_Z, ox1, oy1, FRONT_Z, nx, ny, 0, argb, light, overlay);
            CosmeticDraw.quad(p, vc, ix0, iy0, FRONT_Z, ix1, iy1, FRONT_Z, ix1, iy1, BACK_Z, ix0, iy0, BACK_Z, -nx, -ny, 0, argb, light, overlay);
        }
    }

    private static void bridge(PoseStack.Pose p, VertexConsumer vc, int light, int overlay) {
        int argb = CosmeticDraw.argb(GOLD, 1f);
        float startX = LENS_X - LENS_RX - RIM * 0.5f;
        Vector3f prev = null;
        Vector3f side = new Vector3f(0, 0, 1);
        for (int i = 0; i <= 6; i++) {
            float u = i / 6f;
            float x = Mth.lerp(u, -startX, startX);
            float y = -3.95f - 0.38f * Mth.sin(u * Mth.PI);
            Vector3f cur = new Vector3f(x, y, (FRONT_Z + BACK_Z) * 0.5f);
            if (prev != null) CosmeticDraw.bar(p, vc, prev, cur, side, 0.075f, 0.07f, argb, light, overlay);
            prev = cur;
        }
    }

    private static void frameSide(PoseStack.Pose p, VertexConsumer vc, int side, int light, int overlay) {
        int argb = CosmeticDraw.argb(GOLD, 1f);
        int dark = CosmeticDraw.argb(GOLD[0] * 0.8f, GOLD[1] * 0.8f, GOLD[2] * 0.8f, 1f);
        float lensEdge = LENS_X + LENS_RX;
        float x1 = side > 0 ? lensEdge : -(ARM_X + 0.12f), x2 = side > 0 ? ARM_X + 0.12f : -lensEdge;
        CosmeticDraw.box(p, vc, x1, -3.81f, FRONT_Z, x2, -3.63f, BACK_Z, argb, light, overlay);
        CosmeticDraw.cube(p, vc, side * (ARM_X + 0.05f), -3.72f, -4.58f, 0.11f, 0.14f, 0.11f, dark, light, overlay);
        Vector3f front = new Vector3f(side * ARM_X, -3.72f, -4.62f);
        Vector3f ear = new Vector3f(side * ARM_X, -3.35f, 1.0f);
        CosmeticDraw.bar(p, vc, front, ear, new Vector3f(0, 1, 0), 0.08f, 0.055f, argb, light, overlay);
        Vector3f hook = new Vector3f(side * ARM_X, -2.4f, 2.05f);
        CosmeticDraw.bar(p, vc, ear, hook, new Vector3f(0, 0, 1), 0.055f, 0.08f, argb, light, overlay);
    }

    private static void lens(PoseStack.Pose p, VertexConsumer vc, float cx, int light, int overlay) {
        int tint = CosmeticDraw.argb(0.86f, 0.93f, 1f, 0.16f);
        for (int i = 0; i < RIM_SEGMENTS; i++) {
            float a0 = Mth.TWO_PI * i / RIM_SEGMENTS, a1 = Mth.TWO_PI * (i + 1) / RIM_SEGMENTS;
            float x0 = ex(cx, a0, 0), y0 = ey(a0, 0), x1 = ex(cx, a1, 0), y1 = ey(a1, 0);
            CosmeticDraw.quad(p, vc, cx, LENS_Y, GLASS_Z, x0, y0, GLASS_Z, x1, y1, GLASS_Z, x1, y1, GLASS_Z, 0, 0, -1, tint, light, overlay);
        }
        int glint = CosmeticDraw.argb(1f, 1f, 1f, 0.55f);
        float z = GLASS_Z - 0.03f;
        glintStroke(p, vc, cx - 0.95f, LENS_Y - 0.15f, cx - 0.2f, LENS_Y - 0.9f, 0.13f, z, glint, light, overlay);
        glintStroke(p, vc, cx - 0.45f, LENS_Y + 0.25f, cx + 0.05f, LENS_Y - 0.25f, 0.08f, z, glint, light, overlay);
    }

    private static void glintStroke(PoseStack.Pose p, VertexConsumer vc, float x0, float y0, float x1, float y1, float w, float z,
                                    int argb, int light, int overlay) {
        float dx = x1 - x0, dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        float nx = -dy / len * w, ny = dx / len * w;
        CosmeticDraw.quad(p, vc, x0 - nx, y0 - ny, z, x1 - nx, y1 - ny, z, x1 + nx, y1 + ny, z, x0 + nx, y0 + ny, z, 0, 0, -1, argb, light, overlay);
    }
}
