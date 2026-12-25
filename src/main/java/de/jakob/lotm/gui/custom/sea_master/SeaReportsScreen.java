package de.jakob.lotm.gui.custom.sea_master;

import de.jakob.lotm.network.packets.toClient.OpenSeaReportsPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;

public class SeaReportsScreen extends Screen {
   private static final String[] TABS = new String[]{"intruders", "abilities", "deaths", "map"};
   private static final int MAP_TAB = 3;
   private static final int[] DOT_COLORS = new int[]{-11446, -4953089, -46518};
   private static final int DOT = 2;
   private static final int KINGDOM = -15844782;
   private static final int TOWER = -8396545;
   private static final int PLAYER = -1;
   private static final int PANEL_WIDTH = 300;
   private static final int TAB_WIDTH = 74;
   private static final int TAB_HEIGHT = 20;
   private static final int LINE_HEIGHT = 10;
   private static final int ENTRY_GAP = 6;
   private static final int TEXT = -2560769;
   private static final int AGE = -8410936;
   private static final int BACKGROUND = -1073211358;
   private static final int BORDER = -13653816;
   private static final double MIN_ZOOM = 1.0;
   private static final double ZOOM_STEP = 1.25;
   private static final int MAP_MARGIN = 30;
   private final List<Integer> tabs;
   private final List<Component> texts;
   private final List<Long> ages;
   private final OpenSeaReportsPacket packet;
   private int tab;
   private int scroll;
   private double zoom = -1.0;
   private double viewX;
   private double viewZ;

   public SeaReportsScreen(OpenSeaReportsPacket packet, List<Component> texts) {
      super(Component.translatable("lotmcraft.sea_master.reports"));
      this.packet = packet;
      this.tabs = packet.tabs();
      this.texts = texts;
      this.ages = packet.ages();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private int panelTop() {
      return this.height / 6 + 20 + 6;
   }

   private int panelBottom() {
      return this.height - this.height / 6;
   }

   private int panelWidth() {
      return this.tab != 3 ? 300 : Math.max(300, Math.min(this.width - 40, this.panelBottom() - this.panelTop() + 30));
   }

   private int mapHalf() {
      return (Math.min(this.panelWidth(), this.panelBottom() - this.panelTop()) - 30) / 2;
   }

   private int mapCenterY() {
      return (this.panelTop() + this.panelBottom()) / 2 - 6;
   }

   private double maxZoom() {
      return Math.max(1.0, this.packet.radius() / 16.0);
   }

   private double scale() {
      return (double)this.mapHalf() / Math.max(1, this.packet.radius()) * this.zoom;
   }

   private void fitView() {
      this.viewX = this.packet.centerX();
      this.viewZ = this.packet.centerZ();
      double far = 0.0;

      for (int i = 0; i < this.tabs.size(); i++) {
         if (this.packet.located().get(i)) {
            far = Math.max(
               far, (double)Math.max(Math.abs(this.packet.xs().get(i) - this.packet.centerX()), Math.abs(this.packet.zs().get(i) - this.packet.centerZ()))
            );
         }
      }

      this.zoom = far <= 0.0 ? 1.0 : Math.max(1.0, Math.min(this.maxZoom(), this.packet.radius() / (far * 1.25 + 8.0)));
   }

   private void clampView() {
      double radius = Math.max(1, this.packet.radius());
      this.viewX = Math.max(this.packet.centerX() - radius, Math.min(this.packet.centerX() + radius, this.viewX));
      this.viewZ = Math.max(this.packet.centerZ() - radius, Math.min(this.packet.centerZ() + radius, this.viewZ));
   }

   private boolean overMap(double mouseX, double mouseY) {
      int half = this.mapHalf();
      return Math.abs(mouseX - this.width / 2.0) <= half && Math.abs(mouseY - this.mapCenterY()) <= half;
   }

   private int count(int index) {
      int count = 0;

      for (int value : this.tabs) {
         if (value == index) {
            count++;
         }
      }

      return count;
   }

   protected void init() {
      this.clearWidgets();
      int left = this.width / 2 - (74 * TABS.length + 4 * (TABS.length - 1)) / 2;

      for (int i = 0; i < TABS.length; i++) {
         int index = i;
         Component label = i == 3
            ? Component.translatable("lotmcraft.sea_master.reports." + TABS[i])
            : Component.translatable("lotmcraft.sea_master.reports." + TABS[i]).append(" (" + this.count(i) + ")");
         Button button = Button.builder(label, b -> {
            this.tab = index;
            this.scroll = 0;
            this.init();
         }).bounds(left + i * 78, this.height / 6, 74, 20).build();
         button.active = index != this.tab;
         this.addRenderableWidget(button);
      }
   }

   private static Component age(long seconds) {
      if (seconds < 60L) {
         return Component.translatable("lotmcraft.sea_master.reports.seconds_ago", new Object[]{seconds});
      } else {
         return seconds < 3600L
            ? Component.translatable("lotmcraft.sea_master.reports.minutes_ago", new Object[]{seconds / 60L})
            : Component.translatable("lotmcraft.sea_master.reports.hours_ago", new Object[]{seconds / 3600L});
      }
   }

   private List<FormattedCharSequence[]> entries() {
      List<FormattedCharSequence[]> entries = new ArrayList<>();

      for (int i = this.texts.size() - 1; i >= 0; i--) {
         if (this.tabs.get(i) == this.tab) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            lines.add(age(this.ages.get(i)).getVisualOrderText());
            lines.addAll(this.font.split((FormattedText)this.texts.get(i), 288));
            entries.add(lines.toArray(new FormattedCharSequence[0]));
         }
      }

      return entries;
   }

   private int contentHeight(List<FormattedCharSequence[]> entries) {
      int total = 0;

      for (FormattedCharSequence[] entry : entries) {
         total += entry.length * 10 + 6;
      }

      return total;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (this.tab == 3) {
         if (this.zoom < 0.0) {
            this.fitView();
         }

         double scale = this.scale();
         double worldX = this.viewX + (mouseX - this.width / 2.0) / scale;
         double worldZ = this.viewZ + (mouseY - this.mapCenterY()) / scale;
         this.zoom = Math.max(1.0, Math.min(this.maxZoom(), scrollY > 0.0 ? this.zoom * 1.25 : this.zoom / 1.25));
         scale = this.scale();
         this.viewX = worldX - (mouseX - this.width / 2.0) / scale;
         this.viewZ = worldZ - (mouseY - this.mapCenterY()) / scale;
         this.clampView();
         return true;
      } else {
         int visible = this.panelBottom() - this.panelTop() - 8;
         int max = Math.max(0, this.contentHeight(this.entries()) - visible);
         this.scroll = (int)Math.max(0.0, Math.min((double)max, this.scroll - scrollY * 10.0 * 2.0));
         return true;
      }
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (this.tab == 3 && button == 0 && this.zoom > 0.0) {
         double scale = this.scale();
         this.viewX -= dragX / scale;
         this.viewZ -= dragY / scale;
         this.clampView();
         return true;
      } else {
         return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (this.tab == 3 && button == 1 && this.overMap(mouseX, mouseY)) {
         this.fitView();
         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      int panelWidth = this.panelWidth();
      int left = this.width / 2 - panelWidth / 2;
      int top = this.panelTop();
      int bottom = this.panelBottom();
      graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 6 - 14, -2560769);
      graphics.fill(left - 1, top - 1, left + panelWidth + 1, bottom + 1, -13653816);
      graphics.fill(left, top, left + panelWidth, bottom, -1073211358);
      if (this.tab == 3) {
         this.renderMap(graphics, mouseX, mouseY, top, bottom);
      } else {
         List<FormattedCharSequence[]> entries = this.entries();
         if (entries.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable("lotmcraft.sea_master.menu.empty"), this.width / 2, (top + bottom) / 2, -2560769);
         } else {
            graphics.enableScissor(left, top + 4, left + 300, bottom - 4);
            int y = top + 4 - this.scroll;

            for (FormattedCharSequence[] entry : entries) {
               for (int line = 0; line < entry.length; line++) {
                  if (y + 10 > top && y < bottom) {
                     graphics.drawString(this.font, entry[line], left + 6, y, line == 0 ? -8410936 : -2560769, false);
                  }

                  y += 10;
               }

               y += 6;
            }

            graphics.disableScissor();
         }
      }
   }

   private void renderMap(GuiGraphics graphics, int mouseX, int mouseY, int top, int bottom) {
      if (this.zoom < 0.0) {
         this.fitView();
      }

      int centerX = this.width / 2;
      int centerY = this.mapCenterY();
      int half = this.mapHalf();
      double scale = this.scale();
      int kingdomX = centerX + (int)Math.round((this.packet.centerX() - this.viewX) * scale);
      int kingdomY = centerY + (int)Math.round((this.packet.centerZ() - this.viewZ) * scale);
      if (this.packet.kingdom()) {
         double radius = half * this.zoom;

         for (int y = centerY - half; y <= centerY + half; y++) {
            double dy = y - kingdomY;
            if (!(Math.abs(dy) > radius)) {
               int span = (int)Math.sqrt(radius * radius - dy * dy);
               int from = Math.max(centerX - half, kingdomX - span);
               int to = Math.min(centerX + half + 1, kingdomX + span + 1);
               if (from < to) {
                  graphics.fill(from, y, to, y + 1, -15844782);
               }
            }
         }

         if (Math.abs(kingdomX - centerX) <= half && Math.abs(kingdomY - centerY) <= half) {
            graphics.fill(kingdomX - 2, kingdomY - 2, kingdomX + 3, kingdomY + 3, -8396545);
         }
      } else {
         graphics.drawCenteredString(this.font, Component.translatable("lotmcraft.sea_master.reports.no_kingdom"), centerX, top + 6, -2560769);
      }

      Component hovered = null;

      for (int i = 0; i < this.tabs.size(); i++) {
         if (this.packet.located().get(i)) {
            int x = centerX + (int)Math.round((this.packet.xs().get(i).intValue() - this.viewX) * scale);
            int yx = centerY + (int)Math.round((this.packet.zs().get(i).intValue() - this.viewZ) * scale);
            if (Math.abs(x - centerX) <= half && Math.abs(yx - centerY) <= half) {
               int color = DOT_COLORS[Math.max(0, Math.min(DOT_COLORS.length - 1, this.tabs.get(i)))];
               graphics.fill(x - 2, yx - 2, x + 2 + 1, yx + 2 + 1, color);
               if (Math.abs(mouseX - x) <= 3 && Math.abs(mouseY - yx) <= 3) {
                  hovered = age(this.ages.get(i)).copy().append(" ").append(this.texts.get(i));
               }
            }
         }
      }

      int px = centerX + (int)Math.round((this.packet.playerX() - this.viewX) * scale);
      int py = centerY + (int)Math.round((this.packet.playerZ() - this.viewZ) * scale);
      if (Math.abs(px - centerX) <= half && Math.abs(py - centerY) <= half) {
         graphics.fill(px - 1, py - 3, px + 2, py + 4, -1);
         graphics.fill(px - 3, py - 1, px + 4, py + 2, -1);
      }

      int legendY = bottom - 12;
      int legendX = this.width / 2 - this.panelWidth() / 2 + 6;

      for (int ix = 0; ix < DOT_COLORS.length; ix++) {
         graphics.fill(legendX, legendY + 2, legendX + 5, legendY + 7, DOT_COLORS[ix]);
         Component name = Component.translatable("lotmcraft.sea_master.reports." + TABS[ix]);
         graphics.drawString(this.font, name, legendX + 8, legendY, -2560769, false);
         legendX += 14 + this.font.width(name);
      }

      String zoomText = "x" + (this.zoom < 10.0 ? String.format(Locale.ROOT, "%.1f", this.zoom) : String.valueOf(Math.round(this.zoom)));
      graphics.drawString(this.font, zoomText, this.width / 2 + this.panelWidth() / 2 - 6 - this.font.width(zoomText), legendY, -8410936, false);
      if (hovered != null) {
         graphics.renderTooltip(this.font, this.font.split(hovered, 300), mouseX, mouseY);
      }
   }
}
