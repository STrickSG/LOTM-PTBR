package de.jakob.lotm.gui.custom.faction;

import de.jakob.lotm.faction.ClientFactions;
import de.jakob.lotm.faction.FactionData;
import de.jakob.lotm.faction.FactionMissions;
import de.jakob.lotm.faction.PlayerFactions;
import de.jakob.lotm.faction.mission.FactionMission;
import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenMissionsPacket;
import de.jakob.lotm.network.packets.toServer.MissionActionPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class MissionScreen extends Screen {
   private static final int WIDTH = 340;
   private static final int SIDE = 12;
   private static final int LIST_TOP = 50;
   private static final int HEADER_H = 16;
   private static final int ROW_H = 34;
   private static final int ROW_STEP = 36;
   private static final int FOOTER = 24;
   private static final int RAIL_W = 8;
   private static final int PILL_W = 54;
   private static final int PILL_H = 14;
   private static final long CONFIRM_MS = 3000L;
   private OpenMissionsPacket data;
   private int left;
   private int top;
   private int height2;
   private double scroll;
   private String confirmAbandon = "";
   private long confirmUntil;

   private MissionScreen(OpenMissionsPacket data) {
      super(data.title());
      this.data = data;
   }

   public static void receive(OpenMissionsPacket packet) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.screen instanceof MissionScreen screen && screen.data.npcId() == packet.npcId() && screen.data.boardPos() == packet.boardPos()) {
         screen.data = packet;
         screen.clampScroll();
      } else {
         mc.setScreen(new MissionScreen(packet));
      }
   }

   protected void init() {
      this.height2 = Math.min(this.height - 16, 300);
      this.left = (this.width - 340) / 2;
      this.top = (this.height - this.height2) / 2;
      this.clampScroll();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private FactionData factionData() {
      Player player = Minecraft.getInstance().player;
      return player == null ? new FactionData() : PlayerFactions.get(player);
   }

   private List<MissionScreen.Entry> entries() {
      FactionData fd = this.factionData();
      List<MissionScreen.Entry> out = new ArrayList<>();
      out.add(MissionScreen.Entry.heading(Component.translatable("faction.lotmcraft.mission.screen.active", new Object[]{fd.getActiveMissions().size(), 3})));

      for (FactionMission m : fd.getActiveMissions()) {
         out.add(MissionScreen.Entry.mission(m, true));
      }

      if (fd.getActiveMissions().isEmpty()) {
         out.add(MissionScreen.Entry.note(Component.translatable("faction.lotmcraft.mission.screen.none_active")));
      }

      out.add(MissionScreen.Entry.heading(Component.translatable("faction.lotmcraft.mission.screen.offered")));

      for (FactionMission m : fd.getBoard()) {
         out.add(MissionScreen.Entry.mission(m, false));
      }

      if (fd.getBoard().isEmpty()) {
         out.add(MissionScreen.Entry.note(Component.translatable("faction.lotmcraft.mission.screen.none_offered")));
      }

      return out;
   }

   private static int entryHeight(MissionScreen.Entry e) {
      return e.kind() == MissionScreen.Kind.MISSION ? 36 : 16;
   }

   private int listX() {
      return this.left + 12;
   }

   private int listY() {
      return this.top + 50;
   }

   private int listW() {
      return 304;
   }

   private int listH() {
      return this.height2 - 50 - 24;
   }

   private int contentH() {
      int h = 0;

      for (MissionScreen.Entry e : this.entries()) {
         h += entryHeight(e);
      }

      return h;
   }

   private int maxScroll() {
      return Math.max(0, this.contentH() - this.listH());
   }

   private void clampScroll() {
      this.scroll = Mth.clamp(this.scroll, 0.0, this.maxScroll());
   }

   private int reportX() {
      return this.listX() + this.listW() - 4 - 54;
   }

   private int abandonX() {
      return this.reportX();
   }

   private boolean inList(double mouseX, double mouseY) {
      return mouseX >= this.listX() && mouseX < this.listX() + this.listW() && mouseY >= this.listY() && mouseY < this.listY() + this.listH();
   }

   private static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      BrassUi.vignette(g, this.width, this.height);
   }

   public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         int accent = 0xFF000000 | ClientFactions.color(this.data.factionId());
         FactionData fd = this.factionData();
         BrassUi.frame(g, this.left, this.top, 340, this.height2);
         int plateW = 308;
         int plateX = this.left + (340 - plateW) / 2;
         BrassUi.nameplate(g, plateX, this.top + 12, plateW, 22);
         BrassUi.drawCenteredShadow(g, this.font, BrassUi.ellipsize(this.font, this.data.title(), plateW - 22), this.left + 170, this.top + 19, -11152);
         Component sub = Component.translatable("faction.lotmcraft.mission.screen.points", new Object[]{fd.getPoints()});
         BrassUi.ornamentedCentered(g, this.font, sub, this.left + 170, this.top + 37, accent);
         BrassUi.inset(g, this.listX() - 2, this.listY() - 2, this.listW() + 4, this.listH() + 4);
         g.enableScissor(this.listX(), this.listY(), this.listX() + this.listW(), this.listY() + this.listH());
         Component tooltip = null;
         int y = this.listY() - (int)this.scroll;
         boolean full = fd.getActiveMissions().size() >= 3;

         for (MissionScreen.Entry e : this.entries()) {
            int h = entryHeight(e);
            if (y + h >= this.listY() && y <= this.listY() + this.listH()) {
               if (e.kind() == MissionScreen.Kind.NOTE) {
                  g.drawString(this.font, e.text().copy().withStyle(ChatFormatting.ITALIC), this.listX() + 6, y + 4, -7567758, false);
               } else if (e.kind() == MissionScreen.Kind.HEADING) {
                  BrassUi.section(g, this.font, null, e.text(), this.listX() + 2, y + 4, this.listX() + this.listW() - 4, -731766);
               } else {
                  Component hover = this.renderRow(g, e, y, mouseX, mouseY, accent, full, player);
                  if (hover != null) {
                     tooltip = hover;
                  }
               }
            }

            y += h;
         }

         g.disableScissor();
         BrassUi.reset();
         if (this.maxScroll() > 0) {
            int rx = this.listX() + this.listW() + 4;
            int ry = this.listY();
            int rh = this.listH();
            BrassUi.sprite(g, BrassUi.SCROLL_RAIL, rx, ry, 8, rh);
            int knobY = ry + (int)((rh - 14) * (this.scroll / this.maxScroll()));
            BrassUi.sprite(g, BrassUi.SCROLL_KNOB, rx, knobY, 8, 14);
            BrassUi.reset();
         }

         if (!this.data.notice().getString().isEmpty()) {
            BrassUi.drawCenteredShadow(
               g, this.font, BrassUi.ellipsize(this.font, this.data.notice(), 316), this.left + 170, this.top + this.height2 - 24 + 8, -1
            );
         }

         if (tooltip != null) {
            g.renderTooltip(this.font, this.font.split(tooltip, 220), mouseX, mouseY);
         }
      }
   }

   private Component renderRow(GuiGraphics g, MissionScreen.Entry e, int y, int mouseX, int mouseY, int accent, boolean full, Player player) {
      FactionMission m = e.mission();
      int x = this.listX();
      boolean rowHover = this.inList(mouseX, mouseY) && mouseY >= y && mouseY < y + 34;
      BrassUi.drawer(g, x, y, this.listW(), 34);
      if (rowHover) {
         g.fill(x + 3, y + 3, x + this.listW() - 3, y + 34 - 3, 352321535);
      }

      if (m.promotion()) {
         g.fill(x + 3, y + 3, x + 5, y + 34 - 3, accent);
      }

      int textRight = this.reportX() - 6;
      int tx = x + 8;
      g.drawString(this.font, BrassUi.ellipsize(this.font, m.title(), textRight - tx), tx, y + 4, m.promotion() ? -11152 : -731766, true);
      g.drawString(this.font, BrassUi.ellipsize(this.font, m.describe(), textRight - tx), tx, y + 14, -2568004, false);
      Component third = e.active() ? m.status(player) : m.reward();
      int thirdColor = e.active() ? (m.ready(player) ? -7350636 : -4673898) : -3695617;
      g.drawString(this.font, BrassUi.ellipsize(this.font, third, textRight - tx), tx, y + 24, thirdColor, false);
      Component tooltip = rowHover && mouseX < textRight ? m.describe().copy().append("\n").append(m.reward()) : null;
      if (e.active()) {
         boolean ready = m.ready(player);
         this.pill(g, this.reportX(), y + 2, Component.translatable("faction.lotmcraft.mission.screen.report"), ready, -7350636, accent, mouseX, mouseY);
         boolean confirming = this.confirmAbandon.equals(m.id()) && System.currentTimeMillis() < this.confirmUntil;
         this.pill(
            g,
            this.abandonX(),
            y + 34 - 14 - 2,
            Component.translatable(confirming ? "faction.lotmcraft.mission.screen.confirm" : "faction.lotmcraft.mission.screen.abandon"),
            true,
            -2065814,
            -10859982,
            mouseX,
            mouseY
         );
      } else {
         this.pill(g, this.reportX(), y + 10, Component.translatable("faction.lotmcraft.mission.screen.accept"), !full, -7350636, accent, mouseX, mouseY);
         if (full && inside(mouseX, mouseY, this.reportX(), y + 10, 54, 14)) {
            tooltip = Component.translatable("faction.lotmcraft.mission.too_many", new Object[]{3});
         }
      }

      return tooltip;
   }

   private void pill(GuiGraphics g, int px, int py, Component label, boolean enabled, int textColor, int border, int mouseX, int mouseY) {
      boolean hover = enabled && this.inList(mouseX, mouseY) && inside(mouseX, mouseY, px, py, 54, 14);
      g.fill(px, py, px + 54, py + 14, enabled ? (hover ? -7350636 : border) : -11910088);
      g.fill(px + 1, py + 1, px + 54 - 1, py + 14 - 1, hover ? -12963808 : -14542062);
      BrassUi.drawCenteredShadow(g, this.font, BrassUi.ellipsize(this.font, label, 50), px + 27, py + 3, enabled ? textColor : -7567758);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && this.inList(mouseX, mouseY)) {
         Player player = Minecraft.getInstance().player;
         boolean full = this.factionData().getActiveMissions().size() >= 3;
         int y = this.listY() - (int)this.scroll;

         for (MissionScreen.Entry e : this.entries()) {
            FactionMission m = e.mission();
            if (m != null && player != null) {
               if (e.active()) {
                  if (inside(mouseX, mouseY, this.reportX(), y + 2, 54, 14) && m.ready(player)) {
                     return this.send(FactionMissions.Action.REPORT, m);
                  }

                  if (inside(mouseX, mouseY, this.abandonX(), y + 34 - 14 - 2, 54, 14)) {
                     if (this.confirmAbandon.equals(m.id()) && System.currentTimeMillis() < this.confirmUntil) {
                        this.confirmAbandon = "";
                        return this.send(FactionMissions.Action.ABANDON, m);
                     }

                     this.confirmAbandon = m.id();
                     this.confirmUntil = System.currentTimeMillis() + 3000L;
                     click();
                     return true;
                  }
               } else if (!full && inside(mouseX, mouseY, this.reportX(), y + 10, 54, 14)) {
                  return this.send(FactionMissions.Action.ACCEPT, m);
               }
            }

            y += entryHeight(e);
         }
      }

      if (button == 0 && this.maxScroll() > 0) {
         int rx = this.listX() + this.listW() + 4;
         if (mouseX >= rx && mouseX < rx + 8 && mouseY >= this.listY() && mouseY < this.listY() + this.listH()) {
            this.scrollToMouse(mouseY);
            return true;
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   private boolean send(FactionMissions.Action action, FactionMission mission) {
      click();
      PacketHandler.sendToServer(new MissionActionPacket(this.data.npcId(), this.data.boardPos(), action.ordinal(), mission.id()));
      return true;
   }

   private static void click() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      int rx = this.listX() + this.listW() + 4;
      if (button == 0 && this.maxScroll() > 0 && mouseX >= rx - 4 && mouseX < rx + 8 + 4) {
         this.scrollToMouse(mouseY);
         return true;
      } else {
         return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
      }
   }

   private void scrollToMouse(double mouseY) {
      double t = (mouseY - this.listY() - 7.0) / Math.max(1, this.listH() - 14);
      this.scroll = Mth.clamp(t, 0.0, 1.0) * this.maxScroll();
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scroll -= scrollY * 36.0;
      this.clampScroll();
      return true;
   }

   private record Entry(MissionScreen.Kind kind, Component text, FactionMission mission, boolean active) {
      static MissionScreen.Entry heading(Component text) {
         return new MissionScreen.Entry(MissionScreen.Kind.HEADING, text, null, false);
      }

      static MissionScreen.Entry note(Component text) {
         return new MissionScreen.Entry(MissionScreen.Kind.NOTE, text, null, false);
      }

      static MissionScreen.Entry mission(FactionMission mission, boolean active) {
         return new MissionScreen.Entry(MissionScreen.Kind.MISSION, Component.empty(), mission, active);
      }
   }

   private static enum Kind {
      HEADING,
      NOTE,
      MISSION;
   }
}
