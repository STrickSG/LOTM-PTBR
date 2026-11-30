package de.jakob.lotm.gui.custom.manufacturing;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ManufacturingScreen<T extends ManufacturingMenu> extends AbstractContainerScreen<T> {
    private static final int OPTIONS_X = 44;
    private static final int OPTIONS_Y = 20;
    private static final int BASE_OPTIONS_WIDTH = 202;
    private static final int BASE_WIDTH = 256;
    private static final int ROW_HEIGHT = 10;
    private static final int VISIBLE_ROWS = 7;
    private static final int BACKGROUND = 0xFF2B2118;
    private static final int BORDER = 0xFFB08A4A;
    private static final int SLOT_OUTER = 0xFF8B8B8B;
    private static final int SLOT_INNER = 0xFF373737;
    private static final int ROW = 0xFF3D3022;
    private static final int ROW_HOVER = 0xFF5C4630;
    private static final int SEARCH_WIDTH = 100;

    public ManufacturingScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 186;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = ManufacturingMenu.INVENTORY_X;
        this.inventoryLabelY = ManufacturingMenu.INVENTORY_Y - 11;
    }

    private int scroll = 0;
    private EditBox search;
    private int optionsWidth = BASE_OPTIONS_WIDTH;

    @Override
    protected void init() {
        int needed = titleLabelX + font.width(title) + 8 + (menu.searchable() ? SEARCH_WIDTH + 6 : 0);
        this.imageWidth = Math.max(BASE_WIDTH, needed);
        this.optionsWidth = BASE_OPTIONS_WIDTH + imageWidth - BASE_WIDTH;
        super.init();
        if (!menu.searchable()) return;
        search = new EditBox(font, leftPos + OPTIONS_X + optionsWidth - SEARCH_WIDTH - 4, topPos + 4, SEARCH_WIDTH, 12, Component.translatable("gui.lotmcraft.manufacturing.search"));
        search.setMaxLength(50);
        search.setHint(Component.translatable("gui.lotmcraft.manufacturing.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setResponder(text -> scroll = 0);
        addRenderableWidget(search);
    }

    private List<Integer> visible() {
        List<String> options = menu.getOptions();
        List<Integer> indices = new ArrayList<>();
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < options.size(); i++) {
            if (query.isEmpty() || rowLabel(i, options.get(i)).getString().toLowerCase(Locale.ROOT).contains(query)
                    || options.get(i).toLowerCase(Locale.ROOT).contains(query)) indices.add(i);
        }
        return indices;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (search != null && search.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            search.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private Component fitted(Component label) {
        if (font.width(label) <= (optionsWidth - 10)) return label;
        String trimmed = font.plainSubstrByWidth(label.getString(), (optionsWidth - 10) - font.width("...")) + "...";
        return Component.literal(trimmed).withStyle(label.getStyle());
    }

    private int maxScroll() {
        return Math.max(0, visible().size() - VISIBLE_ROWS);
    }

    private int hoveredRow(double mouseX, double mouseY) {
        List<Integer> shown = visible();
        int x = leftPos + OPTIONS_X;
        for (int row = 0; row < VISIBLE_ROWS && row + scroll < shown.size(); row++) {
            int y = topPos + OPTIONS_Y + row * ROW_HEIGHT;
            if (mouseX >= x && mouseX < x + optionsWidth && mouseY >= y && mouseY < y + ROW_HEIGHT) return shown.get(row + scroll);
        }
        return -1;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (maxScroll() > 0 && mouseX >= leftPos + OPTIONS_X && mouseX < leftPos + OPTIONS_X + optionsWidth) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static Component tokenName(String token) {
        String value = token.substring(2);
        return switch (token.charAt(0)) {
            case 'C' -> value.contains("#")
                    ? Component.translatable("gui.lotmcraft.manufacturing.sub_ability", Component.translatable("lotmcraft." + value.split("#", 3)[0]), Component.translatable(value.split("#", 3)[2]))
                    : Component.translatable("lotmcraft." + value);
            case 'A' -> Component.translatable("lotmcraft." + value);
            case 'N' -> Component.translatable("lotm.negative_effect." + value);
            case 'W' -> Component.translatable("lotm.mythical.weapon." + value);
            case 'M' -> Component.translatable("lotm.body_mod." + value);
            case 'G' -> Component.translatable("lotm.golem.tier." + value);
            case 'P' -> Component.translatable("lotm.pathway." + value);
            case 'T' -> value.equals("water") ? Component.translatable("item.minecraft.potion.effect.water")
                    : BuiltInRegistries.ITEM.get(ResourceLocation.parse(value)).getDescription();
            case 'Q' -> Component.translatable("gui.lotmcraft.manufacturing.sequence_choice", value);
            case 'Y' -> Component.translatable("lotm.mythical.art." + value);
            case 'Z' -> BuiltInRegistries.ITEM.get(ResourceLocation.parse(value.substring(value.indexOf('|') + 1))).getDescription().copy()
                    .append(Component.literal("  " + value.substring(0, value.indexOf('|'))).withStyle(ChatFormatting.DARK_GRAY));
            case 'X' -> Component.translatable("item.lotmcraft.mythical_potion",
                    BuiltInRegistries.MOB_EFFECT.getOptional(ResourceLocation.parse(value)).map(effect -> effect.getDisplayName()).orElse(Component.literal(value)));
            case 'E' -> Component.translatable("enchantment." + ResourceLocation.parse(value).getNamespace() + "." + ResourceLocation.parse(value).getPath());
            case 'D' -> value.matches("\\d+:\\d+")
                    ? Component.translatable("lotm.sealed_artifact.design_name",
                    Component.translatable("lotm.artifact_name.adjective." + value.split(":")[0]),
                    Component.translatable("lotm.artifact_name.epithet." + value.split(":")[1]))
                    : SealedArtifactHandler.nameComponent(value, null, null);
            default -> Component.literal(value);
        };
    }

    static Component rowLabel(int index, String option) {
        String[] tokens = option.split(";");
        if (tokens[0].startsWith("I:")) {
            String[] info = tokens[0].split(":");
            return Component.translatable("gui.lotmcraft.manufacturing." + info[1], info[2], info[3]).withStyle(ChatFormatting.ITALIC);
        }
        if (tokens[0].startsWith("N:") || tokens[0].startsWith("A:") || tokens[0].startsWith("M:") || tokens[0].startsWith("Z:")) {
            boolean picked = option.endsWith(";*");
            return Component.literal(picked ? "\u2714 " : "   ").append(tokenName(tokens[0])).withStyle(picked ? ChatFormatting.GREEN : ChatFormatting.WHITE);
        }
        for (String token : tokens) {
            if (token.startsWith("W:") || token.startsWith("C:") || token.startsWith("G:") || token.startsWith("P:")
                    || token.startsWith("T:") || token.startsWith("D:") || token.startsWith("Q:") || token.startsWith("X:") || token.startsWith("E:") || token.startsWith("Y:")) return tokenName(token);
            if (token.startsWith("S:")) return Component.translatable("gui.lotmcraft.manufacturing." + token.substring(2), index + 1);
        }
        return Component.translatable("gui.lotmcraft.manufacturing.option", index + 1);
    }

    private static Component requirementLine(String encoded) {
        String[] parts = encoded.split(":");
        return switch (parts[0]) {
            case "item" -> {
                ResourceLocation id = ResourceLocation.tryParse(parts[1] + ":" + parts[2]);
                Component name = id == null ? Component.literal(parts[2]) : BuiltInRegistries.ITEM.get(id).getDescription();
                yield Component.literal(" - " + parts[3] + "x ").append(name).withStyle(ChatFormatting.AQUA);
            }
            case "blood" -> Component.literal(" - ").append(Component.translatable("gui.lotmcraft.body_modification.blood", Component.translatable("lotm.pathway." + parts[1]))).withStyle(ChatFormatting.AQUA);
            case "characteristic" -> Component.literal(" - ").append(Component.translatable("gui.lotmcraft.body_modification.characteristic", parts[1])).withStyle(ChatFormatting.AQUA);
            default -> Component.literal(" - ").append(Component.translatable("gui.lotmcraft.body_modification." + parts[0])).withStyle(ChatFormatting.AQUA);
        };
    }

    static List<Component> tooltip(String option) {
        MutableComponent powers = Component.empty();
        MutableComponent negatives = Component.empty();
        boolean anyPower = false;
        boolean anyNegative = false;
        List<Component> details = new ArrayList<>();
        Component cost = null;
        for (String token : option.split(";")) {
            if (token.length() < 2) continue;
            switch (token.charAt(0)) {
                case 'A' -> {
                    if (anyPower) powers.append(", ");
                    powers.append(tokenName(token));
                    anyPower = true;
                }
                case 'N' -> {
                    if (anyNegative) negatives.append(", ");
                    negatives.append(tokenName(token));
                    anyNegative = true;
                }
                case 'W' -> details.add(Component.translatable("lotm.mythical.weapon." + token.substring(2) + ".description").withStyle(ChatFormatting.GRAY));
                case 'Y' -> details.add(Component.translatable("lotm.mythical.art." + token.substring(2) + ".description").withStyle(ChatFormatting.GRAY));
                case 'C' -> details.add(Component.translatable("gui.lotmcraft.manufacturing.charm", tokenName(token)).withStyle(ChatFormatting.GRAY));
                case 'S' -> {
                    if (token.equals("S:delete_design")) details.add(Component.translatable("gui.lotmcraft.manufacturing.delete_design").withStyle(ChatFormatting.RED));
                    if (token.equals("S:rename_design")) details.add(Component.translatable("gui.lotmcraft.manufacturing.rename_design").withStyle(ChatFormatting.YELLOW));
                    if (token.equals("S:design_actions")) {
                        details.add(Component.translatable("gui.lotmcraft.manufacturing.rename_design").withStyle(ChatFormatting.YELLOW));
                        details.add(Component.translatable("gui.lotmcraft.manufacturing.delete_design").withStyle(ChatFormatting.RED));
                    }
                }
                case '$' -> cost = Component.translatable("gui.lotmcraft.manufacturing.cost", token.substring(2)).withStyle(ChatFormatting.AQUA);
                case 'M' -> details.add(Component.translatable("lotm.body_mod." + token.substring(2) + ".description").withStyle(ChatFormatting.GRAY));
                case 'G' -> details.add(Component.translatable("lotm.golem.tier." + token.substring(2) + ".description").withStyle(ChatFormatting.GRAY));
                case 'R' -> details.add(requirementLine(token.substring(2)));
                case 'U' -> details.add(Component.translatable("gui.lotmcraft.body_modification.undo", token.substring(2)).withStyle(ChatFormatting.YELLOW));
                case 'V' -> details.add(Component.translatable("gui.lotmcraft.body_modification.remove_installed", token.substring(2)).withStyle(ChatFormatting.YELLOW));
                case 'X' -> details.add(Component.translatable("gui.lotmcraft.body_modification.installed_count", token.substring(2)).withStyle(ChatFormatting.GREEN));
                case 'K' -> details.add(Component.translatable("gui.lotmcraft.body_modification.weight", token.substring(2)).withStyle(ChatFormatting.DARK_GRAY));
                default -> {
                }
            }
        }
        List<Component> lines = new ArrayList<>();
        if (anyPower) lines.add(Component.translatable("gui.lotmcraft.manufacturing.powers", powers).withStyle(ChatFormatting.GOLD));
        if (anyNegative) lines.add(Component.translatable("gui.lotmcraft.manufacturing.negatives", negatives).withStyle(ChatFormatting.RED));
        lines.addAll(details);
        if (cost != null) lines.add(cost);
        return lines;
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos - 1, topPos - 1, leftPos + imageWidth + 1, topPos + imageHeight + 1, BORDER);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BACKGROUND);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, SLOT_OUTER);
            graphics.fill(x, y, x + 16, y + 16, SLOT_INNER);
        }
        List<String> options = menu.getOptions();
        List<Integer> shown = visible();
        scroll = Math.min(scroll, maxScroll());
        int hovered = hoveredRow(mouseX, mouseY);
        int x = leftPos + OPTIONS_X;
        for (int row = 0; row < VISIBLE_ROWS && row + scroll < shown.size(); row++) {
            int i = shown.get(row + scroll);
            int y = topPos + OPTIONS_Y + row * ROW_HEIGHT;
            graphics.fill(x, y, x + optionsWidth - 4, y + ROW_HEIGHT - 1, i == hovered ? ROW_HOVER : ROW);
            graphics.drawString(font, fitted(rowLabel(i, options.get(i))), x + 3, y + 1, 0xFFE8CF94, false);
        }
        if (maxScroll() > 0) {
            int trackHeight = VISIBLE_ROWS * ROW_HEIGHT - 1;
            int thumbHeight = Math.max(6, trackHeight * VISIBLE_ROWS / shown.size());
            int thumbY = topPos + OPTIONS_Y + (trackHeight - thumbHeight) * scroll / maxScroll();
            graphics.fill(x + optionsWidth - 3, topPos + OPTIONS_Y, x + optionsWidth, topPos + OPTIONS_Y + trackHeight, ROW);
            graphics.fill(x + optionsWidth - 3, thumbY, x + optionsWidth, thumbY + thumbHeight, BORDER);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0xFFF4D58A, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFF4D58A, false);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int hovered = hoveredRow(mouseX, mouseY);
        if (hovered >= 0) {
            List<Component> lines = tooltip(menu.getOptions().get(hovered));
            Component label = rowLabel(hovered, menu.getOptions().get(hovered));
            if (font.width(label) > (optionsWidth - 10)) lines.addFirst(label);
            if (!lines.isEmpty()) graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
        else renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int hovered = hoveredRow(mouseX, mouseY);
        if (button == 0 && hovered >= 0 && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, hovered);
            return true;
        }
        if (button == 1 && hovered >= 0 && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, hovered + ManufacturingMenu.SECONDARY_OFFSET);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
