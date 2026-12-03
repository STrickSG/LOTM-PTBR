package de.jakob.lotm.entity.client.ability_entities.abyss_pathway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.client.ability_entities.door_pathway.travelers_door.TravelersDoorModel;
import de.jakob.lotm.entity.custom.ability_entities.abyss_pathway.AbyssGateEntity;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.TravelersDoorEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class AbyssDoorRenderer extends EntityRenderer<AbyssGateEntity> {

    private final TravelersDoorModel<AbyssGateEntity> model;
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/abyss_door/abyss_door_v2.png");
    private static final ResourceLocation GLOW =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/abyss_door/abyss_door_v2_glow.png");
    private static final ResourceLocation PORTAL =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/abyss_door/abyss_door_portal.png");

    private static final float HALF = 12, BOTTOM = -3, SPRING = -28;
    private static final float CENTER_Y = -17;
    private static final int RINGS = 7, SPOKES = 40;

    public AbyssDoorRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new TravelersDoorModel<>(
                context.bakeLayer(TravelersDoorModel.LAYER_LOCATION)
        );
    }
    @Override
    public void render(AbyssGateEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTicks;
        float grow = TravelersDoorModel.materialise(age);
        float fadeOut = Mth.clamp((20 * 20 - age) / 10F, 0, 1);
        float scale = Math.max(0.001F, grow * (0.85F + 0.15F * fadeOut));
        model.setupAnim(age);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0f));
        poseStack.scale(scale, scale, scale);

        int alpha = (int) (255 * Mth.clamp(age / 4F, 0, 1) * fadeOut);
        int tint = (alpha << 24) | 0xFFFFFF;
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY, tint);
        float shimmer = 0.75F + 0.25F * Mth.sin(age * 0.2F);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                ((int) (255 * shimmer * fadeOut) << 24) | 0xFFFFFF);

        float open = Mth.clamp(TravelersDoorModel.openness(age), 0, 1.2F);
        if (open > 0.01F) {
            renderPortal(poseStack, buffer.getBuffer(RenderType.eyes(PORTAL)), age, Math.min(1, open) * fadeOut);
        }
        poseStack.popPose();

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private static float edge(float angle) {
        float dx = Mth.cos(angle), dy = Mth.sin(angle);
        float best = 1000;
        if (Math.abs(dx) > 1.0E-4) best = Math.min(best, HALF / Math.abs(dx));
        if (dy > 1.0E-4) best = Math.min(best, (BOTTOM - CENTER_Y) / dy);
        if (dy < -1.0E-4) {
            float tRect = (SPRING - CENTER_Y) / dy;
            if (Math.abs(dx * tRect) <= HALF) {
                float oy = CENTER_Y - SPRING;
                float b = dx * 0 + dy * oy;
                float c = oy * oy - HALF * HALF;
                float t = -b + (float) Math.sqrt(Math.max(0, b * b - c));
                best = Math.min(best, t);
            }
        }
        return best;
    }

    private static void renderPortal(PoseStack poseStack, VertexConsumer consumer, float age, float strength) {
        PoseStack.Pose pose = poseStack.last();
        float z = 1.2F / 16F;
        float spin = age * 0.035F;
        float drift = age * 0.004F;
        for (int s = 0; s < SPOKES; s++) {
            float a0 = Mth.TWO_PI * s / SPOKES, a1 = Mth.TWO_PI * (s + 1) / SPOKES;
            float e0 = edge(a0), e1 = edge(a1);
            for (int r = 0; r < RINGS; r++) {
                float r0 = r / (float) RINGS, r1 = (r + 1) / (float) RINGS;
                vertex(consumer, pose, a0, r0 * e0, r0, spin, drift, age, strength, z);
                vertex(consumer, pose, a0, r1 * e0, r1, spin, drift, age, strength, z);
                vertex(consumer, pose, a1, r1 * e1, r1, spin, drift, age, strength, z);
                vertex(consumer, pose, a1, r0 * e1, r0, spin, drift, age, strength, z);
                vertex(consumer, pose, a1, r0 * e1, r0, spin, drift, age, strength, z);
                vertex(consumer, pose, a1, r1 * e1, r1, spin, drift, age, strength, z);
                vertex(consumer, pose, a0, r1 * e0, r1, spin, drift, age, strength, z);
                vertex(consumer, pose, a0, r0 * e0, r0, spin, drift, age, strength, z);
            }
        }
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose pose, float angle, float dist, float rho,
                               float spin, float drift, float age, float strength, float z) {
        float x = Mth.cos(angle) * dist / 16F;
        float y = (CENTER_Y + Mth.sin(angle) * dist) / 16F;
        float twist = angle + spin + (1 - rho) * 2.4F;
        float uvR = 0.18F + 0.5F * rho;
        float u = 0.5F + Mth.cos(twist) * uvR + drift;
        float v = 0.5F + Mth.sin(twist) * uvR - drift * 0.6F;
        float rim = rho * rho * rho;
        float pulse = 0.85F + 0.15F * Mth.sin(age * 0.25F - rho * 5);
        float k = strength * pulse;
        int red = (int) (255 * k * (0.55F + 0.35F * rim));
        int green = (int) (255 * k * (0.8F + 0.2F * rim));
        int blue = (int) (255 * k);
        c.addVertex(pose, x, y, z).setColor(Math.min(255, red), Math.min(255, green), Math.min(255, blue), 255)
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, -1);
    }

    @Override
    protected int getBlockLightLevel(AbyssGateEntity entity, BlockPos blockPos) {
        return 15;
    }
    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull AbyssGateEntity entity) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/abyss_door/abyss_door_v2.png");
    }
}