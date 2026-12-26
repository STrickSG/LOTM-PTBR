package de.jakob.lotm.rendering.tyrant;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.entity.client.ability_entities.tyrant_pathway.electromagnetic_tornado.ElectromagneticTornadoRenderer;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.ElectromagneticTornadoEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class StormLateRenderer {
   private static final double MAX_DISTANCE = 256.0;

   private StormLateRenderer() {
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_WEATHER) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            Vec3 cam = event.getCamera().getPosition();
            Frustum frustum = event.getFrustum();
            PoseStack poseStack = event.getPoseStack();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            boolean drew = false;

            for (Entity e : mc.level.entitiesForRendering()) {
               if (e instanceof ElectromagneticTornadoEntity tornado
                  && !(e.distanceToSqr(cam) > 65536.0)
                  && ElectromagneticTornadoRenderer.isVisible(tornado, frustum)) {
                  double x = Mth.lerp(partial, e.xOld, e.getX());
                  double y = Mth.lerp(partial, e.yOld, e.getY());
                  double z = Mth.lerp(partial, e.zOld, e.getZ());
                  poseStack.pushPose();
                  poseStack.translate(x - cam.x, y - cam.y, z - cam.z);
                  ElectromagneticTornadoRenderer.draw(tornado, partial, poseStack, buffers);
                  poseStack.popPose();
                  drew = true;
               }
            }

            if (drew) {
               buffers.endBatch(StormFx.BLEND);
               buffers.endBatch(StormFx.ADD);
               StormFx.restoreWeatherTarget();
            }
         }
      }
   }
}
