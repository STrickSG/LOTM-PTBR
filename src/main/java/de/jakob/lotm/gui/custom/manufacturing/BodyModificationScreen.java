package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModifications;
import de.jakob.lotm.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BodyModificationScreen extends AbstractContainerScreen<BodyModificationMenu> {
    private static final int PANEL_WIDTH = 330;
    private static final int BODY_HEIGHT = 150;
    private static final int BODY_TOP = -60;
    private static final int SLOT = 18;
    private static final int SLOT_STEP = 19;
    private static final int PER_ROW = 6;
    private static final int COLUMN_WIDTH = PER_ROW * SLOT_STEP;
    private static final int HEADER = 10;
    private static final int CATEGORY_GAP = 4;
    private static final int BACKGROUND = 0xFF2B2118;
    private static final int GRID = 0x18B08A4A;
    private static final int BORDER = 0xFFB08A4A;
    private static final int ACCENT = 0xFFF4D58A;
    private static final int INSTALLED = 0xFF8FE07A;
    private static final int SLOT_FILL = 0xFF373737;
    private static final int SLOT_EDGE = 0xFF8B8B8B;
    private static final int SLOT_HOVER = 0xFF5C4630;
    private static final int TEXT = 0xFFF4D58A;
    private static final String[] LEFT = {"head", "skeleton", "skin"};
    private static final String[] RIGHT = {"organs", "legs", "implants", "disguise"};

    private record Cell(int index, int x, int y, Item icon, boolean installed, boolean adds, String count) {
    }

    private final List<Cell> cells = new ArrayList<>();

    public BodyModificationScreen(BodyModificationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 186;
        this.inventoryLabelX = ManufacturingMenu.INVENTORY_X;
        this.inventoryLabelY = ManufacturingMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        topPos = Math.max(-BODY_TOP + 4, topPos - BODY_TOP / 2);
    }

    private int panelX() {
        return leftPos + imageWidth / 2 - PANEL_WIDTH / 2;
    }

    private int panelY() {
        return topPos + BODY_TOP;
    }

    private static String category(String id) {
        if (id.startsWith(BodyModifications.DISGUISE_PREFIX)) return "disguise";
        if (id.startsWith("armour_plates")) return "skin";
        return switch (id) {
            case "cognition_speed", "mental_resistance", "ocular_enhancement" -> "head";
            case "bone_density", "muscle_microfilaments", "gigantification", "ageless_vessel" -> "skeleton";
            case "element_resistant_skin", "sanctified_warding", "accursed_warding" -> "skin";
            case "mechanical_stomach", "liver_kidneys", "hormone_receptors", "cell_division", "lung_filters", "artificial_gills" -> "organs";
            case "propulsion" -> "legs";
            default -> "implants";
        };
    }

    private static Item icon(String id) {
        if (id.startsWith(BodyModifications.DISGUISE_PREFIX)) {
            Item egg = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(id.substring(BodyModifications.DISGUISE_PREFIX.length()) + "_spawn_egg"));
            if (egg != Items.AIR) return egg;
        }
        BodyModifications.Modification modification = BodyModifications.get(id);
        if (modification == null) return Items.PAPER;
        for (BodyModifications.Requirement requirement : modification.requirements()) {
            switch (requirement.kind()) {
                case "item" -> {
                    return requirement.item();
                }
                case "blood" -> {
                    return ModItems.BLOOD.get();
                }
                case "artifact" -> {
                    return ModItems.SEALED_ARTIFACT.get();
                }
                case "tool" -> {
                    return Items.IRON_PICKAXE;
                }
                default -> {
                }
            }
        }
        return Items.PAPER;
    }

    private static String token(String option, char prefix) {
        for (String token : option.split(";")) {
            if (token.length() >= 2 && token.charAt(0) == prefix && token.charAt(1) == ':') return token.substring(2);
        }
        return null;
    }

    private void layout() {
        cells.clear();
        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        List<String> options = menu.getOptions();
        for (int i = 0; i < options.size(); i++) {
            String option = options.get(i);
            String id = token(option, 'M');
            String key = id != null ? category(id) : option.startsWith("D:") ? "implants" : null;
            if (key == null) continue;
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(i);
        }
        placeColumn(groups, LEFT, panelX() + 8);
        placeColumn(groups, RIGHT, panelX() + PANEL_WIDTH - 8 - COLUMN_WIDTH);
    }

    private void placeColumn(Map<String, List<Integer>> groups, String[] keys, int x) {
        int y = panelY() + 16;
        List<String> options = menu.getOptions();
        for (String key : keys) {
            List<Integer> indices = groups.get(key);
            if (indices == null || indices.isEmpty()) continue;
            int row = 0;
            int column = 0;
            for (int index : indices) {
                String option = options.get(index);
                String id = token(option, 'M');
                boolean installed = option.endsWith(";*") || option.startsWith("D:");
                boolean adds = !installed && token(option, 'X') != null;
                Item icon = id != null ? icon(id) : ModItems.SEALED_ARTIFACT.get();
                String count = installed ? token(option, 'X') : null;
                cells.add(new Cell(index, x + column * SLOT_STEP, y + HEADER + row * SLOT_STEP, icon, installed, adds, count));
                if (++column >= PER_ROW) {
                    column = 0;
                    row++;
                }
            }
            int rows = row + (column > 0 ? 1 : 0);
            categoryLabels.put(key, new int[]{x, y});
            y += HEADER + rows * SLOT_STEP + CATEGORY_GAP;
        }
    }

    private final Map<String, int[]> categoryLabels = new LinkedHashMap<>();

    private Cell hovered(double mouseX, double mouseY) {
        for (Cell cell : cells) {
            if (mouseX >= cell.x && mouseX < cell.x + SLOT && mouseY >= cell.y && mouseY < cell.y + SLOT) return cell;
        }
        return null;
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int px = panelX();
        int py = panelY();
        int bottom = topPos + imageHeight;
        graphics.fill(px - 1, py - 1, px + PANEL_WIDTH + 1, bottom + 1, BORDER);
        graphics.fill(px, py, px + PANEL_WIDTH, bottom, BACKGROUND);
        for (int gx = px + 10; gx < px + PANEL_WIDTH; gx += 20) graphics.fill(gx, py, gx + 1, bottom, GRID);
        for (int gy = py + 10; gy < bottom; gy += 20) graphics.fill(px, gy, px + PANEL_WIDTH, gy + 1, GRID);
        graphics.fill(px + 6, py + 12, px + PANEL_WIDTH - 6, py + 13, ACCENT);
        graphics.fill(px + 6, topPos + ManufacturingMenu.INVENTORY_Y - 14, px + PANEL_WIDTH - 6, topPos + ManufacturingMenu.INVENTORY_Y - 13, BORDER);

        int modelLeft = px + 8 + COLUMN_WIDTH + 6;
        int modelRight = px + PANEL_WIDTH - 8 - COLUMN_WIDTH - 6;
        if (minecraft != null && minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, modelLeft, py + 16, modelRight, py + BODY_HEIGHT - 12, 52, 0.0625f, mouseX, mouseY, menu.displayedEntity());
        }

        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, SLOT_EDGE);
            graphics.fill(x, y, x + 16, y + 16, SLOT_FILL);
        }

        categoryLabels.clear();
        layout();
        Cell hover = hovered(mouseX, mouseY);
        for (Map.Entry<String, int[]> entry : categoryLabels.entrySet()) {
            graphics.drawString(font, Component.translatable("gui.lotmcraft.body_modification.category." + entry.getKey()), entry.getValue()[0], entry.getValue()[1], ACCENT, false);
        }
        for (Cell cell : cells) {
            int edge = cell.installed ? INSTALLED : SLOT_EDGE;
            graphics.fill(cell.x - 1, cell.y - 1, cell.x + SLOT + 1, cell.y + SLOT + 1, edge);
            graphics.fill(cell.x, cell.y, cell.x + SLOT, cell.y + SLOT, cell == hover ? SLOT_HOVER : SLOT_FILL);
            if (cell.installed) graphics.fill(cell.x, cell.y, cell.x + 1, cell.y + SLOT, INSTALLED);
            graphics.renderItem(new ItemStack(cell.icon), cell.x + 1, cell.y + 1);
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        for (Cell cell : cells) {
            if (cell.adds) graphics.drawString(font, "+", cell.x + SLOT - 6, cell.y + SLOT - 9, ACCENT, true);
            if (cell.count != null) graphics.drawString(font, "x" + cell.count, cell.x + SLOT - font.width("x" + cell.count), cell.y + SLOT - 8, INSTALLED, true);
        }
        graphics.pose().popPose();

        List<String> options = menu.getOptions();
        if (!options.isEmpty() && options.getFirst().startsWith("I:")) {
            Component info = ManufacturingScreen.rowLabel(0, options.getFirst());
            graphics.drawCenteredString(font, info.copy().withStyle(ChatFormatting.GOLD), px + PANEL_WIDTH / 2, py + BODY_HEIGHT - 10, INSTALLED);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, title, imageWidth / 2, BODY_TOP + 2, ACCENT);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Cell cell = hovered(mouseX, mouseY);
        if (cell != null && cell.index < menu.getOptions().size()) {
            String option = menu.getOptions().get(cell.index);
            List<Component> lines = new ArrayList<>();
            lines.add(ManufacturingScreen.rowLabel(cell.index, option).copy().withStyle(cell.installed ? ChatFormatting.GREEN : ChatFormatting.WHITE));
            lines.addAll(ManufacturingScreen.tooltip(option));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
        else renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Cell cell = hovered(mouseX, mouseY);
        if (cell != null && minecraft != null && minecraft.gameMode != null && (button == 0 || button == 1)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, cell.index + (button == 1 ? ManufacturingMenu.SECONDARY_OFFSET : 0));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        int px = panelX();
        return mouseX < px || mouseY < panelY() || mouseX >= px + PANEL_WIDTH || mouseY >= topPos + imageHeight;
    }
}
