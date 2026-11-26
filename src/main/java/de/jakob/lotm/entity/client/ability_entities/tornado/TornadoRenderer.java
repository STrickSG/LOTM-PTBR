package de.jakob.lotm.entity.client.ability_entities.tornado;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import de.jakob.lotm.rendering.tyrant.StormFx;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class TornadoRenderer extends EntityRenderer<TornadoEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/entity/tornado/tornado.png");
    private final TornadoModel<TornadoEntity> model;

    public TornadoRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new TornadoModel<>(context.bakeLayer(TornadoModel.LAYER_LOCATION));
    }

    @Override
    public void render(TornadoEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        boolean petrified = entity.getTags().contains("petrified");

        poseStack.pushPose();

        float ageInTicks = entity.tickCount + partialTicks;
        float size = entity.getSize();

        // Flip X and Y together (like vanilla living renderers) so the model's "y is down"
        // convention ends up upright without inverting the face winding.
        poseStack.scale(-1.85f * size, -2.1f * size, 1.85f * size);
        poseStack.translate(0, -1.5, 0);

        RenderType renderType = petrified
                ? RenderType.entityTranslucent(LOTMCraft.STONE_TEXTURE)
                : RenderType.entityTranslucent(this.getTextureLocation(entity));
        VertexConsumer vertexConsumer = buffer.getBuffer(renderType);

        // Keep the storm from going pitch black at night / in caves.
        int light = LightTexture.pack(Math.max(LightTexture.block(packedLight), 8), LightTexture.sky(packedLight));

        int color = petrified ? 0xFF808080 : 0xFFFFFFFF;
        model.setupAnim(entity, 0, 0, ageInTicks, 0, 0);
        model.renderToBuffer(poseStack, vertexConsumer, light, OverlayTexture.NO_OVERLAY, color);

        poseStack.popPose();

        if (entity.isStormHell() && !petrified) renderStormCeiling(entity, partialTicks, poseStack, buffer, ageInTicks, size);
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private void renderStormCeiling(TornadoEntity entity, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, float age, float size) {
        double ex = Mth.lerp(partialTicks, entity.xOld, entity.getX());
        double ey = Mth.lerp(partialTicks, entity.yOld, entity.getY());
        double ez = Mth.lerp(partialTicks, entity.zOld, entity.getZ());
        Vector3f cam = StormFx.camera(ex, ey, ez);
        float y = 13.6f * size;
        float radius = 10f * size;
        float alpha = StormFx.smooth(0f, 40f, age);
        poseStack.pushPose();
        Matrix4f m = poseStack.last().pose();
        StormFx.twoPass(buffer, (blend, add) -> StormFx.cloudDeck(blend, add, m, cam, y, radius, age, alpha, entity.getId() * 0.37f, 0.5f));
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(TornadoEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        if (entity.isStormHell()) return true;
        return super.shouldRender(entity, frustum, camX, camY, camZ);
    }

    @Override
    public ResourceLocation getTextureLocation(TornadoEntity entity) {
        return TEXTURE;
    }
}
