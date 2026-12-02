package de.jakob.lotm.rendering.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class RavenCompanionRenderer {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/cosmetics/raven.png");

    /** Eye centre in raven head pixels (head box: x ±1.8, y -3.3..0.1, z -2.3..1.1, eye in the middle of each side). */
    private static final float HEAD_SIDE = 1.8f, EYE_Y = -1.6f, EYE_Z = -0.6f;
    private static final float MONOCLE_R = 1.1f, MONOCLE_RIM = 0.16f;
    private static final float[] GOLD = {0.95f, 0.76f, 0.34f};
    private static final int RIM_SEGMENTS = 20;

    private RavenCompanionRenderer() {
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, ModelPart playerBody,
                              CosmeticRavenModel raven, int light, float age, float limbSwing, float limbSwingAmount) {
        float t = age / 20f;
        float seed = (player.getUUID().getMostSignificantBits() & 0xFFFF) / 911f;
        animate(raven, t, seed, limbSwing, limbSwingAmount);
        int overlay = OverlayTexture.NO_OVERLAY;
        boolean armor = !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();

        pose.pushPose();
        playerBody.translateAndRotate(pose);
        pose.translate(5.9f / 16f, (armor ? -1.05f : -0.02f) / 16f, 0.35f / 16f);
        pose.mulPose(Axis.YP.rotation(-0.32f));
        pose.scale(0.85f, 0.85f, 0.85f);
        raven.root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay);

        VertexConsumer metal = buffers.getBuffer(CosmeticDraw.solid());
        pose.pushPose();
        raven.body.translateAndRotate(pose);
        pose.pushPose();
        raven.head.translateAndRotate(pose);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        PoseStack.Pose headPose = pose.last();
        if (blinking(t, seed)) {
            int lid = CosmeticDraw.argb(0.11f, 0.1f, 0.15f, 1f);
            for (int side = -1; side <= 1; side += 2) {
                CosmeticDraw.cube(headPose, metal, side * (HEAD_SIDE + 0.03f), EYE_Y, EYE_Z, 0.03f, 0.9f, 0.9f, lid, light, overlay);
            }
        }
        monocleRim(headPose, metal, light, overlay);
        pose.popPose();

        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Vector3f anchor = new Matrix4f()
                .translate(raven.head.x, raven.head.y, raven.head.z)
                .rotateZYX(raven.head.zRot, raven.head.yRot, raven.head.xRot)
                .transformPosition(new Vector3f(HEAD_SIDE + 0.24f, EYE_Y + MONOCLE_R, EYE_Z + 0.3f));
        Vector3f chest = new Vector3f(2.35f, -1.7f, -2.0f);
        Vector3f control = new Vector3f(anchor).add(chest).mul(0.5f).add(0.35f, 1.6f + 0.15f * Mth.sin(t * 2.1f), 0);
        CosmeticDraw.chain(pose.last(), metal, anchor, chest, control, new Vector3f(1, 0, 0), 0.3f, 0.075f, 0.035f, GOLD, light, overlay);
        pose.popPose();

        pose.pushPose();
        raven.body.translateAndRotate(pose);
        raven.head.translateAndRotate(pose);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        monocleGlass(pose.last(), buffers.getBuffer(CosmeticDraw.glass()), light, overlay);
        pose.popPose();
        pose.popPose();
    }

    private static void animate(CosmeticRavenModel raven, float t, float seed, float limbSwing, float limbSwingAmount) {
        raven.root.getAllParts().forEach(ModelPart::resetPose);

        float tt = t / 2.6f + CosmeticDraw.hash(seed);
        int k = Mth.floor(tt);
        float u = tt - k;
        float e = CosmeticDraw.smooth(0f, 0.08f, u);
        raven.head.yRot = Mth.lerp(e, lookYaw(k - 1, seed), lookYaw(k, seed));
        raven.head.zRot = Mth.lerp(e, lookTilt(k - 1, seed), lookTilt(k, seed));
        if (CosmeticDraw.hash(k * 5.3f + seed) < 0.3f) {
            float nod = (u - 0.55f) / 0.12f;
            if (nod > 0 && nod < 1) raven.head.xRot += 0.42f * Mth.sin(nod * Mth.PI);
        }

        float breath = Mth.sin(t * 2.6f);
        raven.body.yScale = 1f + 0.03f * breath;
        raven.body.xScale = 1f + 0.018f * Mth.sin(t * 2.6f + 0.5f);
        raven.body.zScale = raven.body.xScale;

        float window = 8.5f;
        float wt = t / window + CosmeticDraw.hash(seed * 3f);
        int wk = Mth.floor(wt);
        float into = (wt - wk) * window;
        float lift = 0;
        if (CosmeticDraw.hash(wk + seed * 1.7f) < 0.65f && into < 0.7f) {
            lift = 0.55f * Mth.sin(into / 0.7f * Mth.PI) + 0.1f * Mth.sin(into * 45f) * Mth.sin(into / 0.7f * Mth.PI);
        }
        raven.wing_l.zRot -= lift;
        raven.wing_r.zRot += lift;
        raven.body.y -= lift * 0.35f;
        raven.tail.xRot += 0.08f * Mth.sin(t * 1.3f) + 0.3f * lift;
        raven.tuft.xRot += 0.1f * Mth.sin(t * 3.1f);

        raven.body.zRot = 0.08f * Mth.sin(limbSwing * 0.6662f) * limbSwingAmount;
        raven.body.xRot = -0.06f * limbSwingAmount;
    }

    private static float lookYaw(int k, float seed) {
        return (CosmeticDraw.hash(k * 1.7f + seed) - 0.45f) * 1.6f;
    }

    private static float lookTilt(int k, float seed) {
        return CosmeticDraw.hash(k * 2.9f + seed) < 0.3f ? (CosmeticDraw.hash(k * 4.1f + seed) - 0.5f) * 0.8f : 0f;
    }

    private static boolean blinking(float t, float seed) {
        float period = 4.3f;
        float u = CosmeticDraw.frac(t / period + CosmeticDraw.hash(seed * 5f)) * period;
        return u < 0.13f || (u > 0.32f && u < 0.42f && CosmeticDraw.hash(Mth.floor(t / period) + seed) < 0.3f);
    }

    private static void monocleRim(PoseStack.Pose p, VertexConsumer vc, int light, int overlay) {
        float inner = HEAD_SIDE + 0.12f, outer = HEAD_SIDE + 0.34f;
        for (int i = 0; i < RIM_SEGMENTS; i++) {
            float a0 = Mth.TWO_PI * i / RIM_SEGMENTS, a1 = Mth.TWO_PI * (i + 1) / RIM_SEGMENTS;
            float am = (a0 + a1) * 0.5f;
            float k = 0.86f + 0.3f * (float) Math.pow(Math.max(0, Mth.cos(am - Mth.PI * 1.3f)), 2);
            int argb = CosmeticDraw.argb(GOLD[0] * k, GOLD[1] * k, GOLD[2] * k, 1f);
            float ro = MONOCLE_R + MONOCLE_RIM, ri = MONOCLE_R - MONOCLE_RIM;
            float oy0 = EYE_Y + Mth.sin(a0) * ro, oz0 = EYE_Z + Mth.cos(a0) * ro, oy1 = EYE_Y + Mth.sin(a1) * ro, oz1 = EYE_Z + Mth.cos(a1) * ro;
            float iy0 = EYE_Y + Mth.sin(a0) * ri, iz0 = EYE_Z + Mth.cos(a0) * ri, iy1 = EYE_Y + Mth.sin(a1) * ri, iz1 = EYE_Z + Mth.cos(a1) * ri;
            float ny = Mth.sin(am), nz = Mth.cos(am);
            CosmeticDraw.quad(p, vc, outer, iy0, iz0, outer, oy0, oz0, outer, oy1, oz1, outer, iy1, iz1, 1, 0, 0, argb, light, overlay);
            CosmeticDraw.quad(p, vc, inner, iy0, iz0, inner, iy1, iz1, inner, oy1, oz1, inner, oy0, oz0, -1, 0, 0, argb, light, overlay);
            CosmeticDraw.quad(p, vc, inner, oy0, oz0, inner, oy1, oz1, outer, oy1, oz1, outer, oy0, oz0, 0, ny, nz, argb, light, overlay);
            CosmeticDraw.quad(p, vc, inner, iy0, iz0, outer, iy0, iz0, outer, iy1, iz1, inner, iy1, iz1, 0, -ny, -nz, argb, light, overlay);
        }
        int dark = CosmeticDraw.argb(GOLD[0] * 0.8f, GOLD[1] * 0.8f, GOLD[2] * 0.8f, 1f);
        CosmeticDraw.cube(p, vc, HEAD_SIDE + 0.24f, EYE_Y + MONOCLE_R + 0.12f, EYE_Z + 0.3f, 0.1f, 0.12f, 0.1f, dark, light, overlay);
    }

    private static void monocleGlass(PoseStack.Pose p, VertexConsumer vc, int light, int overlay) {
        float x = HEAD_SIDE + 0.26f;
        int tint = CosmeticDraw.argb(0.86f, 0.93f, 1f, 0.18f);
        for (int i = 0; i < RIM_SEGMENTS; i++) {
            float a0 = Mth.TWO_PI * i / RIM_SEGMENTS, a1 = Mth.TWO_PI * (i + 1) / RIM_SEGMENTS;
            float y0 = EYE_Y + Mth.sin(a0) * MONOCLE_R, z0 = EYE_Z + Mth.cos(a0) * MONOCLE_R;
            float y1 = EYE_Y + Mth.sin(a1) * MONOCLE_R, z1 = EYE_Z + Mth.cos(a1) * MONOCLE_R;
            CosmeticDraw.quad(p, vc, x, EYE_Y, EYE_Z, x, y0, z0, x, y1, z1, x, y1, z1, 1, 0, 0, tint, light, overlay);
        }
        int glint = CosmeticDraw.argb(1f, 1f, 1f, 0.6f);
        float gx = x + 0.02f;
        CosmeticDraw.quad(p, vc, gx, EYE_Y - 0.15f, EYE_Z - 0.75f, gx, EYE_Y - 0.75f, EYE_Z - 0.15f,
                gx, EYE_Y - 0.62f, EYE_Z - 0.02f, gx, EYE_Y - 0.02f, EYE_Z - 0.62f, 1, 0, 0, glint, light, overlay);
    }
}
