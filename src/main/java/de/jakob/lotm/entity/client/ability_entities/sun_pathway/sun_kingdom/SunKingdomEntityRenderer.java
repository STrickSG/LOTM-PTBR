package de.jakob.lotm.entity.client.ability_entities.sun_pathway.sun_kingdom;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.custom.ability_entities.sun_pathway.SunKingdomEntity;
import de.jakob.lotm.rendering.sun.LightCastle;
import de.jakob.lotm.rendering.sun.SunStarDrawer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class SunKingdomEntityRenderer extends EntityRenderer<SunKingdomEntity> {

    private static final float GROUND = -0.5f;

    public SunKingdomEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SunKingdomEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        float age = entity.tickCount + partialTicks;
        float remaining = entity.getDuration() - age;
        float yaw = entity.getYRot();

        poseStack.pushPose();
        poseStack.translate(0, GROUND, 0);
        Vec3 cam = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTicks)).subtract(0, GROUND, 0);
        Vector3f eye = new Vector3f((float) cam.x, (float) cam.y, (float) cam.z);
        long seed = entity.getUUID().getMostSignificantBits();

        LightCastle.render(poseStack, buffer, eye, yaw, age, remaining, seed);

        float spire = LightCastle.spireRise(age);
        float fade = SunStarDrawer.smooth(remaining / LightCastle.FADE_TICKS);
        if (spire > 0.6f && fade > 0) {
            Vector3f sun = LightCastle.facing(yaw).transform(LightCastle.spireSun());
            float grow = SunStarDrawer.smooth((spire - 0.6f) / 0.4f);
            poseStack.pushPose();
            poseStack.translate(sun.x, sun.y + (1 - fade) * 1.5f, sun.z);
            SunStarDrawer.star(poseStack, buffer, 1.3f * grow, age / 20f, new Vector3f(eye).sub(sun), seed,
                    SunStarDrawer.TRUE.withBrightness(fade * grow));
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(SunKingdomEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(SunKingdomEntity entity) {
        return SunStarDrawer.BLOOM;
    }
}
