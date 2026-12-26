package de.jakob.lotm.gui.custom.definition;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.DefinitionActionPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class DefinitionScreen extends Screen {
   private static final int WIDTH = 380;
   private static final int HEIGHT = 250;
   private static final int ROW = 20;
   private static final int TITLE_COLOR = 14729328;
   private static final int SWITCH_ACTION = 98;
   private CompoundTag data;
   private final List<DefinitionScreen.Row> rows = new ArrayList<>();
   private int mode;
   private UUID target;
   private int scroll;

   public DefinitionScreen(CompoundTag data) {
      super(Component.translatable("gui.lotmcraft.definition.title"));
      this.fill(data);
   }

   public void refresh(CompoundTag data) {
      int previous = this.scroll;
      this.fill(data);
      this.scroll = Math.max(0, Math.min(previous, Math.max(0, this.rows.size() - this.visibleRows())));
   }

   private void fill(CompoundTag data) {
      this.data = data;
      this.mode = data.getInt("mode");
      this.target = data.getUUID("target");
      this.rows.clear();

      for (Tag raw : data.getList("rows", 10)) {
         CompoundTag row = (CompoundTag)raw;
         this.rows
            .add(
               new DefinitionScreen.Row(
                  row.getString("id"), row.getString("name"), row.getInt("steps"), row.getInt("min"), row.getInt("max"), row.getString("value")
               )
            );
      }
   }

   private int left() {
      return this.width / 2 - 190;
   }

   private int top() {
      return this.height / 2 - 125;
   }

   private int firstRowY() {
      return this.top() + 40;
   }

   private int visibleRows() {
      return 8;
   }

   private int minusX() {
      return this.left() + 380 - 76;
   }

   private int plusX() {
      return this.left() + 380 - 22;
   }

   private int releaseX() {
      return this.left() + 380 - 112;
   }

   private int releaseY() {
      return this.top() + 250 - 22;
   }

   private int tabX() {
      return this.left() + 380 - 98;
   }

   private int tabY() {
      return this.top() + 3;
   }

   private boolean hasTurn() {
      return this.mode == 0 || this.mode == 1 || this.mode == 3 || this.mode == 4;
   }

   private boolean onFormPage() {
      return this.mode == 0 || this.mode == 1;
   }

   private Component turnLabel() {
      return Component.translatable(this.onFormPage() ? "gui.lotmcraft.definition.attributes" : "gui.lotmcraft.definition.form");
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (this.hasTurn() && mouseX >= this.tabX() && mouseX < this.tabX() + 90 && mouseY >= this.tabY() && mouseY < this.tabY() + 14) {
         PacketHandler.sendToServer(DefinitionActionPacket.of(this.mode, this.target, "switch", 98));
         return true;
      } else if (mouseX >= this.releaseX() && mouseX < this.releaseX() + 104 && mouseY >= this.releaseY() && mouseY < this.releaseY() + 14) {
         PacketHandler.sendToServer(DefinitionActionPacket.of(this.mode, this.target, "clear", 99));
         return true;
      } else {
         int rowY = this.firstRowY();

         for (int i = this.scroll; i < this.rows.size() && i < this.scroll + this.visibleRows(); i++) {
            DefinitionScreen.Row row = this.rows.get(i);
            if (mouseY >= rowY && mouseY < rowY + 20 - 2) {
               if (row.steps() > row.min() && mouseX >= this.minusX() && mouseX < this.minusX() + 16) {
                  return this.send(row, -1);
               }

               if (row.steps() < row.max() && mouseX >= this.plusX() && mouseX < this.plusX() + 16) {
                  return this.send(row, 1);
               }
            }

            rowY += 20;
         }

         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   private boolean send(DefinitionScreen.Row row, int action) {
      PacketHandler.sendToServer(DefinitionActionPacket.of(this.mode, this.target, row.id(), action));
      return true;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scroll = Math.max(0, Math.min(Math.max(0, this.rows.size() - this.visibleRows()), this.scroll - (int)Math.signum(scrollY)));
      return true;
   }

   private void button(GuiGraphics graphics, int x, int y, int w, String text, int color, boolean hovered) {
      graphics.fill(x, y, x + w, y + 20 - 2, hovered ? -11513744 : -13619128);
      graphics.drawCenteredString(this.font, text, x + w / 2, y + 5, color);
   }

   private static Component noteText(CompoundTag data) {
      String note = data.getString("note");
      if (!note.startsWith("lotm.")) {
         return Component.literal(note);
      } else {
         ListTag args = data.getList("note_args", 8);
         Object[] arr = new Object[args.size()];

         for (int i = 0; i < args.size(); i++) {
            arr[i] = args.getString(i);
         }

         return Component.translatable(note, arr);
      }
   }

   private static Component label(DefinitionScreen.Row row) {
      return row.name().isEmpty() ? Component.translatable("gui.lotmcraft.definition." + row.id()) : Component.translatable(row.name());
   }

   private String state(DefinitionScreen.Row row) {
      if (this.mode == 2) {
         return Component.translatable("gui.lotmcraft.definition." + (row.steps() > 0 ? "on" : "off")).getString();
      } else if (row.steps() > 0) {
         return Component.translatable("gui.lotmcraft.definition.written").getString();
      } else {
         return row.steps() < 0
            ? Component.translatable("gui.lotmcraft.definition.reversed").getString()
            : Component.translatable("gui.lotmcraft.definition.lifted").getString();
      }
   }

   public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int x = this.left();
      int y = this.top();
      super.render(graphics, mouseX, mouseY, partialTick);
      graphics.fill(x, y, x + 380, y + 250, -804253672);
      graphics.drawString(
         this.font,
         this.font
            .plainSubstrByWidth(
               Component.translatable("gui.lotmcraft.definition.title").getString() + " " + this.data.getString("name"), 380 - (this.hasTurn() ? 120 : 16)
            ),
         x + 8,
         y + 8,
         14729328
      );
      graphics.drawWordWrap(this.font, noteText(this.data), x + 8, y + 20, 364, 9079456);
      if (this.hasTurn()) {
         boolean hoveredTab = mouseX >= this.tabX() && mouseX < this.tabX() + 90 && mouseY >= this.tabY() && mouseY < this.tabY() + 14;
         graphics.fill(this.tabX(), this.tabY(), this.tabX() + 90, this.tabY() + 14, hoveredTab ? -11513744 : -13619128);
         graphics.drawCenteredString(this.font, this.turnLabel(), this.tabX() + 45, this.tabY() + 3, 13421772);
      }

      int rowY = this.firstRowY();

      for (int i = this.scroll; i < this.rows.size() && i < this.scroll + this.visibleRows(); i++) {
         DefinitionScreen.Row row = this.rows.get(i);
         boolean hoveredRow = mouseY >= rowY && mouseY < rowY + 20 - 2;
         String name = this.font.plainSubstrByWidth(label(row).getString(), 138);
         graphics.drawString(this.font, name, x + 8, rowY + 5, row.steps() == 0 ? 13421772 : 8969727);
         String value = row.value().isEmpty() ? this.state(row) : de.jakob.lotm.util.LotmText.decode(row.value());
         graphics.drawString(this.font, this.font.plainSubstrByWidth(value, 150), x + 152, rowY + 5, 12303291);
         if (row.steps() > row.min()) {
            this.button(graphics, this.minusX(), rowY, 16, "-", 16777215, hoveredRow && mouseX >= this.minusX() && mouseX < this.minusX() + 16);
         }

         String steps = row.steps() > 0 ? "+" + row.steps() : String.valueOf(row.steps());
         graphics.drawCenteredString(this.font, steps, (this.minusX() + 16 + this.plusX()) / 2, rowY + 5, row.steps() == 0 ? 8947848 : 8969727);
         if (row.steps() < row.max()) {
            this.button(graphics, this.plusX(), rowY, 16, "+", 16777215, hoveredRow && mouseX >= this.plusX() && mouseX < this.plusX() + 16);
         }

         rowY += 20;
      }

      if (this.rows.size() > this.visibleRows()) {
         graphics.drawString(
            this.font,
            this.scroll + 1 + "-" + Math.min(this.rows.size(), this.scroll + this.visibleRows()) + " / " + this.rows.size(),
            x + 8,
            y + 250 - 16,
            7829367
         );
      }

      boolean hovered = mouseX >= this.releaseX() && mouseX < this.releaseX() + 104 && mouseY >= this.releaseY() && mouseY < this.releaseY() + 14;
      graphics.fill(this.releaseX(), this.releaseY(), this.releaseX() + 104, this.releaseY() + 14, hovered ? -11513744 : -13619128);
      graphics.drawCenteredString(
         this.font,
         Component.translatable(
               !this.onFormPage() && this.mode != 3 && this.mode != 5 ? "gui.lotmcraft.definition.release" : "gui.lotmcraft.definition.reverse"
            )
            .getString(),
         this.releaseX() + 52,
         this.releaseY() + 3,
         !this.onFormPage() && this.mode != 3 && this.mode != 5 ? 14535782 : 14514039
      );
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record Row(String id, String name, int steps, int min, int max, String value) {
   }
}
