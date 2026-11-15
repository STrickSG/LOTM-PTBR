package de.jakob.lotm.entity.client.ability_entities.death_pathway.underworld_gate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.client.ability_entities.vfx.VfxGeo;
import de.jakob.lotm.entity.client.ability_entities.vfx.VfxRenderTypes;
import de.jakob.lotm.entity.custom.ability_entities.death_pathway.UnderworldGateEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

public class UnderworldGateRenderer extends EntityRenderer<UnderworldGateEntity> {

    private final UnderworldGateModel<UnderworldGateEntity> model;
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/underworld_gate/underworld_gate_v3.png");
    private static final ResourceLocation GLOW_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/underworld_gate/underworld_gate_v3_glow.png");

    private static final ResourceLocation SOFT_TEX =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/twilight_visual/hurricane_of_light.png");
    private static final float SOFT_U0 = 0, SOFT_V0 = 0, SOFT_U1 = 32 / 256F, SOFT_V1 = 32 / 128F;

    private static final float GROUND_Y = 0.62F;
    private static final float PX = 1 / 16F;
    private static final float DOOR_HALF = 22 * PX;
    private static final float DOOR_BOTTOM = GROUND_Y + 5 * PX;
    private static final float DOOR_TOP = GROUND_Y + 66 * PX;
    private static final float INTERIOR_Z = -2.8F * PX;
    private static final float STEP_TOP = GROUND_Y + 3 * PX;
    private static final float SLAB_TOP = GROUND_Y + 2 * PX;
    private static final float LAMP_X = 29 * PX, LAMP_Y = GROUND_Y + 45 * PX, LAMP_Z = 14 * PX;

    private static final int MIST = 18;
    private static final float[] M_X = new float[MIST];
    private static final float[] M_OFFSET = new float[MIST];
    private static final float[] M_PERIOD = new float[MIST];
    private static final float[] M_SPREAD = new float[MIST];
    private static final float[] M_SIZE = new float[MIST];

    private static final int SOULS = 9;
    private static final float[] S_ANGLE = new float[SOULS];
    private static final float[] S_RADIUS = new float[SOULS];
    private static final float[] S_OFFSET = new float[SOULS];
    private static final float[] S_PERIOD = new float[SOULS];
    private static final float[] S_HEIGHT = new float[SOULS];

    private static final int GUST = 12;
    private static final float[] G_ANGLE = new float[GUST];
    private static final float[] G_SPEED = new float[GUST];

    static {
        Random random = new Random(50117L);
        for (int i = 0; i < MIST; i++) {
            M_X[i] = (random.nextFloat() * 2 - 1) * 1.1F;
            M_OFFSET[i] = random.nextFloat();
            M_PERIOD[i] = 70 + random.nextFloat() * 50;
            M_SPREAD[i] = 0.6F + random.nextFloat() * 1.2F;
            M_SIZE[i] = 0.8F + random.nextFloat() * 0.6F;
        }
        for (int i = 0; i < SOULS; i++) {
            S_ANGLE[i] = Mth.PI * (0.18F + 0.64F * random.nextFloat());
            S_RADIUS[i] = 6 + random.nextFloat() * 4;
            S_OFFSET[i] = random.nextFloat();
            S_PERIOD[i] = 150 + random.nextFloat() * 90;
            S_HEIGHT[i] = 1.45F + random.nextFloat() * 0.35F;
        }
        for (int i = 0; i < GUST; i++) {
            G_ANGLE[i] = Mth.PI * (0.05F + 0.9F * (i + random.nextFloat() * 0.6F) / GUST);
            G_SPEED[i] = 2.2F + random.nextFloat() * 1.8F;
        }
    }

    public UnderworldGateRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new UnderworldGateModel<>(context.bakeLayer(UnderworldGateModel.LAYER_LOCATION));
    }

    @Override
    public boolean shouldRender(UnderworldGateEntity entity, Frustum frustum, double x, double y, double z) {
        return entity.distanceToSqr(x, y, z) < 128 * 128;
    }

    @Override
    public void render(UnderworldGateEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {

        float ageInTicks = entity.tickCount + partialTicks;

        model.setupAnim(ageInTicks, entity.hasTentacles());

        poseStack.pushPose();
        poseStack.translate(0, GROUND_Y, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0f));

        this.model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
                OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        float open = doorOpen(ageInTicks);
        float glowAlpha = 0.35F + 0.65F * open * (0.85F + 0.15F * Mth.sin(ageInTicks * 0.05F));
        int glow = ((int) (255 * glowAlpha) << 24) | 0xFFFFFF;
        this.model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, glow);

        poseStack.popPose();

        renderEffects(entity, ageInTicks, poseStack, buffer);

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private static float doorOpen(float age) {
        return smooth(Mth.clamp((age - UnderworldGateModel.OPEN_START - 2) / 16.0F, 0, 1));
    }

    private void renderEffects(UnderworldGateEntity entity, float age, PoseStack poseStack, MultiBufferSource buffer) {
        UnderworldGateEntity.Mode mode = entity.getMode();
        float open = doorOpen(age);

        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Quaternionf toLocal = new Quaternionf().rotateY((float) Math.toRadians(entity.getYRot()));
        Vector3f left = toLocal.transform(new Vector3f(camera.getLeftVector()));
        Vector3f up = toLocal.transform(new Vector3f(camera.getUpVector()));
        Vector3f flatLeft = new Vector3f(left.x, 0, left.z);
        if (flatLeft.lengthSquared() < 1.0E-4F) flatLeft.set(1, 0, 0);
        flatLeft.normalize();

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        PoseStack.Pose pose = poseStack.last();

        VertexConsumer soft = buffer.getBuffer(RenderType.entityTranslucent(SOFT_TEX));
        float stain = easeOut(Mth.clamp(age / 30.0F, 0, 1));
        if (stain > 0) {
            flatSoft(soft, pose, -0.6F, GROUND_Y + 0.005F, 1.1F, 3.4F * stain, VfxGeo.argb(0.55F, 0.02F, 0.02F, 0.03F));
            flatSoft(soft, pose, 0.9F, GROUND_Y + 0.008F, 0.3F, 2.8F * stain, VfxGeo.argb(0.45F, 0.02F, 0.03F, 0.03F));
            flatSoft(soft, pose, 0.1F, GROUND_Y + 0.011F, 2.4F, 2.4F * stain, VfxGeo.argb(0.35F, 0.03F, 0.03F, 0.04F));
        }

        if (open > 0) renderMist(soft, pose, age, open);

        renderGust(soft, pose, age, left, up);

        if (mode != UnderworldGateEntity.Mode.TENTACLES) {
            float souls = Mth.clamp((age - UnderworldGateModel.OPEN_END) / 30.0F, 0, 1);
            if (souls > 0) renderSouls(soft, pose, age, souls, flatLeft);
        } else if (age > UnderworldGateModel.TENTACLE_START) {
            float k = Mth.clamp((age - UnderworldGateModel.TENTACLE_START) / 20.0F, 0, 1);
            float throb = 0.85F + 0.15F * Mth.sin(age * 0.09F);
            flatSoft(soft, pose, 0, SLAB_TOP + 0.01F, 1.2F, 2.2F * k * throb, VfxGeo.argb(0.5F * k, 0.04F, 0.01F, 0.03F));
        }

        VertexConsumer glow = buffer.getBuffer(VfxRenderTypes.GLOW);
        renderLamps(glow, pose, age, left, up);
        if (open > 0) {
            float strength = (mode == UnderworldGateEntity.Mode.GATE ? 1.3F : 1.0F) * open;
            renderInterior(glow, pose, age, strength);
        }

        poseStack.popPose();
    }

    private static void renderLamps(VertexConsumer c, PoseStack.Pose p, float age, Vector3f left, Vector3f up) {
        float lit = Mth.clamp((age - 12) / 8.0F, 0, 1);
        if (lit <= 0) return;
        for (int side = -1; side <= 1; side += 2) {
            float seed = side < 0 ? 0 : 3.1F;
            float f = 0.12F * Mth.sin(age * 0.53F + seed) + 0.07F * Mth.sin(age * 1.31F + seed * 2);
            float x = side * LAMP_X;
            float y = LAMP_Y - 2 * PX;
            VfxGeo.glow(c, p, x, y, LAMP_Z, 0.22F * (1 + f), VfxGeo.argb(0.45F * lit, 0.95F, 0.93F, 0.85F), left, up);
            VfxGeo.glow(c, p, x, y, LAMP_Z, 0.95F * (1 + f * 0.5F), VfxGeo.argb(0.07F * lit, 0.75F, 0.8F, 0.82F), left, up);
        }
    }

    private static void renderInterior(VertexConsumer c, PoseStack.Pose p, float age, float strength) {
        float breath = 0.85F + 0.1F * Mth.sin(age * 0.045F) + 0.05F * Mth.sin(age * 0.17F);
        float z = INTERIOR_Z;
        float vanishY = DOOR_BOTTOM + 1.25F;

        VfxGeo.disc(c, p, 0, vanishY, z, 1.25F, 0, 0, 0, 0.55F, 0, 1.0F,
                VfxGeo.argb(0.22F * strength * breath, 0.62F, 0.7F, 0.76F), VfxGeo.argb(0, 0.3F, 0.35F, 0.4F), 24);
        VfxGeo.disc(c, p, 0, vanishY - 0.1F, z, 0.5F, 0, 0, 0, 0.18F, 0, 1.0F,
                VfxGeo.argb(0.3F * strength * breath, 0.85F, 0.88F, 0.88F), VfxGeo.argb(0, 0.6F, 0.65F, 0.7F), 16);

        int steps = 9;
        for (int k = 0; k < steps; k++) {
            float d = k / (float) steps;
            float persp = 1 - 1 / (1 + k * 0.42F);
            float y = DOOR_BOTTOM + 0.04F + persp * (vanishY - DOOR_BOTTOM - 0.15F);
            float half = DOOR_HALF * (1 - persp * 0.7F);
            float thick = 0.05F * (1 - persp * 0.7F);
            float a = 0.2F * strength * breath * (0.35F + 0.65F * d);
            int col = VfxGeo.argb(a, 0.6F, 0.66F, 0.7F);
            quad(c, p, -half, y, half, y + thick, z, col, col & 0xFFFFFF);
        }
        quad(c, p, -DOOR_HALF, DOOR_BOTTOM, DOOR_HALF, DOOR_BOTTOM + 0.6F, z,
                VfxGeo.argb(0.1F * strength * breath, 0.55F, 0.62F, 0.68F), 0);
    }

    private static void renderMist(VertexConsumer c, PoseStack.Pose p, float age, float open) {
        float t0 = age - UnderworldGateModel.OPEN_START;
        for (int i = 0; i < MIST; i++) {
            float t = ((t0 / M_PERIOD[i]) + M_OFFSET[i]) % 1.0F;
            float zPos = 0.05F + t * 3.6F;
            float x = M_X[i] * (1 + t * M_SPREAD[i]);
            float drop = smooth(Mth.clamp((zPos - 0.55F) / 0.5F, 0, 1));
            float y = Mth.lerp(drop, DOOR_BOTTOM + 0.03F, SLAB_TOP + 0.03F) + i * 0.003F;
            float fadeIn = Mth.clamp(t / 0.15F, 0, 1);
            float alpha = 0.2F * open * fadeIn * (1 - t) * (1 - t);
            if (alpha < 0.01F) continue;
            float size = M_SIZE[i] * (0.5F + 1.5F * t);
            flatSoft(c, p, x, y, zPos, size, VfxGeo.argb(alpha, 0.66F, 0.71F, 0.74F));
        }
    }

    private static void renderGust(VertexConsumer c, PoseStack.Pose p, float age, Vector3f left, Vector3f up) {
        float g = (age - UnderworldGateModel.OPEN_START - 3) / 24.0F;
        if (g > 0 && g < 1) {
            float travel = easeOut(g);
            float alpha = 0.32F * (1 - g) * (1 - g) * Mth.clamp(g * 6, 0, 1);
            for (int i = 0; i < GUST; i++) {
                float r = 0.6F + G_SPEED[i] * travel;
                float x = Mth.cos(G_ANGLE[i]) * r;
                float z = 0.4F + Mth.sin(G_ANGLE[i]) * r;
                flatSoft(c, p, x, SLAB_TOP + 0.04F + i * 0.002F, z, 0.7F + 1.3F * travel, VfxGeo.argb(alpha, 0.42F, 0.4F, 0.38F));
            }
        }
        float land = (age - 16) / 22.0F;
        if (land > 0 && land < 1) {
            float alpha = 0.3F * (1 - land) * Mth.clamp(land * 8, 0, 1);
            for (int i = 0; i < 6; i++) {
                float x = -2.2F + i * 0.88F;
                float y = GROUND_Y + 68 * PX - land * (1.2F + 0.3F * (i % 3));
                billboard(c, p, x, y, -0.1F + 0.7F, 0.35F + land * 0.5F, 0.35F + land * 0.5F,
                        VfxGeo.argb(alpha, 0.45F, 0.43F, 0.41F), left, up);
            }
        }
    }

    private static void renderSouls(VertexConsumer c, PoseStack.Pose p, float age, float souls, Vector3f flatLeft) {
        Vector3f worldUp = new Vector3f(0, 1, 0);
        for (int i = 0; i < SOULS; i++) {
            float t = ((age / S_PERIOD[i]) + S_OFFSET[i]) % 1.0F;
            float walk = smooth(t);
            float sx = Mth.cos(S_ANGLE[i]) * S_RADIUS[i];
            float sz = Mth.sin(S_ANGLE[i]) * S_RADIUS[i];
            float ex = (i % 3 - 1) * 0.4F;
            float ez = 0.15F;
            float sway = 0.12F * Mth.sin(age * 0.05F + i * 2.1F) * (1 - walk);
            float x = Mth.lerp(walk, sx, ex) + sway;
            float z = Mth.lerp(walk, sz, ez);
            float descend = smooth(Mth.clamp((t - 0.82F) / 0.18F, 0, 1));
            float h = S_HEIGHT[i];
            float y = SLAB_TOP + h * 0.5F - descend * h * 0.9F;
            float alpha = 0.16F * souls * Mth.clamp(t / 0.2F, 0, 1) * (1 - descend);
            if (alpha < 0.01F) continue;
            billboard(c, p, x, y, z, 0.42F, h, VfxGeo.argb(alpha, 0.78F, 0.83F, 0.85F), flatLeft, worldUp);
            billboard(c, p, x, y + h * 0.12F, z, 0.2F, h * 0.55F, VfxGeo.argb(alpha * 0.8F, 0.88F, 0.91F, 0.92F), flatLeft, worldUp);
        }
    }

    private static void quad(VertexConsumer c, PoseStack.Pose p, float x0, float y0, float x1, float y1, float z,
                             int bottom, int top) {
        c.addVertex(p, x0, y0, z).setColor(bottom);
        c.addVertex(p, x1, y0, z).setColor(bottom);
        c.addVertex(p, x1, y1, z).setColor(top);
        c.addVertex(p, x0, y1, z).setColor(top);
    }

    private static void flatSoft(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float half, int color) {
        int light = LightTexture.FULL_BRIGHT;
        vertex(c, p, x - half, y, z - half, SOFT_U0, SOFT_V0, color, light);
        vertex(c, p, x - half, y, z + half, SOFT_U0, SOFT_V1, color, light);
        vertex(c, p, x + half, y, z + half, SOFT_U1, SOFT_V1, color, light);
        vertex(c, p, x + half, y, z - half, SOFT_U1, SOFT_V0, color, light);
    }

    private static void billboard(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float width, float height,
                                  int color, Vector3f left, Vector3f up) {
        int light = LightTexture.FULL_BRIGHT;
        float lx = left.x * width * 0.5F, ly = left.y * width * 0.5F, lz = left.z * width * 0.5F;
        float ux = up.x * height * 0.5F, uy = up.y * height * 0.5F, uz = up.z * height * 0.5F;
        vertex(c, p, x + lx - ux, y + ly - uy, z + lz - uz, SOFT_U0, SOFT_V1, color, light);
        vertex(c, p, x - lx - ux, y - ly - uy, z - lz - uz, SOFT_U1, SOFT_V1, color, light);
        vertex(c, p, x - lx + ux, y - ly + uy, z - lz + uz, SOFT_U1, SOFT_V0, color, light);
        vertex(c, p, x + lx + ux, y + ly + uy, z + lz + uz, SOFT_U0, SOFT_V0, color, light);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float u, float v, int color, int light) {
        c.addVertex(p, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(p, 0, 1, 0);
    }

    private static float easeOut(float t) {
        float u = 1 - t;
        return 1 - u * u * u;
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    @Override
    protected int getBlockLightLevel(UnderworldGateEntity entity, BlockPos blockPos) {
        return 15;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull UnderworldGateEntity entity) {
        return TEXTURE;
    }
}
