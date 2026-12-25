package de.jakob.lotm.gui.custom.deduction;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class DeductionInventoryScreen extends Screen {
   private static final int SLOT = 18;
   private static final int COLUMNS = 9;
   private static final int PAD = 10;
   private static final int PANEL_W = 182;
   private static final int HOTBAR_GAP = 4;
   private static final int TEXT_HEADING = -731766;
   private static final int TEXT_DIM = -7567758;
   private static final int SLOT_EDGE = -10861008;
   private static final int SLOT_BACK = -15593974;
   private static final ResourceLocation SPR_DRAWER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/drawer");
   private static final ResourceLocation SPR_DIVIDER = ResourceLocation.fromNamespaceAndPath("lotmcraft", "introspect/divider");
   private final List<ItemStack> equipment;
   private final List<ItemStack> hands;
   private final List<ItemStack> items;
   private ItemStack hovered = ItemStack.EMPTY;

   public DeductionInventoryScreen(Component name, List<ItemStack> equipment, List<ItemStack> hands, List<ItemStack> items) {
      super(Component.translatable("gui.lotmcraft.deduction.inventory_title", new Object[]{name}));
      this.equipment = equipment;
      this.hands = hands;
      this.items = items;
   }

   private boolean playerLayout() {
      return this.items.size() == 36;
   }

   private int rows() {
      return (this.items.size() + 9 - 1) / 9;
   }

   private int panelHeight() {
      int carried = this.items.isEmpty() ? 10 : this.rows() * 18 + (this.playerLayout() ? 4 : 0);
      return 72 + carried + 8;
   }

   private int left() {
      return (this.width - 182) / 2;
   }

   private int top() {
      return (this.height - this.panelHeight()) / 2;
   }

   public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g, mouseX, mouseY, partialTick);
      int left = this.left();
      int top = this.top();
      RenderSystem.enableBlend();
      g.blitSprite(SPR_DRAWER, left, top, 182, this.panelHeight());
      g.blitSprite(SPR_DIVIDER, left + 5, top + 17, 172, 5);
      g.drawCenteredString(this.font, this.title.copy().withStyle(ChatFormatting.BOLD), left + 91, top + 7, -731766);
      this.hovered = ItemStack.EMPTY;
      int x = left + 10;
      g.drawString(this.font, Component.translatable("gui.lotmcraft.deduction.equipment"), x, top + 26, -7567758, false);
      int row = top + 37;

      for (int i = 0; i < this.equipment.size(); i++) {
         this.slot(g, this.equipment.get(i), x + i * 18, row, mouseX, mouseY);
      }

      for (int i = 0; i < this.hands.size(); i++) {
         this.slot(g, this.hands.get(i), x + (this.equipment.size() + 1 + i) * 18, row, mouseX, mouseY);
      }

      int grid = row + 18 + 6;
      g.drawString(this.font, Component.translatable("gui.lotmcraft.deduction.carried"), x, grid, -7567758, false);
      grid += 11;
      if (this.items.isEmpty()) {
         g.drawString(this.font, Component.translatable("gui.lotmcraft.deduction.nothing_carried"), x + 2, grid, -7567758, false);
      }

      for (int i = 0; i < this.items.size(); i++) {
         int line = i / 9;
         int y = grid + line * 18;
         if (this.playerLayout()) {
            y = i < 9 ? grid + 54 + 4 : grid + (line - 1) * 18;
         }

         this.slot(g, this.items.get(i), x + i % 9 * 18, y, mouseX, mouseY);
      }

      if (!this.hovered.isEmpty()) {
         g.renderTooltip(this.font, this.hovered, mouseX, mouseY);
      }
   }

   private void slot(GuiGraphics g, ItemStack stack, int x, int y, int mouseX, int mouseY) {
      g.fill(x, y, x + 18, y + 18, -10861008);
      g.fill(x + 1, y + 1, x + 18 - 1, y + 18 - 1, -15593974);
      if (!stack.isEmpty()) {
         g.renderItem(stack, x + 1, y + 1);
         g.renderItemDecorations(this.font, stack, x + 1, y + 1);
         if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
            g.fill(x + 1, y + 1, x + 18 - 1, y + 18 - 1, 1090519039);
            this.hovered = stack;
         }
      }
   }

   public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderTransparentBackground(g);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
