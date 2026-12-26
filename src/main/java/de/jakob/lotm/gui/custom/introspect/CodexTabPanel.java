package de.jakob.lotm.gui.custom.introspect;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.attachments.KnowledgeComponent;
import de.jakob.lotm.attachments.MemorizedRitualsComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.gui.custom.grimoire.GrimoireScreen;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

public class CodexTabPanel {
   public static final int WIDTH = 190;
   public static final int HEIGHT = 240;
   private static final int LINE_H = 10;
   private static final int LIST_Y = 62;
   private static final int ROW_H = 17;
   private static final int BAR_H = 3;
   private static final int ANALYSIS_H = 12;
   private static final int TEXT_HEADING = -731766;
   private static final int TEXT_BODY = -2568004;
   private static final int TEXT_DIM = -7567758;
   private static final int RULE = 1725540687;
   private static final int BAR_BACK = -15068146;
   private static final int FORBIDDEN = -5232600;
   private static final int EUREKA = -7544577;
   private static final int ANALYSIS = -7557633;
   private static final int BUTTON = 1426063360;
   private static final int BUTTON_HOVER = 1720495615;
   private static final ResourceLocation SPR_DRAWER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/drawer");

   public void render(GuiGraphics g, Font font, int px, int py, int mouseX, int mouseY) {
      Player player = Minecraft.getInstance().player;
      if (player == null) {
         return;
      }
      KnowledgeComponent codex = (KnowledgeComponent)player.getData(ModAttachments.KNOWLEDGE);
      MemorizedRitualsComponent rituals = (MemorizedRitualsComponent)player.getData(ModAttachments.MEMORIZED_RITUALS);
      int sequence = ClientBeyonderCache.getSequence(player.getUUID());
      long now = player.level().getGameTime();
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      g.blitSprite(SPR_DRAWER, px, py, 190, 240);
      g.drawString(font, Component.translatable("gui.lotmcraft.codex.title").withStyle(ChatFormatting.BOLD), px + 5, py + 5, -731766, true);
      if (sequence <= 5) {
         Component label = Component.translatable("gui.lotmcraft.codex.grimoire");
         int bw = font.width(label) + 8;
         int bx = px + 190 - 5 - bw;
         boolean hover = mouseX >= bx && mouseX < bx + bw && mouseY >= py + 3 && mouseY < py + 13;
         g.fill(bx, py + 3, bx + bw, py + 13, hover ? 1720495615 : 1426063360);
         g.renderOutline(bx, py + 3, bw, 10, 1725540687);
         g.drawString(font, label, bx + 4, py + 4, -2568004, false);
      }

      g.fill(px + 4, py + 14, px + 190 - 4, py + 15, 1725540687);
      int y = py + 19;
      Component state = codex.isRestless()
         ? Component.translatable("gui.lotmcraft.codex.restless").withColor(-5232600)
         : (
            codex.getEurekaUntil() > now
               ? Component.translatable("gui.lotmcraft.codex.eureka").withColor(-7544577)
               : Component.translatable("gui.lotmcraft.codex.calm").withColor(-2568004)
         );
      g.drawString(font, state, px + 5, y, -2568004, false);
      y += 10;
      g.drawString(
         font,
         Component.translatable("gui.lotmcraft.codex.read", new Object[]{codex.readCount(), codex.ingredientCount(), rituals.getRituals().size()}),
         px + 5,
         y,
         -7567758,
         false
      );
      g.fill(px + 4, py + 62 - 5, px + 190 - 4, py + 62 - 4, 1725540687);
      List<Entry<String, Float>> known = new ArrayList<>(codex.getKnowledge().entrySet());
      known.removeIf(entry -> entry.getValue() <= 0.0F || !BeyonderData.implementedPathways.contains(entry.getKey()));
      known.sort((a, b) -> Float.compare(b.getValue(), a.getValue()));
      int barW = 176;
      Component hovered = null;
      int rowY = py + 62;
      if (known.isEmpty()) {
         g.drawString(font, Component.translatable("gui.lotmcraft.codex.empty"), px + 7, rowY, -7567758, false);
         rowY += 12;
      }

      for (Entry<String, Float> entry : known) {
         if (rowY + 17 > py + 240 - 4) {
            break;
         }

         float value = entry.getValue();
         int color = WhiteTowerUtil.pathwayColor(entry.getKey()) | 0xFF000000;
         g.drawString(font, WhiteTowerUtil.pathwayName(entry.getKey()), px + 7, rowY, -2568004, false);
         String number = format(value);
         g.drawString(font, number, px + 190 - 7 - font.width(number), rowY, -2568004, false);
         int barX = px + 7;
         int barY = rowY + 10;
         g.fill(barX, barY, barX + barW, barY + 3, -15068146);
         int fullW = Math.round(barW * value / 100.0F);
         g.fill(barX, barY, barX + fullW, barY + 3, color);
         rowY += 17;
      }

      List<Entry<String, Float>> analyzed = new ArrayList<>(codex.getAnalysis().entrySet());
      analyzed.removeIf(entry -> entry.getValue() <= 0.0F);
      analyzed.sort((a, b) -> Float.compare(b.getValue(), a.getValue()));
      if (!analyzed.isEmpty() && rowY + 20 < py + 240 - 4) {
         g.fill(px + 4, rowY, px + 190 - 4, rowY + 1, 1725540687);
         rowY += 4;
         g.drawString(font, Component.translatable("gui.lotmcraft.codex.analysis", new Object[]{analyzed.size()}), px + 5, rowY, -731766, false);
         rowY += 12;

         for (Entry<String, Float> entry : analyzed) {
            if (rowY + 12 > py + 240 - 4) {
               break;
            }

            float value = entry.getValue();
            String percent = String.format(Locale.ROOT, "%.0f%%", value);
            Component name = Component.translatable("lotmcraft." + entry.getKey());
            String clipped = font.plainSubstrByWidth(name.getString(), barW - font.width(percent) - 4);
            g.drawString(font, clipped, px + 7, rowY, -2568004, false);
            g.drawString(font, percent, px + 190 - 7 - font.width(percent), rowY, value >= 100.0F ? -731766 : -2568004, false);
            int barY = rowY + 9;
            g.fill(px + 7, barY, px + 7 + barW, barY + 1, -15068146);
            g.fill(px + 7, barY, px + 7 + Math.round(barW * value / 100.0F), barY + 1, -7557633);
            if (mouseX >= px + 4 && mouseX < px + 190 - 4 && mouseY >= rowY && mouseY < rowY + 12) {
               hovered = name.copy().withColor(-2568004);
            }

            rowY += 12;
         }
      }

      if (hovered != null) {
         g.renderTooltip(font, hovered, mouseX, mouseY);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int px, int py) {
      Minecraft minecraft = Minecraft.getInstance();
      Player player = minecraft.player;
      if (player == null || ClientBeyonderCache.getSequence(player.getUUID()) > 5) {
         return false;
      }
      int bw = minecraft.font.width(Component.translatable("gui.lotmcraft.codex.grimoire")) + 8;
      int bx = px + 190 - 5 - bw;
      if (mouseX < bx || mouseX >= bx + bw || mouseY < py + 3 || mouseY >= py + 13) {
         return false;
      }
      minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      player.closeContainer();
      minecraft.setScreen(new GrimoireScreen(-1));
      return true;
   }

   private static String format(float value) {
      return String.format(Locale.ROOT, "%.1f", value);
   }
}
