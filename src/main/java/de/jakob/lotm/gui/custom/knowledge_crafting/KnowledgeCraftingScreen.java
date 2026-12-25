package de.jakob.lotm.gui.custom.knowledge_crafting;

import de.jakob.lotm.beyonders.abilities.paragon.handler.KnowledgeCraftingMenu;
import de.jakob.lotm.LOTMCraft;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

public class KnowledgeCraftingScreen extends AbstractContainerScreen<KnowledgeCraftingMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "textures/gui/paragon/craft_mat.png");

    // Area of the bandana with the 3x3 grid (relative to the panel) - as in the reference
    private static final int BANDANA_X = 23, BANDANA_Y = 13, BANDANA_SIZE = 80;

    public KnowledgeCraftingScreen(KnowledgeCraftingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = KnowledgeCraftingMenu.WIDTH;
        this.imageHeight = KnowledgeCraftingMenu.HEIGHT;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderRemoveAllHint(g, mouseX, mouseY);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // No captions - the items simply lie on the tarp
    }

    /** The "[G] Remove all" hint next to the cursor when it is over the bandana and something lies in the grid. */
    private void renderRemoveAllHint(GuiGraphics g, int mouseX, int mouseY) {
        int x0 = this.leftPos + BANDANA_X;
        int y0 = this.topPos + BANDANA_Y;
        boolean over = mouseX >= x0 && mouseX < x0 + BANDANA_SIZE && mouseY >= y0 && mouseY < y0 + BANDANA_SIZE;
        if (!over || !gridHasItems() || !this.menu.getCarried().isEmpty()) {
            return;
        }

        Component text = Component.translatable("gui.lotmcraft.remove_all");
        String label = text.getString().toUpperCase(Locale.ROOT);
        int textW = this.font.width(label);
        int w = 6 + 14 + 6 + textW + 8;
        int h = 18;
        int x = mouseX + 12;
        int y = mouseY + 12;

        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(x, y, x + w, y + h, 0xD9141C24);
        g.fill(x + 5, y + 3, x + 19, y + 15, 0xFF2C3A48);
        g.renderOutline(x + 5, y + 3, 14, 12, 0xFF6E8294);
        g.drawCenteredString(this.font, "G", x + 12, y + 5, 0xFFFFFF);
        g.drawString(this.font, label, x + 25, y + 5, 0xFFE6EBF0, false);
        g.pose().popPose();
    }

    private boolean gridHasItems() {
        for (int i = KnowledgeCraftingMenu.GRID_START; i < KnowledgeCraftingMenu.GRID_END; i++) {
            if (this.menu.slots.get(i).hasItem()) {
                return true;
            }
        }
        return false;
    }

    /** G - return all items from the bandana to the inventory (shift-click on every grid cell). */
    private void removeAll() {
        for (int i = KnowledgeCraftingMenu.GRID_START; i < KnowledgeCraftingMenu.GRID_END; i++) {
            Slot slot = this.menu.slots.get(i);
            if (slot.hasItem()) {
                this.slotClicked(slot, slot.index, 0, ClickType.QUICK_MOVE);
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_G) {
            removeAll();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
