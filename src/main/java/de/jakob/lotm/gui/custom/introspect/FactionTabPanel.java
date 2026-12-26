package de.jakob.lotm.gui.custom.introspect;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.faction.CallForHelp;
import de.jakob.lotm.faction.ClientFactions;
import de.jakob.lotm.faction.FactionData;
import de.jakob.lotm.faction.FactionRank;
import de.jakob.lotm.faction.MemberCommand;
import de.jakob.lotm.faction.PlayerFactions;
import de.jakob.lotm.faction.Standing;
import de.jakob.lotm.faction.mission.FactionMission;
import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.CallForHelpPacket;
import de.jakob.lotm.network.packets.toServer.CommandMembersPacket;
import java.text.DateFormat;
import java.util.Date;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;

public class FactionTabPanel {
   public static final int WIDTH = 170;
   public static final int HEIGHT = 249;
   private static final int LINE_H = 10;
   private static final int TEXT_HEADING = -731766;
   private static final int TEXT_BODY = -2568004;
   private static final int TEXT_DIM = -7567758;
   private static final int GOOD = -7350636;
   private static final int BAD = -2065814;
   private static final int RULE = 1725540687;
   private static final ResourceLocation SPR_DRAWER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/drawer");
   private boolean reputationView = false;

   private static String key(String suffix) {
      return "gui.lotmcraft.faction_tab." + suffix;
   }

   public static boolean available() {
      return Minecraft.getInstance().player != null;
   }

   public void render(GuiGraphics g, Font font, int px, int py, int mouseX, int mouseY) {
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         FactionData data = PlayerFactions.get(player);
         boolean member = data.isMember();
         if (!member) {
            this.reputationView = true;
         }

         RenderSystem.enableBlend();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         g.blitSprite(SPR_DRAWER, px, py, 170, 249);
         viewButton(g, font, px + 5, py + 5, Component.translatable(key("mine")), !this.reputationView, member, mouseX, mouseY);
         viewButton(g, font, px + 85 + 1, py + 5, Component.translatable(key("reputation")), this.reputationView, true, mouseX, mouseY);
         g.fill(px + 4, py + 20, px + 170 - 4, py + 21, 1725540687);
         if (this.reputationView) {
            renderReputation(g, font, px, py + 25, data, member, mouseX, mouseY);
         } else {
            this.renderMine(g, font, px, py, data, player, mouseX, mouseY);
         }

         boolean overMine = mouseX >= px + 5 && mouseX < px + 85 - 1 && mouseY >= py + 5 && mouseY < py + 18;
         if (!member && overMine) {
            g.renderTooltip(font, Component.translatable(key("not_member")), mouseX, mouseY);
         }
      }
   }

   private static void viewButton(GuiGraphics g, Font font, int x, int y, Component label, boolean selected, boolean enabled, int mouseX, int mouseY) {
      int w = 79;
      int h = 13;
      boolean hover = enabled && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
      g.fill(x, y, x + w, y + h, selected ? -2512561 : (hover ? -7572414 : -11911638));
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, selected ? -12964324 : -14542062);
      int color = selected ? -731766 : (enabled ? -7567758 : -11580866);
      BrassUi.drawCenteredShadow(g, font, BrassUi.ellipsize(font, label, w - 4), x + w / 2, y + 3, color);
   }

   private void renderMine(GuiGraphics g, Font font, int px, int py, FactionData data, Player player, int mouseX, int mouseY) {
      int y = py + 25;
      String id = data.getFaction();
      int color = ClientFactions.color(id);
      int x = px + 6;
      int right = px + 170 - 6;
      BrassUi.monogram(g, font, Component.translatable("faction.lotmcraft." + id).getString(), x, y, 26, 26, color);
      g.fill(x, y, x + 26, y + 1, 0xFF000000 | color);
      g.fill(x, y + 25, x + 26, y + 26, 0xFF000000 | color);
      Component name = Component.translatable("faction.lotmcraft." + id).withStyle(ChatFormatting.BOLD);
      g.drawString(font, BrassUi.ellipsize(font, name, right - x - 30), x + 30, y + 2, 0xFF000000 | color, true);
      Component joined = data.getJoinedAt() > 0L
         ? Component.translatable(key("joined"), new Object[]{DateFormat.getDateInstance(2).format(new Date(data.getJoinedAt()))})
         : Component.empty();
      g.drawString(font, BrassUi.ellipsize(font, joined, right - x - 30), x + 30, y + 14, -7567758, false);
      y += 31;
      g.drawString(font, Component.translatable(key("rank"), new Object[]{rankTitle(id, data.getRank())}), x, y, -731766, false);
      y += 12;
      PlayerFactions.PromotionCheck check = PlayerFactions.checkPromotion(player);
      FactionRank next = check.next();
      if (next == null) {
         g.drawString(font, Component.translatable(key("top_rank")), x, y, -7567758, false);
         y += 10;
      } else {
         g.drawString(font, BrassUi.ellipsize(font, Component.translatable(key("next"), new Object[]{rankTitle(id, next)}), right - x), x, y, -2568004, false);
         y += 10;
         y = requirement(
            g,
            font,
            x + 4,
            y,
            check.missions(),
            Component.translatable(key("req.missions"), new Object[]{data.getMissionsCompleted(), next.requiredMissions()})
         );
         y = requirement(
            g, font, x + 4, y, check.points(), Component.translatable(key("req.points"), new Object[]{data.getTotalPointsEarned(), next.requiredPoints()})
         );
         y = requirement(g, font, x + 4, y, check.sequence(), Component.translatable(key("req.sequence"), new Object[]{next.maxSequence()}));
         if (next.needsPromotionMission()) {
            y = requirement(g, font, x + 4, y, check.promotionMission(), Component.translatable(key("req.promotion")));
         }
      }

      y += 3;
      g.fill(px + 4, y, px + 170 - 4, y + 1, 1725540687);
      y += 4;
      g.drawString(font, Component.translatable(key("missions_done"), new Object[]{data.getMissionsCompleted()}), x, y, -2568004, false);
      y += 10;
      g.drawString(
         font,
         BrassUi.ellipsize(font, Component.translatable(key("points"), new Object[]{data.getPoints(), data.getTotalPointsEarned()}), right - x),
         x,
         y,
         -3695617,
         false
      );
      y += 13;
      g.fill(px + 4, y, px + 170 - 4, y + 1, 1725540687);
      y += 4;
      g.drawString(
         font, Component.translatable(key("active"), new Object[]{data.getActiveMissions().size(), 3}).withStyle(ChatFormatting.BOLD), x, y, -731766, false
      );
      y += 11;
      if (data.getActiveMissions().isEmpty()) {
         g.drawString(font, Component.translatable(key("no_active")).withStyle(ChatFormatting.ITALIC), x + 4, y, -7567758, false);
         y += 10;
      }

      Component hover = null;

      for (FactionMission m : data.getActiveMissions()) {
         Component line = m.title()
            .copy()
            .append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
            .append(m.status(player).copy().withColor(m.ready(player) ? 9426580 : 9209458));
         g.drawString(font, BrassUi.ellipsize(font, line, right - x - 4), x + 4, y, m.promotion() ? -11152 : -2568004, false);
         if (mouseX >= x && mouseX < right && mouseY >= y - 1 && mouseY < y + 10) {
            hover = m.describe().copy().append("\n").append(m.status(player));
         }

         y += 11;
      }

      if (data.getRank().atLeast(MemberCommand.MIN_RANK)) {
         int by = commandY(py);
         helpButton(g, font, px + 6, by, Component.translatable(key("command")), true, mouseX, mouseY);
         if (inHelp(mouseX, mouseY, px + 6, by)) {
            hover = Component.translatable(key("command_tooltip"));
         }
      }

      if (data.getRank().atLeast(CallForHelp.MIN_RANK)) {
         int by = helpY(py);
         long left = data.getHelpReadyAt() - player.level().getGameTime();
         boolean ready = left <= 0L;
         Component label = ready
            ? Component.translatable(key("help"))
            : Component.translatable(key("help_wait"), new Object[]{left / 20L / 60L, String.format("%02d", left / 20L % 60L)});
         helpButton(g, font, px + 6, by, label, ready, mouseX, mouseY);
         if (inHelp(mouseX, mouseY, px + 6, by)) {
            hover = Component.translatable(key("help_tooltip"));
         }
      }

      if (hover != null) {
         g.renderTooltip(font, font.split(hover, 200), mouseX, mouseY);
      }
   }

   private static int helpY(int py) {
      return py + 249 - 24;
   }

   private static int commandY(int py) {
      return helpY(py) - 17;
   }

   private static int requirement(GuiGraphics g, Font font, int x, int y, boolean met, Component text) {
      g.drawString(font, met ? "✔" : "✘", x, y, met ? -7350636 : -2065814, false);
      g.drawString(font, BrassUi.ellipsize(font, text, 146), x + 10, y, met ? -2568004 : -7567758, false);
      return y + 10;
   }

   private static void helpButton(GuiGraphics g, Font font, int x, int y, Component label, boolean enabled, int mouseX, int mouseY) {
      int w = 158;
      int h = 14;
      boolean hover = enabled && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
      g.fill(x, y, x + w, y + h, enabled ? (hover ? -7350636 : -2512561) : -11910088);
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, hover ? -12963808 : -14542062);
      BrassUi.drawCenteredShadow(g, font, label, x + w / 2, y + 3, enabled ? -731766 : -7567758);
   }

   private static boolean inHelp(double mouseX, double mouseY, int x, int y) {
      return mouseX >= x && mouseX < x + 170 - 12 && mouseY >= y && mouseY < y + 14;
   }

   private static void renderReputation(GuiGraphics g, Font font, int px, int y, FactionData data, boolean member, int mouseX, int mouseY) {
      int x = px + 6;
      int right = px + 170 - 6;
      Component hover = null;
      if (!member) {
         for (FormattedCharSequence line : font.split(Component.translatable(key("not_member_hint")), right - x)) {
            g.drawString(font, line, x, y, -7567758, false);
            y += 10;
         }

         y += 3;
      }

      for (String id : ClientFactions.ids()) {
         int value = data.getReputation(id);
         Standing standing = Standing.of(value);
         boolean own = data.isMemberOf(id);
         Component name = Component.translatable("faction.lotmcraft." + id);
         if (own) {
            name = Component.literal("★ ").append(name);
         }

         String number = (value > 0 ? "+" : "") + value;
         int numberW = font.width(number);
         g.drawString(font, BrassUi.ellipsize(font, name, right - x - numberW - 6), x, y, own ? -731766 : -2568004, false);
         g.drawString(font, number, right - numberW, y, standingColor(standing), false);
         if (mouseX >= x && mouseX < right && mouseY >= y - 1 && mouseY < y + 10 - 1) {
            hover = Component.translatable("faction.lotmcraft." + id).append(": ").append(standing.title());
         }

         y += 12;
      }

      if (hover != null) {
         g.renderTooltip(font, hover, mouseX, mouseY);
      }
   }

   public static int standingColor(Standing standing) {
      return switch (standing) {
         case HOSTILE -> -2076592;
         case DISLIKED -> -2056112;
         case NEUTRAL -> -2568004;
         case FRIENDLY -> -7350636;
         case HONORED -> -9445152;
      };
   }

   private static Component rankTitle(String factionId, FactionRank rank) {
      return Component.translatableWithFallback("faction.lotmcraft." + factionId + ".rank." + rank.getSerializedName(), rank.genericTitle().getString());
   }

   public boolean mouseClicked(double mouseX, double mouseY, int px, int py) {
      Minecraft mc = Minecraft.getInstance();
      Player player = mc.player;
      if (player == null) {
         return false;
      } else {
         int w = 79;
         if (mouseY >= py + 5 && mouseY < py + 18) {
            if (mouseX >= px + 5 && mouseX < px + 5 + w) {
               return PlayerFactions.get(player).isMember() && this.setView(false);
            }

            if (mouseX >= px + 85 + 1 && mouseX < px + 85 + 1 + w) {
               return this.setView(true);
            }
         }

         FactionData data = PlayerFactions.get(player);
         if (!this.reputationView && data.isMember() && data.getRank().atLeast(MemberCommand.MIN_RANK) && inHelp(mouseX, mouseY, px + 6, commandY(py))) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            PacketHandler.sendToServer(new CommandMembersPacket());
            return true;
         } else if (!this.reputationView
            && data.getRank().atLeast(CallForHelp.MIN_RANK)
            && inHelp(mouseX, mouseY, px + 6, helpY(py))
            && data.getHelpReadyAt() <= player.level().getGameTime()) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            PacketHandler.sendToServer(new CallForHelpPacket());
            return true;
         } else {
            return false;
         }
      }
   }

   private boolean setView(boolean reputation) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      this.reputationView = reputation;
      return true;
   }
}
