package de.jakob.lotm.rendering;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.network.packets.toClient.AbilityStatusPacket;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(
   modid = "lotmcraft",
   value = {Dist.CLIENT}
)
public class AbilityMessagesRenderer {
   private static final ResourceLocation DRAWER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/drawer");
   private static final ResourceLocation PLATE = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/counter_plate");
   private static final ResourceLocation DIVIDER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/divider");
   private static final int TEXT_HEADING = -731766;
   private static final int TEXT_BODY = -2568004;
   private static final int TEXT_DIM = -7567758;
   private static final int TEXT_GOLD = -11152;
   private static final int MARGIN = 6;
   private static final int FEED_MAX = 5;
   private static final int FEED_TEXT_WIDTH = 180;
   private static final int FEED_LIFE = 100;
   private static final int FEED_FADE = 20;
   private static final int REPEAT_GAP = 15;
   private static final int STATUS_WIDTH = 132;
   private static final int STATUS_FADE = 5;
   private static final List<AbilityMessagesRenderer.FeedEntry> FEED = new ArrayList<>();
   private static final Map<String, AbilityMessagesRenderer.StatusEntry> STATUS = new LinkedHashMap<>();
   private static long clientTicks;

   public static void push(Component message) {
      if (message.getString().isBlank()) {
         return;
      }
      String key = keyOf(message);
      String text = message.getString();

      for (AbilityMessagesRenderer.FeedEntry entry : FEED) {
         if (!entry.key.equals(key)) {
            continue;
         }
         if (entry.message.getString().equals(text) && clientTicks - entry.updated > 15L) {
            entry.count++;
         }

         entry.message = message;
         entry.updated = clientTicks;
         return;
      }

      AbilityMessagesRenderer.FeedEntry entry = new AbilityMessagesRenderer.FeedEntry();
      entry.key = key;
      entry.message = message;
      entry.born = clientTicks;
      entry.updated = clientTicks;
      FEED.add(entry);

      while (FEED.size() > 5) {
         FEED.removeFirst();
      }
   }

   public static void status(AbilityStatusPacket packet) {
      AbilityMessagesRenderer.StatusEntry entry = STATUS.get(packet.key());
      if (entry == null) {
         entry = new AbilityMessagesRenderer.StatusEntry();
         entry.born = clientTicks;
         STATUS.put(packet.key(), entry);
      }

      entry.data = packet;
      entry.updated = clientTicks;
   }

   public static void clear() {
      FEED.clear();
      STATUS.clear();
   }

   private static String keyOf(Component message) {
      if (message.getContents() instanceof TranslatableContents translatable) {
         return translatable.getKey().replaceFirst("[._](on|off|activated|deactivated|started|stopped|start|stop|enabled|disabled)$", "");
      }
      return message.getString().replaceAll("\\d", "");
   }

   private static int accentOf(Component message) {
      TextColor color = message.getStyle().getColor();
      if (color == null) {
         for (Component sibling : message.getSiblings()) {
            color = sibling.getStyle().getColor();
            if (color != null) {
               break;
            }
         }
      }

      return color != null ? color.getValue() | 0xFF000000 : -4683461;
   }

   @SubscribeEvent
   public static void onClientTick(Post event) {
      if (Minecraft.getInstance().player == null) {
         clear();
         return;
      }
      clientTicks++;
      FEED.removeIf(entry -> clientTicks - entry.updated > lifeOf(entry) + 20);
      STATUS.values().removeIf(entry -> clientTicks - entry.updated > entry.data.ticks() + 5);
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      clear();
   }

   @SubscribeEvent
   public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
      event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath("lotmcraft", "ability_messages"), AbilityMessagesRenderer::render);
   }

   private static void render(GuiGraphics g, DeltaTracker dt) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.options.hideGui) {
         return;
      }
      if (FEED.isEmpty() && STATUS.isEmpty()) {
         return;
      }
      Font font = mc.font;
      float now = (float)clientTicks + dt.getGameTimeDeltaPartialTick(false);
      int screenW = mc.getWindow().getGuiScaledWidth();
      int bottom = mc.getWindow().getGuiScaledHeight() - 6;
      List<AbilityMessagesRenderer.StatusEntry> statuses = new ArrayList<>(STATUS.values());
      int[] plaque = AbilityBarRenderer.selectedPlaqueBounds();
      if (plaque != null) {
         int widest = 0;

         for (AbilityMessagesRenderer.StatusEntry entry : statuses) {
            widest = Math.max(widest, statusWidth(font, entry.data));
         }

         for (AbilityMessagesRenderer.FeedEntry entry : FEED) {
            widest = Math.max(widest, feedWidth(font, entry));
         }

         if (screenW - 6 - widest < plaque[0] + plaque[2] + 2) {
            bottom = Math.min(bottom, plaque[1] - 4);
         }
      }

      for (int i = statuses.size() - 1; i >= 0; i--) {
         AbilityMessagesRenderer.StatusEntry entry = statuses.get(i);
         float alpha = statusAlpha(entry, now);
         int h = statusHeight(entry.data);
         int y = bottom - h;
         if (alpha > 0.05F) {
            renderStatus(g, font, entry.data, screenW - 6 - statusWidth(font, entry.data), y, alpha, now);
         }

         bottom = y - 3;
      }

      bottom -= 2;

      for (int i = FEED.size() - 1; i >= 0; i--) {
         AbilityMessagesRenderer.FeedEntry entry = FEED.get(i);
         List<FormattedCharSequence> lines = font.split(entry.message, 180);
         if (lines.isEmpty()) {
            continue;
         }
         if (lines.size() > 3) {
            lines = lines.subList(0, 3);
         }

         String counter = entry.count > 1 ? " ×" + entry.count : "";
         int textW = 0;

         for (int l = 0; l < lines.size(); l++) {
            int lw = font.width(lines.get(l)) + (l == lines.size() - 1 ? font.width(counter) : 0);
            textW = Math.max(textW, lw);
         }

         int w = textW + 14;
         int h = 6 + lines.size() * 10;
         int y = bottom - h;
         bottom = y - 2;
         float alpha = feedAlpha(entry, now);
         if (alpha <= 0.05F) {
            continue;
         }
         float slide = HudTheme.smoothstep((now - (float)entry.born) / 4.0F);
         int x = screenW - 6 - w + Math.round((1.0F - slide) * 20.0F);
         renderFeedEntry(g, font, entry, lines, counter, x, y, w, h, alpha);
      }
   }

   private static int feedWidth(Font font, AbilityMessagesRenderer.FeedEntry entry) {
      List<FormattedCharSequence> lines = font.split(entry.message, 180);
      if (lines.isEmpty()) {
         return 0;
      } else {
         if (lines.size() > 3) {
            lines = lines.subList(0, 3);
         }

         String counter = entry.count > 1 ? " ×" + entry.count : "";
         int textW = 0;

         for (int l = 0; l < lines.size(); l++) {
            textW = Math.max(textW, font.width(lines.get(l)) + (l == lines.size() - 1 ? font.width(counter) : 0));
         }

         return textW + 14;
      }
   }

   private static int lifeOf(AbilityMessagesRenderer.FeedEntry entry) {
      return Math.max(100, Math.min(300, entry.message.getString().length() * 3));
   }

   private static float feedAlpha(AbilityMessagesRenderer.FeedEntry entry, float now) {
      float fadeIn = HudTheme.clamp01((now - (float)entry.born) / 4.0F);
      float age = now - (float)entry.updated;
      int life = lifeOf(entry);
      float fadeOut = age <= life ? 1.0F : 1.0F - (age - life) / 20.0F;
      return HudTheme.clamp01(Math.min(fadeIn, fadeOut));
   }

   private static float statusAlpha(AbilityMessagesRenderer.StatusEntry entry, float now) {
      float fadeIn = HudTheme.clamp01((now - (float)entry.born) / 5.0F);
      float age = now - (float)entry.updated;
      float fadeOut = age <= entry.data.ticks() ? 1.0F : 1.0F - (age - entry.data.ticks()) / 5.0F;
      return HudTheme.clamp01(Math.min(fadeIn, fadeOut));
   }

   private static void renderFeedEntry(
      GuiGraphics g,
      Font font,
      AbilityMessagesRenderer.FeedEntry entry,
      List<FormattedCharSequence> lines,
      String counter,
      int x,
      int y,
      int w,
      int h,
      float alpha
   ) {
      RenderSystem.enableBlend();
      g.setColor(1.0F, 1.0F, 1.0F, alpha);
      g.blitSprite(PLATE, x, y, w, h);
      g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
      g.fill(x + 3, y + 3, x + 5, y + h - 3, HudTheme.withAlpha(accentOf(entry.message), alpha));

      for (int l = 0; l < lines.size(); l++) {
         int ty = y + 4 + l * 10;
         g.drawString(font, lines.get(l), x + 9, ty, HudTheme.withAlpha(-2568004, alpha), true);
         if (l == lines.size() - 1 && !counter.isEmpty()) {
            g.drawString(font, counter, x + 9 + font.width(lines.get(l)), ty, HudTheme.withAlpha(-7567758, alpha), true);
         }
      }
   }

   private static int statusHeight(AbilityStatusPacket data) {
      int h = 29;
      if (data.progress() >= 0.0F) {
         h += 12;
      }

      if (data.marks() > 0) {
         h += 7;
      }

      return h;
   }

   private static int statusWidth(Font font, AbilityStatusPacket data) {
      int title = font.width(data.title().copy().withStyle(ChatFormatting.BOLD));
      return Math.max(132, title + font.width(data.value()) + 22);
   }

   private static void renderStatus(GuiGraphics g, Font font, AbilityStatusPacket data, int x, int y, float alpha, float now) {
      int w = statusWidth(font, data);
      int h = statusHeight(data);
      int color = data.color() | 0xFF000000;
      RenderSystem.enableBlend();
      g.setColor(1.0F, 1.0F, 1.0F, alpha);
      g.blitSprite(DRAWER, x, y, w, h);
      g.blitSprite(DIVIDER, x + 5, y + 17, w - 10, 5);
      g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
      Component value = data.value();
      int valueW = font.width(value);
      int titleMax = w - 16 - valueW - 4;
      Component title = data.title().copy().withStyle(ChatFormatting.BOLD);
      FormattedCharSequence titleLine = font.split(title, Math.max(20, titleMax)).stream().findFirst().orElse(FormattedCharSequence.EMPTY);
      g.drawString(font, titleLine, x + 7, y + 6, HudTheme.withAlpha(-731766, alpha), true);
      g.drawString(font, value, x + w - 7 - valueW, y + 6, HudTheme.withAlpha(-11152, alpha), true);
      int cy = y + 25;
      if (data.progress() >= 0.0F) {
         if (alpha > 0.6F) {
            HudWidgets.drawTube(g, x + 6, cy, w - 12, 10, data.progress(), color, now, false);
         }

         cy += 12;
      }

      if (data.marks() > 0) {
         int gap = 2;
         int pipW = (w - 12 - (data.marks() - 1) * gap) / data.marks();

         for (int i = 0; i < data.marks(); i++) {
            int px = x + 6 + i * (pipW + gap);
            boolean lit = i < data.litMarks();
            g.fill(px, cy, px + pipW, cy + 4, HudTheme.withAlpha(-16053747, alpha * 0.8F));
            g.fill(px + 1, cy + 1, px + pipW - 1, cy + 3, lit ? HudTheme.withAlpha(color, alpha) : HudTheme.withAlpha(-7567758, alpha * 0.4F));
         }
      }
   }

   private static final class FeedEntry {
      String key;
      Component message;
      int count = 1;
      long born;
      long updated;
   }

   private static final class StatusEntry {
      AbilityStatusPacket data;
      long born;
      long updated;
   }
}
