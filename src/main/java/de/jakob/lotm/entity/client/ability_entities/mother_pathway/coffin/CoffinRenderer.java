package de.jakob.lotm.entity.client.ability_entities.mother_pathway.coffin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.mother_pathway.CoffinEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class CoffinRenderer extends EntityRenderer<CoffinEntity> {
    private static final ResourceLocation WOOD = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/coffin/mother_coffin.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/coffin/mother_coffin_glow.png");

    private static final float LENGTH = 2.4f, HEAD = .42f, SHOULDER = .64f, FOOT = .36f, SHOULDER_AT = .3f;
    private static final float HEIGHT = .56f, LID = .12f, FLOOR = -.95f;
    private static final float[][] PROFILE = profile();

    private static final int RISE_TICKS = 8, CLOSE_TICKS = 8;

    public CoffinRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.9f;
    }

    private static float[][] profile() {
        float half = LENGTH / 2, shoulderZ = half - LENGTH * SHOULDER_AT;
        return new float[][]{{-HEAD, half}, {HEAD, half}, {SHOULDER, shoulderZ}, {FOOT, -half}, {-FOOT, -half}, {-SHOULDER, shoulderZ}};
    }

    @Override
    public void render(@NotNull CoffinEntity entity, float entityYaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTicks;
        float rise = Mth.clamp(age / RISE_TICKS, 0, 1);
        rise = 1 - (1 - rise) * (1 - rise);
        float close = Mth.clamp((age - RISE_TICKS) / CLOSE_TICKS, 0, 1);
        float lidAngle = 105f * (1 - close * close);
        float bob = close >= 1 ? .04f * Mth.sin(age * .08f) : 0;
        float glow = close >= 1 ? .55f + .45f * Mth.sin(age * .12f) : close * .5f;

        poseStack.pushPose();
        poseStack.translate(0, FLOOR - 1.1f * (1 - rise) + bob, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));

        int g = (int) (255 * Mth.clamp(glow, 0, 1));

        poseStack.pushPose();
        poseStack.translate(SHOULDER, HEIGHT, 0);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-lidAngle));
        poseStack.translate(-SHOULDER, 0, 0);
        PoseStack.Pose lidPose = poseStack.last().copy();
        poseStack.popPose();

        VertexConsumer wood = buffer.getBuffer(RenderType.entityCutoutNoCull(WOOD));
        drawBody(poseStack.last(), wood, packedLight);
        drawLid(lidPose, wood, packedLight);

        VertexConsumer light = buffer.getBuffer(RenderType.eyes(GLOW));
        drawPrism(poseStack.last(), light, 0xF000F0, 0, HEIGHT, 1.002f, g, true);
        drawLidGlow(lidPose, light, g);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private static void drawBody(PoseStack.Pose pose, VertexConsumer vc, int light) {
        drawPrism(pose, vc, light, 0, HEIGHT, 1f, 255, false);
        drawCap(pose, vc, light, 0, false, 32, 0);
        drawCap(pose, vc, light, .06f, true, 32, 0);
        drawWalls(pose, vc, light, .06f, HEIGHT, .9f, true, 255, false);
    }

    private static void drawLid(PoseStack.Pose pose, VertexConsumer vc, int light) {
        drawCap(pose, vc, light, LID, true, 0, 0);
        drawCap(pose, vc, light, 0, false, 32, 0);
        drawWalls(pose, vc, light, 0, LID, 1.02f, false, 255, false);
    }

    private static void drawLidGlow(PoseStack.Pose pose, VertexConsumer vc, int g) {
        drawCap(pose, vc, 0xF000F0, LID + .002f, true, 0, 0, g);
    }

    private static void drawPrism(PoseStack.Pose pose, VertexConsumer vc, int light, float y0, float y1, float scale, int alpha, boolean glow) {
        drawWalls(pose, vc, light, y0, y1, scale, false, alpha, glow);
    }

    private static void drawWalls(PoseStack.Pose pose, VertexConsumer vc, int light, float y0, float y1, float scale, boolean inward,
                                  int alpha, boolean glow) {
        float perimeter = 0;
        float[] lengths = new float[PROFILE.length];
        for (int i = 0; i < PROFILE.length; i++) {
            float[] a = PROFILE[i], b = PROFILE[(i + 1) % PROFILE.length];
            lengths[i] = Mth.sqrt((b[0] - a[0]) * (b[0] - a[0]) + (b[1] - a[1]) * (b[1] - a[1]));
            perimeter += lengths[i];
        }
        float u = 0;
        float v0 = 48 / 64f, v1 = 64 / 64f;
        for (int i = 0; i < PROFILE.length; i++) {
            float[] a = PROFILE[i], b = PROFILE[(i + 1) % PROFILE.length];
            float ax = a[0] * scale, az = a[1] * scale, bx = b[0] * scale, bz = b[1] * scale;
            float u0 = u / perimeter, u1 = (u + lengths[i]) / perimeter;
            u += lengths[i];
            float nx = bz - az, nz = -(bx - ax);
            float len = Mth.sqrt(nx * nx + nz * nz);
            nx /= len;
            nz /= len;
            if (inward) {
                nx = -nx;
                nz = -nz;
                quad(pose, vc, light, bx, y0, bz, ax, y0, az, ax, y1, az, bx, y1, bz, u1, v1, u0, v1, u0, v0, u1, v0, nx, 0, nz, alpha);
            } else {
                quad(pose, vc, light, ax, y0, az, bx, y0, bz, bx, y1, bz, ax, y1, az, u0, v1, u1, v1, u1, v0, u0, v0, nx, 0, nz, alpha);
            }
        }
    }

    private static void drawCap(PoseStack.Pose pose, VertexConsumer vc, int light, float y, boolean up, int uPx, int vPx) {
        drawCap(pose, vc, light, y, up, uPx, vPx, 255);
    }

    private static void drawCap(PoseStack.Pose pose, VertexConsumer vc, int light, float y, boolean up, int uPx, int vPx, int alpha) {
        int[][] quads = {{0, 1, 2, 5}, {5, 2, 3, 4}};
        for (int[] q : quads) {
            float[][] p = new float[4][];
            for (int k = 0; k < 4; k++) p[k] = PROFILE[up ? q[k] : q[3 - k]];
            quad(pose, vc, light,
                    p[0][0], y, p[0][1], p[1][0], y, p[1][1], p[2][0], y, p[2][1], p[3][0], y, p[3][1],
                    capU(p[0][0], uPx), capV(p[0][1], vPx), capU(p[1][0], uPx), capV(p[1][1], vPx),
                    capU(p[2][0], uPx), capV(p[2][1], vPx), capU(p[3][0], uPx), capV(p[3][1], vPx),
                    0, up ? 1 : -1, 0, alpha);
        }
    }

    private static float capU(float x, int uPx) {
        return (uPx + (x / (SHOULDER * 2) + .5f) * 32) / 64f;
    }

    private static float capV(float z, int vPx) {
        return (vPx + (.5f - z / LENGTH) * 48) / 64f;
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer vc, int light,
                             float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1, float u2, float v2, float u3, float v3,
                             float nx, float ny, float nz, int alpha) {
        Matrix4f m = pose.pose();
        Vector3f n = pose.normal().transform(new Vector3f(nx, ny, nz));
        vertex(vc, m, x0, y0, z0, u0, v0, n, light, alpha);
        vertex(vc, m, x1, y1, z1, u1, v1, n, light, alpha);
        vertex(vc, m, x2, y2, z2, u2, v2, n, light, alpha);
        vertex(vc, m, x3, y3, z3, u3, v3, n, light, alpha);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, Vector3f n, int light, int alpha) {
        vc.addVertex(m, x, y, z).setColor(alpha, alpha, alpha, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull CoffinEntity entity) {
        return WOOD;
    }
}
