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
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/underworld_gate/underworld_gate_v2.png");
    private static final ResourceLocation GLOW_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/underworld_gate/underworld_gate_v2_glow.png");

    private static final ResourceLocation SOFT_TEX =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/twilight_visual/hurricane_of_light.png");
    private static final float SOFT_U0 = 0, SOFT_V0 = 0, SOFT_U1 = 32 / 256F, SOFT_V1 = 32 / 128F;

    private static final float GROUND_Y = 0.62F;
    private static final float VOID_Y = 3.0F;
    private static final float VOID_RX = 1.55F;
    private static final float VOID_RY = 2.05F;
    private static final float VOID_Z = 0.11F;

    private static final int WISPS = 34;
    private static final float[] W_ANGLE = new float[WISPS];
    private static final float[] W_RADIUS = new float[WISPS];
    private static final float[] W_OFFSET = new float[WISPS];
    private static final float[] W_PERIOD = new float[WISPS];
    private static final float[] W_SIZE = new float[WISPS];
    private static final float[] W_SWIRL = new float[WISPS];

    static {
        Random random = new Random(50117L);
        for (int i = 0; i < WISPS; i++) {
            W_ANGLE[i] = random.nextFloat() * Mth.TWO_PI;
            W_RADIUS[i] = 2.4F + random.nextFloat() * 2.6F;
            W_OFFSET[i] = random.nextFloat();
            W_PERIOD[i] = 45 + random.nextFloat() * 35;
            W_SIZE[i] = 0.18F + random.nextFloat() * 0.22F;
            W_SWIRL[i] = (0.6F + random.nextFloat() * 0.8F) * (random.nextBoolean() ? 1 : -1);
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

        float rise = easeOut(Mth.clamp(ageInTicks / 12.0F, 0, 1));

        poseStack.pushPose();
        poseStack.translate(0, GROUND_Y, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0f));

        this.model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
                OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        float pulse = 0.75F + 0.25F * Mth.sin(ageInTicks * 0.15F);
        int glow = ((int) (255 * pulse) << 24) | 0xFFFFFF;
        this.model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, glow);

        poseStack.popPose();

        renderEffects(entity, ageInTicks, rise, poseStack, buffer);

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private void renderEffects(UnderworldGateEntity entity, float age, float rise, PoseStack poseStack, MultiBufferSource buffer) {
        UnderworldGateEntity.Mode mode = entity.getMode();
        float open = smooth(Mth.clamp((age - UnderworldGateModel.OPEN_START - 2) / 16.0F, 0, 1));
        float breath = 0.8F + 0.2F * Mth.sin(age * 0.12F);

        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Quaternionf toLocal = new Quaternionf().rotateY((float) Math.toRadians(entity.getYRot()));
        Vector3f left = toLocal.transform(new Vector3f(camera.getLeftVector()));
        Vector3f up = toLocal.transform(new Vector3f(camera.getUpVector()));
        Vector3f look = toLocal.transform(new Vector3f(camera.getLookVector()));

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        PoseStack.Pose pose = poseStack.last();

        float poolRadius = 4.6F * easeOut(Mth.clamp(age / 26.0F, 0, 1)) * (0.97F + 0.03F * Mth.sin(age * 0.07F));
        VertexConsumer pool = buffer.getBuffer(RenderType.entityTranslucent(SOFT_TEX));
        softQuad(pool, pose, 0, GROUND_Y, 0.4F, poolRadius * 2.3F, VfxGeo.argb(0.9F, 0.0F, 0.0F, 0.02F));
        softQuad(pool, pose, 0, GROUND_Y + 0.02F, 0.4F, poolRadius * 1.4F, VfxGeo.argb(0.85F, 0.0F, 0.02F, 0.03F));

        VertexConsumer glow = buffer.getBuffer(VfxRenderTypes.GLOW);

        float runes = Mth.clamp((age - 12) / 18.0F, 0, 1) * breath;
        if (runes > 0) {
            int soul = VfxGeo.argb(0.55F * runes, 0.35F, 0.95F, 0.85F);
            int dim = VfxGeo.argb(0.3F * runes, 0.25F, 0.7F, 0.6F);
            float y = GROUND_Y + 0.04F;
            VfxGeo.flatRing(glow, pose, 0, y, 0.4F, 3.6F, 0.08F, dim, 64);
            for (int k = 0; k < 7; k++) {
                float start = age * 0.015F + k * Mth.TWO_PI / 7;
                VfxGeo.flatArc(glow, pose, 0, y, 0.4F, 3.25F, 0.1F, start, 0.55F, soul, 10);
            }
            for (int k = 0; k < 5; k++) {
                float start = -age * 0.025F + k * Mth.TWO_PI / 5;
                VfxGeo.flatArc(glow, pose, 0, y, 0.4F, 2.4F, 0.07F, start, 0.9F, dim, 12);
            }
            for (int k = 0; k < 12; k++) {
                float a = age * 0.015F + k * Mth.TWO_PI / 12;
                float ca = Mth.cos(a), sa = Mth.sin(a);
                VfxGeo.flatLine(glow, pose, y, ca * 2.5F, 0.4F + sa * 2.5F, ca * 3.15F, 0.4F + sa * 3.15F, 0.05F, dim);
            }
        }

        if (age > 9 && age < 31) {
            float f = (age - 9) / 22.0F;
            VfxGeo.flatRing(glow, pose, 0, GROUND_Y + 0.05F, 0, 0.5F + 6.5F * easeOut(f), 0.5F * (1 - f) + 0.1F,
                    VfxGeo.argb(0.6F * (1 - f) * (1 - f), 0.4F, 1.0F, 0.85F), 64);
        }

        if (open > 0) {
            float strength = (mode == UnderworldGateEntity.Mode.GATE ? 1.25F : 1.0F) * open * breath;
            float spin = age * (mode == UnderworldGateEntity.Mode.GATE ? 0.09F : 0.06F);
            float vy = VOID_Y - (1 - rise) * 2.5F;
            for (int face = -1; face <= 1; face += 2) {
                float z = VOID_Z + face * 0.08F;
                renderVortex(glow, pose, z, vy, spin, strength, open, look);
            }
        }

        float souls = Mth.clamp((age - UnderworldGateModel.OPEN_END) / 20.0F, 0, 1);
        if (souls > 0) {
            float vy = VOID_Y - (1 - rise) * 2.5F;
            for (int i = 0; i < WISPS; i++) {
                float t = ((age / W_PERIOD[i]) + W_OFFSET[i]) % 1.0F;
                float px = wispX(i, t), py = wispY(i, t, vy), pz = wispZ(i, t);
                float alpha = Mth.sin(Mth.PI * t) * souls;
                if (alpha < 0.03F) continue;
                float tt = Math.max(0, t - 0.05F);
                float qx = wispX(i, tt), qy = wispY(i, tt, vy), qz = wispZ(i, tt);
                VfxGeo.beam(glow, pose, qx, qy, qz, px, py, pz, 0.02F, W_SIZE[i] * 0.45F,
                        VfxGeo.argb(0, 0.4F, 0.95F, 0.9F), VfxGeo.argb(0.45F * alpha, 0.4F, 0.95F, 0.9F), look);
                VfxGeo.glow(glow, pose, px, py, pz, W_SIZE[i], VfxGeo.argb(0.6F * alpha, 0.65F, 1.0F, 0.95F), left, up);
            }
        }

        if (mode == UnderworldGateEntity.Mode.TENTACLES && age > UnderworldGateModel.TENTACLE_START) {
            float t = ((age - UnderworldGateModel.TENTACLE_START) % 10) / 10.0F;
            VfxGeo.flatRing(glow, pose, 0, GROUND_Y + 0.06F, 2.0F, 1 + 5.5F * easeOut(t), 0.35F * (1 - t) + 0.05F,
                    VfxGeo.argb(0.4F * (1 - t), 0.5F, 0.9F, 0.45F), 56);
        }

        poseStack.popPose();
    }

    private static void renderVortex(VertexConsumer c, PoseStack.Pose p, float z, float cy, float spin,
                                     float strength, float open, Vector3f look) {
        float rx = VOID_RX * open, ry = VOID_RY * open;
        VfxGeo.disc(c, p, 0, cy, z, rx, 0, 0, 0, ry, 0, 1.0F,
                VfxGeo.argb(0.35F * strength, 0.3F, 0.85F, 0.8F), VfxGeo.argb(0.05F * strength, 0.1F, 0.4F, 0.4F), 32);
        VfxGeo.disc(c, p, 0, cy, z, rx, 0, 0, 0, ry, 0, 0.35F,
                VfxGeo.argb(0.7F * strength, 0.75F, 1.0F, 0.95F), VfxGeo.argb(0, 0.4F, 1.0F, 0.9F), 24);
        VfxGeo.arc(c, p, 0, cy, z, rx, 0, 0, 0, ry, 0, 1.0F, 0.05F, 0, Mth.TWO_PI,
                VfxGeo.argb(0.45F * strength * (0.8F + 0.2F * Mth.sin(spin * 13)), 0.4F, 1.0F, 0.85F), 48);

        int arms = 5;
        int steps = 14;
        for (int a = 0; a < arms; a++) {
            float base = spin + a * Mth.TWO_PI / arms;
            float prevX = 0, prevY = 0;
            for (int s = 0; s <= steps; s++) {
                float r = 1 - s / (float) steps;
                float theta = base + (1 - r) * 3.2F;
                float x = Mth.cos(theta) * r * rx * 0.95F;
                float y = cy + Mth.sin(theta) * r * ry * 0.95F;
                if (s > 0) {
                    float inward = 1 - r;
                    float alpha = strength * (0.15F + 0.55F * inward) * Mth.clamp(r * 4, 0, 1);
                    float w = 0.04F + 0.1F * (1 - inward);
                    VfxGeo.beam(c, p, prevX, prevY, z, x, y, z, w, w * 0.8F,
                            VfxGeo.argb(alpha * 0.8F, 0.35F, 0.95F, 0.85F), VfxGeo.argb(alpha, 0.55F, 1.0F, 0.9F), look);
                }
                prevX = x;
                prevY = y;
            }
        }
    }

    private static float wispX(int i, float t) {
        float e = t * t;
        float a = W_ANGLE[i] + W_SWIRL[i] * t * 2.5F;
        float r = W_RADIUS[i] * (1 - e);
        return Mth.cos(a) * r;
    }

    private static float wispY(int i, float t, float voidY) {
        float e = t * t;
        float arc = Mth.sin(Mth.PI * t) * 1.2F;
        return Mth.lerp(e, GROUND_Y + 0.3F, voidY) + arc;
    }

    private static float wispZ(int i, float t) {
        float e = t * t;
        float a = W_ANGLE[i] + W_SWIRL[i] * t * 2.5F;
        float r = W_RADIUS[i] * (1 - e);
        return Mth.lerp(e, 0.4F, VOID_Z) + Mth.sin(a) * r;
    }

    private static void softQuad(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float half, int color) {
        int light = LightTexture.FULL_BRIGHT;
        vertex(c, p, x - half, y, z - half, SOFT_U0, SOFT_V0, color, light);
        vertex(c, p, x - half, y, z + half, SOFT_U0, SOFT_V1, color, light);
        vertex(c, p, x + half, y, z + half, SOFT_U1, SOFT_V1, color, light);
        vertex(c, p, x + half, y, z - half, SOFT_U1, SOFT_V0, color, light);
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
