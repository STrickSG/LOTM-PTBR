package de.jakob.lotm.dimension.spirit_world;

import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.ClientBeyonderCache;
import java.util.UUID;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public final class SpiritWorldCoordinatesOverlay {
   private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "spirit_world_coordinates");
   private static final float LABEL_SCALE = 0.55F;
   private static final float VALUE_SCALE = 0.75F;
   private static final int MARGIN_RIGHT = 6;
   private static final float BOTTOM_FRACTION = 0.3F;
   private static final int LINE_GAP = 1;
   private static final int PADDING = 3;
   private static final int BACKGROUND = -1727527662;
   private static final int ACCENT = -4682497;
   private static final int LABEL_COLOR = -6647880;
   private static final int VALUE_COLOR = -1646337;

   private SpiritWorldCoordinatesOverlay() {
   }

   @SubscribeEvent
   public static void registerGuiLayers(RegisterGuiLayersEvent event) {
      event.registerAboveAll(LAYER, SpiritWorldCoordinatesOverlay::render);
   }

   private static void render(GuiGraphics graphics, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.options.hideGui) return;
      if (mc.level.dimension() != ModDimensions.SPIRIT_WORLD_DIMENSION_KEY) return;
      if (!seesCoordinates(mc.player.getUUID())) return;
      Vec3 pos = SpiritWorldHandler.getCoordinatesInOverworld(mc.player.position(), mc.level);
      Component label = Component.translatable("lotmcraft.spirit_world.coordinates_label");
      String[] axes = new String[]{"X", "Y", "Z"};
      String[] values = new String[]{String.valueOf(Mth.floor(pos.x)), String.valueOf(Mth.floor(pos.y)), String.valueOf(Mth.floor(pos.z))};
      Font font = mc.font;
      float labelWidth = font.width(label) * 0.55F;
      float labelHeight = font.lineHeight * 0.55F;
      float lineHeight = font.lineHeight * 0.75F;
      float axisWidth = font.width("X ") * 0.75F;
      float valueWidth = 0.0F;

      for (String value : values) {
         valueWidth = Math.max(valueWidth, font.width(value) * 0.75F);
      }

      int width = Mth.ceil(Math.max(labelWidth, axisWidth + valueWidth)) + 6;
      int height = Mth.ceil(labelHeight + 1.0F + (lineHeight + 1.0F) * values.length) + 6;
      int right = graphics.guiWidth() - 6;
      int left = right - width;
      int top = Mth.floor(graphics.guiHeight() * 0.3F) - height;
      graphics.fill(left, top, right, top + height, -1727527662);
      graphics.fill(right - 1, top, right, top + height, -4682497);
      text(graphics, font, label, right - 3 - 1 - labelWidth, top + 3, 0.55F, -6647880);
      float y = top + 3 + labelHeight + 1.0F;

      for (int i = 0; i < values.length; i++) {
         text(graphics, font, Component.literal(axes[i]), left + 3, y, 0.75F, -4682497);
         float lineWidth = font.width(values[i]) * 0.75F;
         text(graphics, font, Component.literal(values[i]), right - 3 - 1 - lineWidth, y, 0.75F, -1646337);
         y += lineHeight + 1.0F;
      }
   }

   public static boolean seesCoordinates(UUID player) {
      String pathway = ClientBeyonderCache.getPathway(player);
      int sequence = ClientBeyonderCache.getSequence(player);
      return sequence <= 2 || "door".equals(pathway) && sequence <= 5 || "death".equals(pathway) && sequence <= 4;
   }

   private static void text(GuiGraphics graphics, Font font, Component text, float x, float y, float scale, int color) {
      graphics.pose().pushPose();
      graphics.pose().translate(x, y, 0.0F);
      graphics.pose().scale(scale, scale, 1.0F);
      graphics.drawString(font, text, 0, 0, color, false);
      graphics.pose().popPose();
   }
}
