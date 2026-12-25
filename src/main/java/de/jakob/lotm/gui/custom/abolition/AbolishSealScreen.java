package de.jakob.lotm.gui.custom.abolition;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.AbolishSealActionPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class AbolishSealScreen extends Screen {
   private static final int WIDTH = 400;
   private static final int HEIGHT = 220;
   private static final int ROW = 20;
   private static final int TITLE_COLOR = 14729328;
   private CompoundTag data;
   private final List<AbolishSealScreen.Row> rows = new ArrayList<>();
   private int scroll;

   public AbolishSealScreen(CompoundTag data) {
      super(Component.translatable("gui.lotmcraft.abolishseal.title"));
      this.fill(data);
   }

   public void refresh(CompoundTag data) {
      int previous = this.scroll;
      this.fill(data);
      this.scroll = Math.max(0, Math.min(previous, Math.max(0, this.rows.size() - this.visibleRows())));
   }

   private void fill(CompoundTag data) {
      this.data = data;
      this.rows.clear();

      for (Tag raw : data.getList("rows", 10)) {
         CompoundTag row = (CompoundTag)raw;
         this.rows
            .add(
               new AbolishSealScreen.Row(
                  row.getString("id"),
                  row.getString("target"),
                  row.getString("sealer"),
                  row.getString("cause"),
                  row.getLong("seconds"),
                  row.getBoolean("outranks")
               )
            );
      }
   }

   private int left() {
      return this.width / 2 - 200;
   }

   private int top() {
      return this.height / 2 - 110;
   }

   private int firstRowY() {
      return this.top() + 46;
   }

   private int visibleRows() {
      return 6;
   }

   private int buttonX() {
      return this.left() + 400 - 50;
   }

   private static Component noteText(CompoundTag data) {
      String note = data.getString("note");
      return note.startsWith("lotm.")
         ? Component.translatable(note, new Object[]{data.getInt("note_radius"), data.getInt("note_cost")})
         : Component.literal(note);
   }

   private static Component label(String id) {
      return Component.translatable("gui.lotmcraft.abolishseal." + id);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      int rowY = this.firstRowY();

      for (int i = this.scroll; i < this.rows.size() && i < this.scroll + this.visibleRows(); i++) {
         AbolishSealScreen.Row row = this.rows.get(i);
         if (mouseX >= this.buttonX() && mouseX < this.buttonX() + 44 && mouseY >= rowY && mouseY < rowY + 20 - 2) {
            PacketHandler.sendToServer(AbolishSealActionPacket.of(UUID.fromString(row.id())));
            return true;
         }

         rowY += 20;
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scroll = Math.max(0, Math.min(Math.max(0, this.rows.size() - this.visibleRows()), this.scroll - (int)Math.signum(scrollY)));
      return true;
   }

   public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int x = this.left();
      int y = this.top();
      super.render(graphics, mouseX, mouseY, partialTick);
      graphics.fill(x, y, x + 400, y + 220, -804253672);
      graphics.drawString(
         this.font, this.font.plainSubstrByWidth(Component.translatable("gui.lotmcraft.abolishseal.title").getString(), 384), x + 8, y + 8, 14729328
      );
      graphics.drawWordWrap(this.font, noteText(this.data), x + 8, y + 20, 384, 9079456);
      graphics.drawString(this.font, label("target").getString(), x + 8, y + 34, 7237254);
      graphics.drawString(this.font, label("sealer").getString(), x + 132, y + 34, 7237254);
      graphics.drawString(this.font, label("type").getString(), x + 236, y + 34, 7237254);
      if (this.rows.isEmpty()) {
         graphics.drawCenteredString(this.font, label("empty").getString(), x + 200, this.firstRowY() + 16, 8947848);
      }

      int rowY = this.firstRowY();

      for (int i = this.scroll; i < this.rows.size() && i < this.scroll + this.visibleRows(); i++) {
         AbolishSealScreen.Row row = this.rows.get(i);
         boolean hovered = mouseY >= rowY && mouseY < rowY + 20 - 2;
         graphics.drawString(this.font, this.font.plainSubstrByWidth(row.target(), 116), x + 8, rowY + 5, row.outranks() ? 16742263 : 13421772);
         graphics.drawString(this.font, this.font.plainSubstrByWidth(row.sealer(), 96), x + 132, rowY + 5, 12303291);
         String causeText = row.cause().startsWith("lotm.") ? Component.translatable(row.cause()).getString() : row.cause();
         graphics.drawString(this.font, this.font.plainSubstrByWidth(causeText, 76), x + 236, rowY + 5, 8969727);
         graphics.drawString(this.font, row.seconds() + "s", x + 320, rowY + 5, 7829367);
         boolean hoveredButton = hovered && mouseX >= this.buttonX() && mouseX < this.buttonX() + 44;
         graphics.fill(this.buttonX(), rowY, this.buttonX() + 44, rowY + 20 - 2, hoveredButton ? -11513744 : -13619128);
         graphics.drawCenteredString(this.font, label("dispel").getString(), this.buttonX() + 22, rowY + 5, 14514039);
         rowY += 20;
      }

      if (this.rows.size() > this.visibleRows()) {
         graphics.drawString(
            this.font,
            this.scroll + 1 + "-" + Math.min(this.rows.size(), this.scroll + this.visibleRows()) + " / " + this.rows.size(),
            x + 8,
            y + 220 - 14,
            7829367
         );
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record Row(String id, String target, String sealer, String cause, long seconds, boolean outranks) {
   }
}
