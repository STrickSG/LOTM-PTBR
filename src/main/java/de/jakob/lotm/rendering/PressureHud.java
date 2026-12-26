package de.jakob.lotm.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.RenderLivingEvent.Post;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class PressureHud {
   private static final Map<Integer, Integer> STACKS = new ConcurrentHashMap<>();

   private PressureHud() {
   }

   public static void set(CompoundTag tag) {
      STACKS.clear();
      int[] ids = tag.getIntArray("ids");
      int[] counts = tag.getIntArray("stacks");

      for (int i = 0; i < Math.min(ids.length, counts.length); i++) {
         if (counts[i] > 0) {
            STACKS.put(ids[i], counts[i]);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      STACKS.clear();
   }

   @SubscribeEvent
   public static void onRender(Post<?, ?> event) {
      LivingEntity e = event.getEntity();
      Integer stacks = STACKS.get(e.getId());
      if (stacks != null) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && !(mc.player.distanceToSqr(e) > 2304.0)) {
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            float bob = (float)Math.sin((e.tickCount + event.getPartialTick()) * 0.1) * 0.03F;
            pose.translate(0.0F, e.getBbHeight() + 0.45F + bob, 0.0F);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            pose.scale(0.045F, -0.045F, 0.045F);
            Matrix4f m = pose.last().pose();
            Font font = mc.font;
            Component text = Component.literal(String.valueOf(stacks));
            float x = -font.width(text) / 2.0F;
            int color = stacks >= 15 ? -44976 : -4161281;
            font.drawInBatch(text, x, 0.0F, color, false, m, event.getMultiBufferSource(), DisplayMode.SEE_THROUGH, 1073741824, 15728880);
            pose.popPose();
         }
      }
   }
}
