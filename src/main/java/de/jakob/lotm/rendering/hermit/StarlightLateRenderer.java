package de.jakob.lotm.rendering.hermit;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.client.ability_entities.hermit_pathway.HermitFieldRenderer;
import de.jakob.lotm.entity.client.ability_entities.hermit_pathway.SpiritBarrierRenderer;
import de.jakob.lotm.entity.client.ability_entities.hermit_pathway.StarDomeRenderer;
import de.jakob.lotm.entity.client.ability_entities.hermit_pathway.StarRenderer;
import de.jakob.lotm.entity.client.ability_entities.hermit_pathway.StarlightAmberRenderer;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.SpiritBarrierEntity;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarDomeEntity;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarlightAmberEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Draws the Hermit's starlight (Stars, the amber cage, the star dome, the spirit barrier) after water, clouds and
 * weather. These are glow effects that don't write depth, so in the entity pass anything translucent drawn later
 * (water, clouds) painted straight over them. Drawn last but depth-tested, they are hidden only by what really
 * stands in front of them.
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID, value = Dist.CLIENT)
public final class StarlightLateRenderer {

    private static final double MAX_DISTANCE = 160;

    private StarlightLateRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        Frustum frustum = event.getFrustum();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean drew = false;

        for (Entity e : mc.level.entitiesForRendering()) {
            boolean star = e instanceof StarEntity;
            if (!star && !(e instanceof StarlightAmberEntity) && !(e instanceof StarDomeEntity) && !(e instanceof SpiritBarrierEntity)
                    && !(e instanceof HermitFieldEntity)) continue;
            if (e.distanceToSqr(cam) > MAX_DISTANCE * MAX_DISTANCE) continue;
            // the dome and barrier are far bigger than their hitbox, so only the small ones are frustum-culled
            if ((star || e instanceof StarlightAmberEntity) && frustum != null && !frustum.isVisible(e.getBoundingBox().inflate(2.5))) continue;

            double x = Mth.lerp(partial, e.xo, e.getX());
            double y = Mth.lerp(partial, e.yo, e.getY());
            double z = Mth.lerp(partial, e.zo, e.getZ());
            poseStack.pushPose();
            poseStack.translate(x - cam.x, y - cam.y, z - cam.z);
            if (e instanceof StarEntity s) StarRenderer.draw(s, partial, poseStack, buffers);
            else if (e instanceof StarlightAmberEntity a) StarlightAmberRenderer.draw(a, partial, poseStack, buffers);
            else if (e instanceof StarDomeEntity d) StarDomeRenderer.draw(d, partial, poseStack, buffers);
            else if (e instanceof SpiritBarrierEntity b) SpiritBarrierRenderer.draw(b, partial, poseStack, buffers);
            else if (e instanceof HermitFieldEntity h) HermitFieldRenderer.draw(h, partial, poseStack, buffers);
            poseStack.popPose();
            drew = true;
        }

        if (!drew) return;
        buffers.endBatch(StarFx.BLEND);
        buffers.endBatch(StarFx.ADD);
        StarFx.restoreWeatherTarget();
    }
}
