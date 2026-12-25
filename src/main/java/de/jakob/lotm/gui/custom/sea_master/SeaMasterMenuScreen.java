package de.jakob.lotm.gui.custom.sea_master;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.SeaMasterSelectPacket;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class SeaMasterMenuScreen extends Screen {
   private static final int PER_PAGE = 8;
   private static final int BUTTON_WIDTH = 220;
   private static final int BUTTON_HEIGHT = 20;
   private static final int GAP = 4;
   private static final int TEXT = -2560769;
   private final int mode;
   private final List<String> ids;
   private final List<String> labels;
   private final List<String> extras;
   private int page;

   public SeaMasterMenuScreen(int mode, List<String> ids, List<String> labels, List<String> extras) {
      super(Component.translatable(mode == 0 ? "lotmcraft.sea_master.menu.forms" : "lotmcraft.sea_master.menu.subordinates"));
      this.mode = mode;
      this.ids = ids;
      this.labels = labels;
      this.extras = extras;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private int pages() {
      return Math.max(1, (this.ids.size() + 8 - 1) / 8);
   }

   private static Component label(String label, String extra) {
      Component base = label.startsWith("literal:") ? Component.literal(label.substring(8)) : Component.translatable(label);
      return (Component)(extra.isEmpty() ? base : base.copy().append(Component.literal(" " + extra)));
   }

   protected void init() {
      this.clearWidgets();
      int left = this.width / 2 - 110;
      int top = this.height / 2 - 96;
      int start = this.page * 8;

      for (int i = start; i < Math.min(this.ids.size(), start + 8); i++) {
         String id = this.ids.get(i);
         Component text = label(this.labels.get(i), i < this.extras.size() ? this.extras.get(i) : "");
         this.addRenderableWidget(Button.builder(text, button -> {
            PacketHandler.sendToServer(new SeaMasterSelectPacket(this.mode, id));
            this.onClose();
         }).bounds(left, top + (i - start) * 24, 220, 20).build());
      }

      int bottom = top + 192 + 4;
      if (this.pages() > 1) {
         this.addRenderableWidget(Button.builder(Component.literal("<"), button -> {
            this.page = (this.page + this.pages() - 1) % this.pages();
            this.init();
         }).bounds(left, bottom, 40, 20).build());
         this.addRenderableWidget(Button.builder(Component.literal(">"), button -> {
            this.page = (this.page + 1) % this.pages();
            this.init();
         }).bounds(left + 220 - 40, bottom, 40, 20).build());
      }
   }

   public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      int top = this.height / 2 - 96;
      graphics.drawCenteredString(this.font, this.title, this.width / 2, top - 16, -2560769);
      if (this.ids.isEmpty()) {
         graphics.drawCenteredString(this.font, Component.translatable("lotmcraft.sea_master.menu.empty"), this.width / 2, this.height / 2, -2560769);
      }

      if (this.pages() > 1) {
         graphics.drawCenteredString(this.font, this.page + 1 + " / " + this.pages(), this.width / 2, top + 192 + 4 + 6, -2560769);
      }
   }
}
