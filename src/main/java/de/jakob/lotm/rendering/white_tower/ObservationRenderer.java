package de.jakob.lotm.rendering.white_tower;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.jakob.lotm.beyonders.abilities.white_tower.passives.ObservationAbility;
import de.jakob.lotm.network.packets.toClient.ObservationTracesPacket;
import de.jakob.lotm.rendering.tyrant.StormFx;
import de.jakob.lotm.util.ClientBeyonderCache;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class ObservationRenderer {
   private static final int STALE = 60;
   private static final float MIN_ALPHA = 0.15F;
   private static final float[] BROKEN = new float[]{0.85F, 0.35F, 0.3F};
   private static final float[] PLACED = new float[]{0.55F, 0.68F, 1.0F};
   private static final float[] OPENED = new float[]{0.95F, 0.8F, 0.4F};
   private static final float[] PRINT = new float[]{0.62F, 0.74F, 1.0F};
   private static List<ObservationTracesPacket.BlockMark> blocks = List.of();
   private static List<ObservationTracesPacket.Footprint> prints = List.of();
   private static long receivedAt;

   private ObservationRenderer() {
   }

   public static void receive(ObservationTracesPacket packet) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         blocks = packet.blocks();
         prints = packet.footprints();
         receivedAt = mc.level.getGameTime();
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      blocks = List.of();
      prints = List.of();
   }

   private static float fade(int age, long since, int memory) {
      return Math.max(0.15F, 1.0F - (float)(age + since) / memory);
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.player != null && (!blocks.isEmpty() || !prints.isEmpty())) {
            long since = mc.level.getGameTime() - receivedAt;
            int memory = ObservationAbility.memory(ClientBeyonderCache.getSequence(mc.player.getUUID()));
            if (since > 60L) {
               blocks = List.of();
               prints = List.of();
            } else {
               Vec3 cam = event.getCamera().getPosition();
               PoseStack pose = event.getPoseStack();
               BufferSource buffers = mc.renderBuffers().bufferSource();
               float pulse = 0.75F + 0.25F * Mth.sin(((float)mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * 0.15F);
               if (!blocks.isEmpty()) {
                  VertexConsumer lines = buffers.getBuffer(RenderType.lines());
                  pose.pushPose();
                  pose.translate(-cam.x, -cam.y, -cam.z);

                  for (ObservationTracesPacket.BlockMark mark : blocks) {
                     float[] rgb = switch (mark.kind()) {
                        case 0 -> BROKEN;
                        case 1 -> PLACED;
                        default -> OPENED;
                     };
                     float alpha = fade(mark.age(), since, memory) * pulse * 0.6F;
                     LevelRenderer.renderLineBox(pose, lines, new AABB(mark.pos()).inflate(0.004), rgb[0], rgb[1], rgb[2], alpha);
                  }

                  pose.popPose();
                  buffers.endBatch(RenderType.lines());
               }

               if (!prints.isEmpty()) {
                  Matrix4f m = pose.last().pose();
                  VertexConsumer quads = buffers.getBuffer(StormFx.BLEND);

                  for (ObservationTracesPacket.Footprint print : prints) {
                     float alpha = fade(print.age(), since, memory) * 0.45F;
                     footprint(quads, m, print, cam, StormFx.argb(PRINT, alpha));
                  }

                  buffers.endBatch(StormFx.BLEND);
               }
            }
         }
      }
   }

   private static void footprint(VertexConsumer c, Matrix4f m, ObservationTracesPacket.Footprint print, Vec3 cam, int color) {
      float yaw = print.yaw() * (float) (Math.PI / 180.0);
      float fx = -Mth.sin(yaw);
      float fz = Mth.cos(yaw);
      float sz = -fx;
      float offset = print.left() ? 0.13F : -0.13F;
      float cx = (float)(print.x() - cam.x) + fz * offset;
      float cy = (float)(print.y() - cam.y) + 0.02F;
      float cz = (float)(print.z() - cam.z) + sz * offset;
      float len = 0.14F;
      float wid = 0.06F;
      StormFx.quad(
         c,
         m,
         cx + fx * len - fz * wid,
         cy,
         cz + fz * len - sz * wid,
         color,
         cx + fx * len + fz * wid,
         cy,
         cz + fz * len + sz * wid,
         color,
         cx - fx * len + fz * wid,
         cy,
         cz - fz * len + sz * wid,
         color,
         cx - fx * len - fz * wid,
         cy,
         cz - fz * len - sz * wid,
         color
      );
   }
}
