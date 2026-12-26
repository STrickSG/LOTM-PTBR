package de.jakob.lotm.gui.custom.definition;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.ExchangeSubstitutePacket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class SubstituteExchangeScreen extends Screen {
   private static final int WIDTH = 300;
   private static final int ROW = 20;
   private static final int TITLE_COLOR = 14729328;
   private final List<SubstituteExchangeScreen.Entry> entries = new ArrayList<>();
   private int scroll;

   public SubstituteExchangeScreen(CompoundTag data) {
      super(Component.translatable("gui.lotmcraft.substitute_exchange.title"));

      for (Tag raw : data.getList("subs", 10)) {
         CompoundTag entry = (CompoundTag)raw;

         try {
            String place = entry.getInt("x") + " " + entry.getInt("y") + " " + entry.getInt("z");
            this.entries.add(new SubstituteExchangeScreen.Entry(UUID.fromString(entry.getString("id")), entry.getString("name"), place));
         } catch (IllegalArgumentException var6) {
         }
      }
   }

   private int left() {
      return this.width / 2 - 150;
   }

   private int top() {
      return this.height / 2 - this.height() / 2;
   }

   private int height() {
      return 80;
   }

   private int firstRowY() {
      return this.top() + 34;
   }

   private int visibleRows() {
      return 5;
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      int rowY = this.firstRowY();

      for (int i = this.scroll; i < this.entries.size() && i < this.scroll + this.visibleRows(); i++) {
         if (mouseX >= this.left() + 6 && mouseX < this.left() + 300 - 6 && mouseY >= rowY && mouseY < rowY + 20 - 4) {
            PacketHandler.sendToServer(ExchangeSubstitutePacket.of(this.entries.get(i).id()));
            this.onClose();
            return true;
         }

         rowY += 20;
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scroll = Math.max(0, Math.min(Math.max(0, this.entries.size() - this.visibleRows()), this.scroll - (int)Math.signum(scrollY)));
      return true;
   }

   public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int x = this.left();
      int y = this.top();
      super.render(graphics, mouseX, mouseY, partialTick);
      graphics.fill(x, y, x + 300, y + this.height(), -804253672);
      graphics.drawString(this.font, Component.translatable("gui.lotmcraft.substitute_exchange.title").getString(), x + 8, y + 8, 14729328);
      if (this.entries.isEmpty()) {
         graphics.drawString(this.font, Component.translatable("gui.lotmcraft.substitute_exchange.empty").getString(), x + 8, this.firstRowY() + 4, 10066329);
      } else {
         int rowY = this.firstRowY();

         for (int i = this.scroll; i < this.entries.size() && i < this.scroll + this.visibleRows(); i++) {
            boolean hovered = mouseX >= x + 6 && mouseX < x + 300 - 6 && mouseY >= rowY && mouseY < rowY + 20 - 4;
            graphics.fill(x + 6, rowY, x + 300 - 6, rowY + 20 - 4, hovered ? -11513744 : -13619128);
            SubstituteExchangeScreen.Entry entry = this.entries.get(i);
            int placeWidth = this.font.width(entry.place());
            graphics.drawString(this.font, this.font.plainSubstrByWidth(entry.name(), 270 - placeWidth), x + 10, rowY + 4, 14540253);
            graphics.drawString(this.font, entry.place(), x + 300 - 10 - placeWidth, rowY + 4, 8952234);
            rowY += 20;
         }
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record Entry(UUID id, String name, String place) {
   }
}
