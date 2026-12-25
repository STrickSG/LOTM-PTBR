package de.jakob.lotm.rendering.moon;

import com.mojang.blaze3d.vertex.PoseStack;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.TransformationComponent;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.SwitchScatterBatPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class BatScatterClient {
   private static Bat bat;

   private BatScatterClient() {
   }

   public static boolean scattered(LivingEntity entity) {
      TransformationComponent t = (TransformationComponent)entity.getData(ModAttachments.TRANSFORMATION_COMPONENT);
      return t.isTransformed() && t.getTransformationIndex() == TransformationComponent.TransformationType.BAT_SCATTER.getIndex();
   }

   public static void render(PoseStack ps, MultiBufferSource buffers, int light, LivingEntity entity, float partial) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (bat == null || bat.level() != mc.level) {
            bat = (Bat)EntityType.BAT.create(mc.level);
            if (bat == null) {
               return;
            }

            bat.setResting(false);
         }

         float yaw = entity.getViewYRot(partial);
         bat.tickCount = entity.tickCount;
         bat.flyAnimationState.startIfStopped(0);
         bat.setYRot(yaw);
         bat.yRotO = yaw;
         bat.yBodyRot = yaw;
         bat.yBodyRotO = yaw;
         bat.yHeadRot = yaw;
         bat.yHeadRotO = yaw;
         ps.pushPose();
         ps.translate(0.0, 0.4, 0.0);
         mc.getEntityRenderDispatcher().getRenderer(bat).render(bat, yaw, partial, ps, buffers, light);
         ps.popPose();
      }
   }

   @SubscribeEvent
   public static void onClick(InteractionKeyMappingTriggered event) {
      Player player = Minecraft.getInstance().player;
      if (player != null && event.isAttack() && scattered(player)) {
         event.setCanceled(true);
         event.setSwingHand(false);
         PacketHandler.sendToServer(new SwitchScatterBatPacket());
      }
   }
}
