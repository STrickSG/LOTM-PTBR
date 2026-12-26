package de.jakob.lotm.gui.custom.selection_gui;

import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.network.packets.toClient.moon.OpenMoonChoicePacket;
import de.jakob.lotm.network.packets.toServer.moon.MoonChoicePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

public class MoonChoiceGui extends Screen {
   private static final int SILVER = -2562817;
   private static final int SILVER_DIM = 1725490431;
   private static final int SILVER_FAINT = 651748607;
   private static final int TEXT = -988428;
   private static final int LABEL = -2501918;
   private static final int MUTED = -6647640;
   private static final int FAINT = -10134416;
   private static final ResourceLocation MOON_EMBLEM = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/gui/icons/moon_icon.png");
   private static final ResourceLocation HERMIT_EMBLEM = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/gui/icons/hermit_icon.png");
   private static final int ROW = 28;
   private static final int SEARCH_FROM = 8;
   private static final int MAX_ROWS = 7;
   private final OpenMoonChoicePacket packet;
   private final Map<UUID, LivingEntity> entities = new HashMap<>();
   private List<Integer> shown = new ArrayList<>();
   private EditBox search;
   private double scroll;
   private int contentHeight;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int listTop;
   private int listBottom;
   private int closeX;
   private int closeY;
   private int closeW;
   private int hovered = -1;
   private final int BG_TOP;
   private final int BG_BOTTOM;
   private final int HEADER_TOP;
   private final int HEADER_BOTTOM;
   private final int BORDER;
   private final int CRIMSON;
   private final int CLOSE_HOVER;
   private final int CLOSE_IDLE;
   private final int CLOSE_BOTTOM;
   private final ResourceLocation EMBLEM;

   public MoonChoiceGui(OpenMoonChoicePacket packet) {
      super(packet.title());
      this.packet = packet;
      boolean hermit = packet.kind().startsWith("hermit_");
      this.BG_TOP = hermit ? -233566690 : -233370088;
      this.BG_BOTTOM = hermit ? -234420980 : -234289911;
      this.HEADER_TOP = hermit ? -14412742 : -13888990;
      this.HEADER_BOTTOM = hermit ? -15463902 : -15267309;
      this.BORDER = hermit ? -12704666 : -11722700;
      this.CRIMSON = hermit ? -5210881 : -706485;
      this.CLOSE_HOVER = hermit ? 1428822602 : 1429870118;
      this.CLOSE_IDLE = hermit ? 857215018 : 857739288;
      this.CLOSE_BOTTOM = hermit ? 856426520 : 856688656;
      this.EMBLEM = hermit ? HERMIT_EMBLEM : MOON_EMBLEM;
   }

   protected void init() {
      this.resolveEntities();
      boolean searchable = this.packet.keys().size() >= 8;
      int rows = Mth.clamp(this.packet.keys().size(), 1, 7);
      int searchH = searchable ? 22 : 0;
      this.pw = Math.min(this.width - 16, 280);
      this.ph = Math.min(this.height - 16, 36 + searchH + rows * 28 + 30);
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2;
      this.listTop = this.py + 36 + searchH;
      this.listBottom = this.py + this.ph - 30;
      if (searchable) {
         String value = this.search == null ? "" : this.search.getValue();
         this.search = new EditBox(this.font, this.px + 26, this.py + 41, this.pw - 40, 12, Component.empty());
         this.search.setBordered(false);
         this.search.setTextColor(-988428);
         this.search.setHint(Component.translatable("gui.lotmcraft.moon.choice.search").withColor(-10134416));
         this.search.setValue(value);
         this.search.setResponder(s -> this.filter());
         this.addRenderableWidget(this.search);
         this.setInitialFocus(this.search);
      } else {
         this.search = null;
      }

      this.filter();
   }

   private void resolveEntities() {
      this.entities.clear();
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Set<UUID> wanted = new HashSet<>();

         for (String key : this.packet.keys()) {
            UUID id = uuid(key);
            if (id != null) {
               wanted.add(id);
            }
         }

         if (!wanted.isEmpty()) {
            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof LivingEntity living && wanted.contains(entity.getUUID())) {
                  this.entities.put(entity.getUUID(), living);
               }
            }
         }
      }
   }

   private void filter() {
      String query = this.search == null ? "" : this.search.getValue().trim().toLowerCase(Locale.ROOT);
      this.shown = new ArrayList<>();

      for (int i = 0; i < this.packet.keys().size(); i++) {
         if (query.isEmpty() || this.label(i).getString().toLowerCase(Locale.ROOT).contains(query)) {
            this.shown.add(i);
         }
      }

      this.scroll = 0.0;
   }

   private Component label(int index) {
      return (Component)(index < this.packet.labels().size() ? this.packet.labels().get(index) : Component.literal(this.packet.keys().get(index)));
   }

   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.renderBackground(g, mouseX, mouseY, partialTick);
      this.drawFrame(g);
      this.drawHeader(g);
      if (this.search != null) {
         g.fill(this.px + 10, this.py + 36, this.px + this.pw - 10, this.py + 54, 1073741824);
         g.renderOutline(this.px + 10, this.py + 36, this.pw - 20, 18, this.search.isFocused() ? 1725490431 : 651748607);
         g.drawString(this.font, "»", this.px + 15, this.py + 41, -10134416, false);
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      this.hovered = -1;
      int left = this.px + 10;
      int right = this.px + this.pw - 10;
      this.contentHeight = this.shown.size() * 28;
      this.clampScroll();
      int w = right - left - (this.needsScrollbar() ? 6 : 0);
      if (this.shown.isEmpty()) {
         g.drawCenteredString(
            this.font, Component.translatable("gui.lotmcraft.moon.choice.none"), this.px + this.pw / 2, (this.listTop + this.listBottom) / 2 - 4, -10134416
         );
      }

      g.enableScissor(left, this.listTop, right, this.listBottom);
      int y = this.listTop - (int)this.scroll;

      for (int n = 0; n < this.shown.size(); y += 28) {
         if (y + 28 >= this.listTop && y <= this.listBottom) {
            int index = this.shown.get(n);
            boolean hover = this.inList(mouseX, mouseY) && inside(mouseX, mouseY, left, y, w, 25);
            if (hover) {
               this.hovered = index;
            }

            this.drawRow(g, index, n, left, y, w, hover, mouseX, mouseY);
         }

         n++;
      }

      g.disableScissor();
      this.drawScrollbar(g, right - 4);
      this.drawFooter(g, mouseX, mouseY);
   }

   private void drawFrame(GuiGraphics g) {
      g.fill(this.px - 3, this.py - 3, this.px + this.pw + 3, this.py + this.ph + 3, 1711276032);
      g.fillGradient(this.px, this.py, this.px + this.pw, this.py + this.ph, this.BG_TOP, this.BG_BOTTOM);
      g.renderOutline(this.px, this.py, this.pw, this.ph, this.BORDER);
      g.renderOutline(this.px + 2, this.py + 2, this.pw - 4, this.ph - 4, 651748607);
      g.fillGradient(this.px + 1, this.py + 1, this.px + this.pw - 1, this.py + 30, this.HEADER_TOP, this.HEADER_BOTTOM);
      g.fill(this.px + 1, this.py + 30, this.px + this.pw - 1, this.py + 31, 1725490431);
      int len = 9;
      int[][] corners = new int[][]{
         {this.px + 4, this.py + 4, 1, 1},
         {this.px + this.pw - 5, this.py + 4, -1, 1},
         {this.px + 4, this.py + this.ph - 5, 1, -1},
         {this.px + this.pw - 5, this.py + this.ph - 5, -1, -1}
      };

      for (int[] c : corners) {
         int cx = c[0];
         int cy = c[1];
         int dx = c[2];
         int dy = c[3];
         hLine(g, cx, cx + dx * len, cy, -2562817);
         vLine(g, cx, cy, cy + dy * len, -2562817);
         g.fill(cx + dx * 2, cy + dy * 2, cx + dx * 2 + 1, cy + dy * 2 + 1, this.CRIMSON);
      }

      int fy = this.py + this.ph - 28;
      g.fill(this.px + 10, fy, this.px + this.pw - 10, fy + 1, 651748607);
      diamond(g, this.px + this.pw / 2, fy, this.CRIMSON);
   }

   private void drawHeader(GuiGraphics g) {
      g.blit(this.EMBLEM, this.px + 8, this.py + 6, 18, 18, 0.0F, 0.0F, 1000, 1000, 1000, 1000);
      this.drawClipped(g, this.title.copy().withStyle(ChatFormatting.BOLD), this.px + 31, this.py + 11, this.pw - 41, -2562817, true);
   }

   private void drawRow(GuiGraphics g, int index, int n, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
      int h = 25;
      String key = this.packet.keys().get(index);
      PathwayInfos info = BeyonderData.pathwayInfos.get(key);
      int seq = this.sequence(key);
      int accent = info != null ? 0xFF000000 | info.color() : (seq >= 0 ? sequenceColor(seq) : this.CRIMSON);
      int tint = accent & 16777215;
      if (hover) {
         g.fillGradient(x, y, x + w, y + h, tint | 1140850688, 352321535);
      } else {
         g.fill(x, y, x + w, y + h, n % 2 == 0 ? 352321535 : 184549375);
      }

      g.fill(x, y, x + 2, y + h, hover ? accent : tint | -1728053248);
      int is = h - 4;
      int ix = x + 6;
      int iy = y + 2;
      this.drawIcon(g, key, info, seq, ix, iy, is, accent, mouseX, mouseY);
      int tx = ix + is + 7;
      this.drawClipped(g, this.label(index), tx, y + (h - 8) / 2, x + w - 16 - tx, hover ? -988428 : -2501918, false);
      g.drawString(this.font, "›", x + w - 10 + (hover ? 2 : 0), y + (h - 8) / 2, hover ? accent : -10134416, false);
   }

   private void drawIcon(GuiGraphics g, String key, PathwayInfos info, int seq, int x, int y, int s, int accent, int mouseX, int mouseY) {
      g.fill(x, y, x + s, y + s, 1711276032);
      g.renderOutline(x, y, s, s, accent & 16777215 | -2013265920);
      if (info != null) {
         ResourceLocation icon = ResourceLocation.fromNamespaceAndPath("lotmcraft", "textures/gui/icons/" + key + "_icon.png");
         g.blit(icon, x + 2, y + 2, s - 4, s - 4, 0.0F, 0.0F, 1000, 1000, 1000, 1000);
      } else if (seq >= 0) {
         String num = String.valueOf(seq);
         g.pose().pushPose();
         g.pose().translate(x + s / 2.0F, y + s / 2.0F, 0.0F);
         g.pose().scale(1.5F, 1.5F, 1.0F);
         g.drawString(this.font, num, -this.font.width(num) / 2, -4, accent, true);
         g.pose().popPose();
      } else {
         UUID id = uuid(key);
         if (id != null) {
            LivingEntity living = this.entities.get(id);
            if (living != null && !living.isRemoved()) {
               float extent = Math.max(living.getBbHeight(), living.getBbWidth() * 1.4F);
               int scale = Math.max(3, (int)(s * 0.82F / Math.max(0.4F, extent)));
               BrassUi.portraitAt(g, living, x + 1, y + 1, x + s - 1, y + s - 1, scale, mouseX, mouseY);
               return;
            }

            Minecraft mc = Minecraft.getInstance();
            PlayerInfo player = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(id);
            if (player != null) {
               PlayerFaceRenderer.draw(g, player.getSkin(), x + 2, y + 2, s - 4);
               return;
            }
         }

         diamond(g, x + s / 2, y + s / 2, accent);
      }
   }

   private void drawFooter(GuiGraphics g, int mouseX, int mouseY) {
      int y = this.py + this.ph - 22;
      Component close = Component.translatable("gui.lotm.command.close");
      this.closeW = this.font.width(close) + 20;
      this.closeX = this.px + this.pw - 10 - this.closeW;
      this.closeY = y;
      boolean hover = inside(mouseX, mouseY, this.closeX, this.closeY, this.closeW, 16);
      g.fillGradient(this.closeX, y, this.closeX + this.closeW, y + 16, hover ? this.CLOSE_HOVER : this.CLOSE_IDLE, this.CLOSE_BOTTOM);
      g.renderOutline(this.closeX, y, this.closeW, 16, hover ? -2562817 : 1725490431);
      g.drawString(this.font, close, this.closeX + (this.closeW - this.font.width(close)) / 2, y + 4, hover ? -988428 : -6647640, false);
   }

   private void drawClipped(GuiGraphics g, Component text, int x, int y, int maxW, int color, boolean shadow) {
      if (this.font.width(text) <= maxW) {
         g.drawString(this.font, text, x, y, color, shadow);
      } else {
         int dots = this.font.width("…");
         g.drawString(this.font, Language.getInstance().getVisualOrder(this.font.substrByWidth(text, Math.max(0, maxW - dots))), x, y, color, shadow);
         g.drawString(this.font, "…", x + maxW - dots, y, color, shadow);
      }
   }

   private void drawScrollbar(GuiGraphics g, int x) {
      if (this.needsScrollbar()) {
         int trackH = this.listBottom - this.listTop;
         int thumbH = Math.max(14, trackH * trackH / this.contentHeight);
         int maxScroll = this.contentHeight - trackH;
         int thumbY = this.listTop + (int)((trackH - thumbH) * (this.scroll / maxScroll));
         g.fill(x, this.listTop, x + 3, this.listBottom, 587202559);
         g.fill(x, thumbY, x + 3, thumbY + thumbH, 1725490431);
      }
   }

   private boolean needsScrollbar() {
      return this.contentHeight > this.listBottom - this.listTop;
   }

   private void clampScroll() {
      int max = Math.max(0, this.contentHeight - (this.listBottom - this.listTop));
      this.scroll = Mth.clamp(this.scroll, 0.0, max);
   }

   private void pick(int index) {
      this.minecraft.setScreen(null);
      PacketDistributor.sendToServer(new MoonChoicePacket(this.packet.kind(), this.packet.keys().get(index)), new CustomPacketPayload[0]);
   }

   private void click() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0) {
         if (inside(mouseX, mouseY, this.closeX, this.closeY, this.closeW, 16)) {
            this.click();
            this.onClose();
            return true;
         }

         if (this.hovered >= 0 && this.inList(mouseX, mouseY)) {
            this.click();
            this.pick(this.hovered);
            return true;
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scroll -= scrollY * 16.0;
      this.clampScroll();
      return true;
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if ((keyCode == 257 || keyCode == 335) && this.search != null && !this.search.getValue().isEmpty() && !this.shown.isEmpty()) {
         this.click();
         this.pick(this.shown.get(0));
         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private int sequence(String key) {
      return this.packet.kind().endsWith("_seq") && key.length() == 1 && Character.isDigit(key.charAt(0)) ? key.charAt(0) - 48 : -1;
   }

   private static int sequenceColor(int seq) {
      float t = Mth.clamp((9 - seq) / 8.0F, 0.0F, 1.0F);
      int r = Math.round(Mth.lerp(t, 185.0F, 245.0F));
      int gr = Math.round(Mth.lerp(t, 198.0F, 56.0F));
      int b = Math.round(Mth.lerp(t, 230.0F, 75.0F));
      return 0xFF000000 | r << 16 | gr << 8 | b;
   }

   private static UUID uuid(String key) {
      if (key.length() != 36) {
         return null;
      } else {
         try {
            return UUID.fromString(key);
         } catch (IllegalArgumentException var2) {
            return null;
         }
      }
   }

   private boolean inList(double mouseX, double mouseY) {
      return mouseY >= this.listTop && mouseY < this.listBottom && mouseX >= this.px && mouseX < this.px + this.pw;
   }

   private static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private static void hLine(GuiGraphics g, int x1, int x2, int y, int color) {
      g.fill(Math.min(x1, x2), y, Math.max(x1, x2) + 1, y + 1, color);
   }

   private static void vLine(GuiGraphics g, int x, int y1, int y2, int color) {
      g.fill(x, Math.min(y1, y2), x + 1, Math.max(y1, y2) + 1, color);
   }

   private static void diamond(GuiGraphics g, int cx, int cy, int color) {
      g.fill(cx - 1, cy - 2, cx + 1, cy + 3, color);
      g.fill(cx - 2, cy - 1, cx + 2, cy + 2, color);
   }
}
