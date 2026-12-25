package de.jakob.lotm.gui.custom.faction;

import de.jakob.lotm.faction.shop.Money;
import de.jakob.lotm.faction.shop.ShopCurrency;
import de.jakob.lotm.faction.shop.ShopOffer;
import de.jakob.lotm.gui.custom.brass.BrassUi;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenShopPacket;
import de.jakob.lotm.network.packets.toServer.ShopBuyPacket;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class ShopScreen extends Screen {
   private static final int WIDTH = 330;
   private static final int SIDE = 12;
   private static final int LIST_TOP = 86;
   private static final int ROW_H = 22;
   private static final int ROW_STEP = 24;
   private static final int FOOTER = 26;
   private static final int RAIL_W = 8;
   private static final int PILL_W = 56;
   private static final int PILL_H = 16;
   private static final int PILL_GAP = 4;
   private OpenShopPacket data;
   private int left;
   private int top;
   private int height2;
   private double scroll;

   private ShopScreen(OpenShopPacket data) {
      super(data.title());
      this.data = data;
   }

   public static void receive(OpenShopPacket packet) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.screen instanceof ShopScreen screen && screen.data.npcId() == packet.npcId()) {
         screen.data = packet;
         screen.clampScroll();
      } else {
         mc.setScreen(new ShopScreen(packet));
      }
   }

   protected void init() {
      int rows = Math.max(3, this.data.offers().size());
      this.height2 = Math.min(this.height - 16, 86 + rows * 24 + 26);
      this.left = (this.width - 330) / 2;
      this.top = (this.height - this.height2) / 2;
      this.clampScroll();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private int listX() {
      return this.left + 12;
   }

   private int listY() {
      return this.top + 86;
   }

   private int listW() {
      return 294;
   }

   private int listH() {
      return this.height2 - 86 - 26;
   }

   private int contentH() {
      return this.data.offers().size() * 24;
   }

   private int maxScroll() {
      return Math.max(0, this.contentH() - this.listH());
   }

   private void clampScroll() {
      this.scroll = Mth.clamp(this.scroll, 0.0, this.maxScroll());
   }

   private int rowY(int index) {
      return this.listY() + index * 24 - (int)this.scroll;
   }

   private int pillX(ShopCurrency currency) {
      int right = this.listX() + this.listW() - 4;
      int slot = currency == ShopCurrency.LOAN ? ShopCurrency.QUESTS.ordinal() : currency.ordinal();
      int fromRight = 2 - slot;
      return right - 56 - fromRight * 60;
   }

   private static int price(ShopOffer offer, ShopCurrency currency) {
      return switch (currency) {
         case MONEY -> offer.money();
         case QUESTS -> offer.quests();
         case POINTS -> offer.points();
         case LOAN -> offer.loan();
      };
   }

   private boolean affordable(ShopOffer offer, ShopCurrency currency) {
      int price = price(offer, currency);
      if (price >= 0 && offer.stock() != 0) {
         return switch (currency) {
            case MONEY -> this.data.money() >= price;
            case QUESTS -> this.data.quests() >= price;
            case POINTS, LOAN -> !offer.pointsLocked() && this.data.points() >= price;
         };
      } else {
         return false;
      }
   }

   private static Component priceLabel(ShopOffer offer, ShopCurrency currency) {
      int price = price(offer, currency);

      return switch (currency) {
         case MONEY -> Component.literal(Money.format(price));
         case QUESTS -> Component.translatable("faction.lotmcraft.shop.quests_price", new Object[]{price});
         case POINTS -> Component.translatable("faction.lotmcraft.shop.points_price", new Object[]{price});
         case LOAN -> Component.translatable("faction.lotmcraft.shop.loan_price", new Object[]{price});
      };
   }

   private boolean inList(double mouseX, double mouseY) {
      return mouseX >= this.listX() && mouseX < this.listX() + this.listW() && mouseY >= this.listY() && mouseY < this.listY() + this.listH();
   }

   public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      BrassUi.vignette(g, this.width, this.height);
   }

   public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      int accent = 0xFF000000 | this.data.accent();
      BrassUi.frame(g, this.left, this.top, 330, this.height2);
      int plateW = 298;
      int plateX = this.left + (330 - plateW) / 2;
      BrassUi.nameplate(g, plateX, this.top + 12, plateW, 22);
      BrassUi.drawCenteredShadow(g, this.font, BrassUi.ellipsize(this.font, this.data.title(), plateW - 22), this.left + 165, this.top + 19, -11152);
      BrassUi.ornamentedCentered(g, this.font, BrassUi.ellipsize(this.font, this.data.subtitle(), plateW - 30), this.left + 165, this.top + 37, accent);
      int cw = 99;
      int by = this.top + 50;
      BrassUi.counter(g, this.font, this.listX(), by, cw, 16, Component.literal(Money.format(this.data.money())), -11152);
      BrassUi.counter(
         g,
         this.font,
         this.listX() + cw + 4,
         by,
         cw,
         16,
         Component.translatable("faction.lotmcraft.shop.quests_price", new Object[]{this.data.quests()}),
         -1519724
      );
      BrassUi.counter(
         g,
         this.font,
         this.listX() + (cw + 4) * 2,
         by,
         cw,
         16,
         this.data.points() < 0 ? Component.literal("—") : Component.translatable("faction.lotmcraft.shop.points_price", new Object[]{this.data.points()}),
         this.data.points() < 0 ? -7567758 : -3695617
      );
      int hy = this.top + 73;
      if (!this.data.standing().getString().isEmpty()) {
         g.drawString(
            this.font,
            BrassUi.ellipsize(this.font, this.data.standing(), this.pillX(ShopCurrency.MONEY) - this.listX() - 8),
            this.listX() + 2,
            hy,
            -4673898,
            true
         );
      }

      for (ShopCurrency c : ShopCurrency.COLUMNS) {
         Component head = Component.translatable("faction.lotmcraft.shop.column." + c.name().toLowerCase());
         BrassUi.drawCenteredShadow(g, this.font, head, this.pillX(c) + 28, hy, -731766);
      }

      BrassUi.inset(g, this.listX() - 2, this.listY() - 2, this.listW() + 4, this.listH() + 4);
      List<ShopOffer> offers = this.data.offers();
      Component hoverText = null;
      ShopOffer hoverItem = null;
      g.enableScissor(this.listX(), this.listY(), this.listX() + this.listW(), this.listY() + this.listH());
      if (offers.isEmpty()) {
         BrassUi.drawCenteredShadow(
            g,
            this.font,
            Component.translatable("faction.lotmcraft.shop.empty").withStyle(ChatFormatting.ITALIC),
            this.listX() + this.listW() / 2,
            this.listY() + 10,
            -7567758
         );
      }

      for (int i = 0; i < offers.size(); i++) {
         int y = this.rowY(i);
         if (y + 22 >= this.listY() && y <= this.listY() + this.listH()) {
            ShopOffer offer = offers.get(i);
            int x = this.listX();
            boolean rowHover = this.inList(mouseX, mouseY) && mouseY >= y && mouseY < y + 22;
            BrassUi.drawer(g, x, y, this.listW(), 22);
            if (rowHover) {
               g.fill(x + 3, y + 3, x + this.listW() - 3, y + 22 - 3, 352321535);
            }

            BrassUi.slot(g, x + 3, y + 2, false);
            g.renderItem(offer.item(), x + 4, y + 3);
            g.renderItemDecorations(this.font, offer.item(), x + 4, y + 3);
            if (rowHover && mouseX >= x + 3 && mouseX < x + 21) {
               hoverItem = offer;
            }

            int textRight = this.pillX(ShopCurrency.MONEY) - 4;
            Component name = BrassUi.ellipsize(this.font, offer.item().getHoverName(), textRight - (x + 25));
            g.drawString(this.font, name, x + 25, y + 3, offer.stock() == 0 ? -7567758 : -2568004, true);
            Component sub = offer.sequence() <= 9
               ? Component.translatable("faction.lotmcraft.shop.sequence", new Object[]{offer.sequence()})
               : Component.empty();
            if (offer.stock() >= 0) {
               sub = sub.copy()
                  .append(
                     offer.stock() == 0
                        ? Component.translatable("faction.lotmcraft.shop.sold_out_short")
                        : Component.translatable("faction.lotmcraft.shop.stock", new Object[]{offer.stock()})
                  );
            }

            g.drawString(this.font, BrassUi.ellipsize(this.font, sub, textRight - (x + 25)), x + 25, y + 12, -7567758, false);

            for (ShopCurrency c : ShopCurrency.values()) {
               if (price(offer, c) >= 0) {
                  int px = this.pillX(c);
                  int py = y + 3;
                  boolean locked = (c == ShopCurrency.POINTS || c == ShopCurrency.LOAN) && offer.pointsLocked();
                  boolean can = this.affordable(offer, c);
                  boolean hover = this.inList(mouseX, mouseY) && mouseX >= px && mouseX < px + 56 && mouseY >= py && mouseY < py + 16;
                  int border = locked ? -11910088 : (can ? (hover ? -7350636 : accent) : -10859982);
                  g.fill(px, py, px + 56, py + 16, border);
                  g.fill(px + 1, py + 1, px + 56 - 1, py + 16 - 1, hover && can ? -12963808 : -14542062);
                  Component label = (Component)(locked ? Component.translatable("faction.lotmcraft.shop.locked") : priceLabel(offer, c));
                  int color = locked ? -7567758 : (can ? (c != ShopCurrency.POINTS && c != ShopCurrency.LOAN ? -7350636 : -3695617) : -2065814);
                  BrassUi.drawCenteredShadow(g, this.font, BrassUi.ellipsize(this.font, label, 52), px + 28, py + 4, color);
                  if (hover && locked) {
                     hoverText = offer.pointsLock();
                  } else if (hover && c == ShopCurrency.LOAN) {
                     hoverText = Component.translatable("faction.lotmcraft.shop.loan_tooltip", new Object[]{3L});
                  }
               }
            }
         }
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
         BrassUi.drawCenteredShadow(g, this.font, BrassUi.ellipsize(this.font, this.data.notice(), 306), this.left + 165, this.top + this.height2 - 26 + 9, -1);
      }

      if (hoverItem != null) {
         g.renderTooltip(this.font, hoverItem.item(), mouseX, mouseY);
      } else if (hoverText != null) {
         g.renderTooltip(this.font, hoverText, mouseX, mouseY);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && this.inList(mouseX, mouseY)) {
         List<ShopOffer> offers = this.data.offers();

         for (int i = 0; i < offers.size(); i++) {
            int py = this.rowY(i) + 3;
            if (!(mouseY < py) && !(mouseY >= py + 16)) {
               ShopOffer offer = offers.get(i);

               for (ShopCurrency c : ShopCurrency.values()) {
                  int px = this.pillX(c);
                  if (!(mouseX < px) && !(mouseX >= px + 56) && this.affordable(offer, c)) {
                     Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                     PacketHandler.sendToServer(new ShopBuyPacket(this.data.npcId(), offer.key(), c.ordinal()));
                     return true;
                  }
               }
            }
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
      this.scroll -= scrollY * 24.0;
      this.clampScroll();
      return true;
   }
}
