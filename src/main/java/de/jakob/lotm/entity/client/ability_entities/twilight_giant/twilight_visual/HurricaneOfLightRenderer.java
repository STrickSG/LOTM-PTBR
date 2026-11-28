package de.jakob.lotm.entity.client.ability_entities.twilight_giant.twilight_visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.client.ability_entities.tornado.TornadoModel;
import de.jakob.lotm.entity.custom.ability_entities.twilight_giant.HurricaneOfLightEntity;
import de.jakob.lotm.rendering.twilight.DawnFx;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class HurricaneOfLightRenderer extends EntityRenderer<HurricaneOfLightEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/hurricane_of_light.png");
    private static final float MODEL_TOP_RADIUS = 7.4F;   // blocks at size 1 (shell top: 130 px / 2 * 1.85 / 16)
    private static final int MOTES = 30;

    private final TornadoModel<HurricaneOfLightEntity> model;

    public HurricaneOfLightRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new TornadoModel<>(context.bakeLayer(TornadoModel.LAYER_LOCATION));
    }

    @Override
    public void render(HurricaneOfLightEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.getAge(partialTicks);
        float grow = StormFx.smooth(0F, 16F, age);
        float alpha = grow * (1F - entity.fade(partialTicks));
        if (alpha <= 0.01F) return;
        boolean twilight = entity.twilight();
        float[] body = twilight ? DawnFx.TWILIGHT_GOLD : DawnFx.DAWN;
        float[] glow = twilight ? DawnFx.TWILIGHT : DawnFx.DAWN_PALE;
        float size = Math.max(0.3F, entity.radius() / MODEL_TOP_RADIUS);
        float sx = 1.85F * size * (0.55F + 0.45F * grow);
        float sy = 2.1F * size * grow;

        poseStack.pushPose();
        poseStack.scale(-sx, -sy, sx);
        poseStack.translate(0, -1.5, 0);
        model.setupAnim(entity, 0, 0, age * 0.85F, 0, 0);
        int bodyColor = DawnFx.argb(body, 0.78F * alpha);
        model.renderFunnel(poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, bodyColor, true, true);
        poseStack.scale(0.5F, 0.96F, 0.5F);
        float core = 0.32F * alpha;
        int coreColor = 0xFF000000 | ((int) (255 * core * glow[0]) << 16) | ((int) (255 * core * glow[1]) << 8) | (int) (255 * core * glow[2]);
        model.renderFunnel(poseStack, buffer.getBuffer(RenderType.eyes(TEXTURE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, coreColor, true, false);
        poseStack.popPose();

        double ex = Mth.lerp(partialTicks, entity.xOld, entity.getX());
        double ey = Mth.lerp(partialTicks, entity.yOld, entity.getY());
        double ez = Mth.lerp(partialTicks, entity.zOld, entity.getZ());
        Vector3f cam = StormFx.camera(ex, ey, ez);
        float radius = entity.radius();
        float height = TornadoModel.totalHeight() / 16F * sy;
        poseStack.pushPose();
        Matrix4f m = poseStack.last().pose();
        float a = alpha;
        StormFx.twoPass(buffer, (blend, add) -> {
            StormFx.glowDisc(blend, m, 0, 0.06F, 0, radius * 0.75F * grow, body, 0.16F * a);
            DawnFx.groundRing(blend, m, 0.07F, radius * 0.92F * grow, 0.9F, body, 0.22F * a, 64);
            DawnFx.groundRing(add, m, 0.08F, radius * 0.92F * grow, 0.25F, glow, 0.30F * a, 64);
            motes(add, m, cam, age, height, sx, glow, a, entity.getId());
        });
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private static void motes(VertexConsumer add, Matrix4f m, Vector3f cam, float age, float height, float sx, float[] rgb, float alpha, int seed) {
        if (add == null) return;
        for (int i = 0; i < MOTES; i++) {
            float h = StormFx.hash(seed * 0.13F + i * 1.618F);
            float u = (h + age * (0.006F + 0.004F * StormFx.hash(i * 3.1F))) % 1.0F;
            float yUp = u * TornadoModel.totalHeight();
            float r = (TornadoModel.funnelRadius(yUp) / 16F) * sx + 0.4F + 0.6F * StormFx.hash(i * 7.7F);
            float ang = i * 2.39996F - age * (0.22F - 0.1F * u);
            float x = Mth.cos(ang) * r, z = Mth.sin(ang) * r, y = u * height;
            float life = Mth.sin(u * Mth.PI);
            float size = 0.10F + 0.10F * StormFx.hash(i * 5.3F) + 0.04F * sx;
            DawnFx.mote(add, m, x, y, z, cam, size * 2.2F, rgb, 0.22F * life * alpha);
            DawnFx.mote(add, m, x, y, z, cam, size * 0.7F, DawnFx.DAWN_CORE, 0.7F * life * alpha);
        }
    }

    @Override
    public boolean shouldRender(HurricaneOfLightEntity entity, Frustum frustum, double x, double y, double z) {
        return entity.distanceToSqr(x, y, z) < 192 * 192;
    }

    @Override
    public ResourceLocation getTextureLocation(HurricaneOfLightEntity entity) {
        return TEXTURE;
    }
}
