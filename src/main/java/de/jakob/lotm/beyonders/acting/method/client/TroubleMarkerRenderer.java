package de.jakob.lotm.beyonders.acting.method.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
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
public final class TroubleMarkerRenderer {
   private static final Map<Integer, Integer> MARKERS = new ConcurrentHashMap<>();
   private static final String[] GLYPHS = new String[]{"?", "!", "+", "*", "~", "⚔"};
   private static final int[] COLORS = new int[]{-2047904, -44976, -9379728, -10436353, -4157185, -24512};

   private TroubleMarkerRenderer() {
   }

   public static void set(int entityId, int type) {
      if (type < 0) {
         MARKERS.remove(entityId);
      } else {
         MARKERS.put(entityId, type);
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      MARKERS.clear();
   }

   @SubscribeEvent
   public static void onRender(Post<?, ?> event) {
      LivingEntity e = event.getEntity();
      Integer type = MARKERS.get(e.getId());
      if (type != null && type >= 0 && type < GLYPHS.length) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && !(mc.player.distanceToSqr(e) > 2304.0)) {
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            float bob = (float)Math.sin((e.tickCount + event.getPartialTick()) * 0.1) * 0.05F;
            pose.translate(0.0F, e.getBbHeight() + 0.75F + bob, 0.0F);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            pose.scale(0.05F, -0.05F, 0.05F);
            Matrix4f m = pose.last().pose();
            Font font = mc.font;
            Component glyph = Component.literal(GLYPHS[type]);
            float x = -font.width(glyph) / 2.0F;
            font.drawInBatch(glyph, x, 0.0F, COLORS[type], false, m, event.getMultiBufferSource(), DisplayMode.SEE_THROUGH, 1073741824, 15728880);
            pose.popPose();
         }
      }
   }
}
