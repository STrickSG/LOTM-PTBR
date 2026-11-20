package de.jakob.lotm.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@OnlyIn(Dist.CLIENT)
public final class MythicalAura {

    private static final ResourceLocation SWIRL = tex("mythical/aura_swirl");
    private static final ResourceLocation HALO = tex("relic/halo");
    private static final ResourceLocation SPARK = tex("relic/spark");

    private MythicalAura() {
    }

    private static ResourceLocation tex(String path) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/" + path + ".png");
    }

    public static int colour(LivingEntity entity) {
        String path = entity.getData(ModAttachments.TRANSFORMATION_COMPONENT).getAdditionalData();
        if (path == null || path.isEmpty()) path = BeyonderData.getPathway(entity);
        if ("door_high".equals(path)) path = "door";
        PathwayInfos info = BeyonderData.pathwayInfos.get(path);
        int rgb = info == null ? 0xB48CFF : info.color() & 0xFFFFFF;
        return brighten(rgb);
    }

    private static int brighten(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        if (max < 1) return 0x8080FF;
        float k = Math.max(1F, 200F / max);
        r = Math.min(255, (int) (r * k));
        g = Math.min(255, (int) (g * k));
        b = Math.min(255, (int) (b * k));
        return (r << 16) | (g << 8) | b;
    }

    private static int scaled(int rgb, float k) {
        int r = Mth.clamp((int) (((rgb >> 16) & 0xFF) * k), 0, 255);
        int g = Mth.clamp((int) (((rgb >> 8) & 0xFF) * k), 0, 255);
        int b = Mth.clamp((int) ((rgb & 0xFF) * k), 0, 255);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    // Call right after the model itself was rendered, with the same pose stack
    public static void shell(EntityModel<?> model, PoseStack poseStack, MultiBufferSource buffers, LivingEntity entity, float partialTick) {
        float time = entity.tickCount + partialTick;
        int rgb = colour(entity);
        float pulse = 0.45F + 0.15F * Mth.sin(time * 0.08F);
        VertexConsumer swirl = buffers.getBuffer(RenderType.energySwirl(SWIRL, (time * 0.006F) % 1F, (time * 0.004F) % 1F));
        poseStack.pushPose();
        poseStack.scale(1.035F, 1.02F, 1.035F);
        model.renderToBuffer(poseStack, swirl, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, scaled(rgb, pulse));
        poseStack.popPose();
    }

    // Expects the pose stack at the entity's feet, unscaled
    public static void surroundings(PoseStack poseStack, MultiBufferSource buffers, LivingEntity entity, float partialTick) {
        float time = entity.tickCount + partialTick;
        int rgb = colour(entity);
        float width = Math.max(1.2F, entity.getBbWidth());
        float height = Math.max(2F, entity.getBbHeight());

        Quaternionf camera = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        VertexConsumer halo = buffers.getBuffer(RenderType.eyes(HALO));
        billboard(poseStack, halo, camera, 0, height * 0.5F, 0, height * 0.75F, 0, scaled(rgb, 0.22F + 0.05F * Mth.sin(time * 0.04F)));

        VertexConsumer spark = buffers.getBuffer(RenderType.eyes(SPARK));
        int motes = 26;
        for (int i = 0; i < motes; i++) {
            float h1 = hash(i * 12.9898F), h2 = hash(i * 78.233F), h3 = hash(i * 37.719F);
            float cycle = 70F + h1 * 50F;
            float life = ((time + h2 * cycle) % cycle) / cycle;
            float fade = Mth.sin(life * Mth.PI);
            if (fade < 0.02F) continue;
            float angle = time * (0.02F + h3 * 0.025F) * (i % 2 == 0 ? 1 : -1) + h1 * Mth.TWO_PI + life * 2.5F;
            float radius = width * (0.65F + h2 * 0.75F) * (1 - 0.35F * life);
            float y = life * height * 1.15F;
            float size = (0.07F + 0.08F * h3) * (0.5F + fade) * Math.max(1F, width * 0.7F);
            billboard(poseStack, spark, camera, Mth.cos(angle) * radius, y, Mth.sin(angle) * radius, size,
                    time * 0.05F + i, scaled(mix(rgb, 0xFFFFFF, 0.35F), fade));
        }
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
        int g = (int) Mth.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
        int bl = (int) Mth.lerp(t, a & 0xFF, b & 0xFF);
        return (r << 16) | (g << 8) | bl;
    }

    private static float hash(float n) {
        float v = Mth.sin(n) * 43758.5453F;
        return v - Mth.floor(v);
    }

    private static void billboard(PoseStack poseStack, VertexConsumer vc, Quaternionf camera, float x, float y, float z,
                                  float size, float spin, int argb) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(camera);
        poseStack.mulPose(Axis.ZP.rotation(spin));
        PoseStack.Pose pose = poseStack.last();
        float r = ((argb >> 16) & 0xFF) / 255F, g = ((argb >> 8) & 0xFF) / 255F, b = (argb & 0xFF) / 255F;
        vertex(vc, pose, -size, -size, 0, 0, 1, r, g, b, 0, 0, 1);
        vertex(vc, pose, size, -size, 0, 1, 1, r, g, b, 0, 0, 1);
        vertex(vc, pose, size, size, 0, 1, 0, r, g, b, 0, 0, 1);
        vertex(vc, pose, -size, size, 0, 0, 0, r, g, b, 0, 0, 1);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                               float r, float g, float b, float nx, float ny, float nz) {
        Matrix4f m = pose.pose();
        vc.addVertex(m, x, y, z).setColor(r, g, b, 1F).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }

    public static boolean inForm(Entity entity) {
        return entity instanceof LivingEntity living
                && living.getData(ModAttachments.TRANSFORMATION_COMPONENT).isTransformed()
                && living.getData(ModAttachments.TRANSFORMATION_COMPONENT).getTransformationIndex() == 101;
    }
}
