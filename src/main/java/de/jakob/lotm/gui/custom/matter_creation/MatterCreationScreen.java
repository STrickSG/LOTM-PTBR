package de.jakob.lotm.gui.custom.matter_creation;

import de.jakob.lotm.beyonders.abilities.tyrant.MatterAuthorityAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.CreateMatterPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class MatterCreationScreen extends Screen {
   private static final int COLUMNS = 12;
   private static final int ROWS = 7;
   private static final int SLOT = 20;
   private static final int GRID_WIDTH = 256;
   private static final int PANEL_HEIGHT = 198;
   private final List<ItemStack> all = new ArrayList<>();
   private final List<ItemStack> shown = new ArrayList<>();
   private EditBox search;
   private int scroll;

   public MatterCreationScreen() {
      super(Component.translatable("ability.lotmcraft.matter_authority.create"));

      for (Item item : BuiltInRegistries.ITEM) {
         if (MatterAuthorityAbility.creatable(item)) {
            this.all.add(new ItemStack(item));
         }
      }
   }

   private Component costText() {
      return Component.translatable("lotmcraft.matter_creation.cost", new Object[]{25});
   }

   private int panelWidth() {
      return Math.max(256, this.font.width(this.costText()) + 16);
   }

   private int gridLeft() {
      return this.left() + (this.panelWidth() - 240) / 2;
   }

   private int left() {
      return (this.width - this.panelWidth()) / 2;
   }

   private int top() {
      return (this.height - 198) / 2;
   }

   protected void init() {
      this.search = new EditBox(
         this.font, this.left() + 8, this.top() + 20, this.panelWidth() - 16, 14, Component.translatable("lotmcraft.matter_creation.search")
      );
      this.search.setHint(Component.translatable("lotmcraft.matter_creation.search"));
      this.search.setResponder(text -> this.filter());
      this.addRenderableWidget(this.search);
      this.setInitialFocus(this.search);
      this.filter();
   }

   private void filter() {
      String query = this.search == null ? "" : this.search.getValue().toLowerCase(Locale.ROOT);
      this.shown.clear();

      for (ItemStack stack : this.all) {
         if (query.isEmpty()
            || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
            || BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(query)) {
            this.shown.add(stack);
         }
      }

      this.scroll = 0;
   }

   private int maxScroll() {
      return Math.max(0, (this.shown.size() + 12 - 1) / 12 - 7);
   }

   private int slotAt(double mouseX, double mouseY) {
      int x = (int)mouseX - this.gridLeft();
      int y = (int)mouseY - this.top() - 40;
      if (x >= 0 && y >= 0 && x < 240 && y < 140) {
         int index = (this.scroll + y / 20) * 12 + x / 20;
         return index < this.shown.size() ? index : -1;
      } else {
         return -1;
      }
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      int left = this.left();
      int top = this.top();
      graphics.drawString(this.font, this.title, left + 8, top + 7, 10466559);

      for (int row = 0; row < 7; row++) {
         for (int column = 0; column < 12; column++) {
            int index = (this.scroll + row) * 12 + column;
            int x = this.gridLeft() + column * 20;
            int y = top + 40 + row * 20;
            graphics.fill(x, y, x + 20 - 2, y + 20 - 2, 1429228170);
            if (index < this.shown.size()) {
               graphics.renderItem(this.shown.get(index), x + 1, y + 1);
            }
         }
      }

      graphics.drawString(this.font, this.costText(), left + 8, top + 198 - 14, 11184810);
      int hovered = this.slotAt(mouseX, mouseY);
      if (hovered >= 0) {
         graphics.renderTooltip(this.font, this.shown.get(hovered), mouseX, mouseY);
      }
   }

   public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.renderBackground(graphics, mouseX, mouseY, partialTick);
      graphics.fill(this.left(), this.top(), this.left() + this.panelWidth(), this.top() + 198, -535816152);
      graphics.renderOutline(this.left(), this.top(), this.panelWidth(), 198, -11900200);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      int index = this.slotAt(mouseX, mouseY);
      if (index >= 0) {
         ItemStack stack = this.shown.get(index);
         int count = hasShiftDown() ? stack.getMaxStackSize() : 1;
         PacketHandler.sendToServer(new CreateMatterPacket(BuiltInRegistries.ITEM.getKey(stack.getItem()), count));
         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - (int)Math.signum(scrollY)));
      return true;
   }

   public boolean isPauseScreen() {
      return false;
   }
}
