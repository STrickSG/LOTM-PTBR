package de.jakob.lotm.gui.custom.fate;

import de.jakob.lotm.gui.custom.fortune.FortuneButton;
import de.jakob.lotm.gui.custom.fortune.FortuneGui;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenConnectionOfFatePacket;
import de.jakob.lotm.network.packets.toServer.ConnectionOfFateActionPacket;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class ConnectionOfFateScreen extends Screen {
    private static final int PANEL_MARGIN = 28;
    private static final int ROW = 24;

    private final List<OpenConnectionOfFatePacket.MarkLine> lines;
    private int scroll;
    private OpenConnectionOfFatePacket.MarkLine editing;
    private EditBox amount;
    private boolean rebuildQueued;

    public ConnectionOfFateScreen(List<OpenConnectionOfFatePacket.MarkLine> lines) {
        super(Component.translatable("gui.lotmcraft.connection_of_fate"));
        this.lines = lines;
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        int visible = visibleRows();
        int start = PANEL_MARGIN + 22;
        for (int i = 0; i < visible; i++) {
            int index = scroll + i;
            if (index >= lines.size()) break;
            OpenConnectionOfFatePacket.MarkLine line = lines.get(index);
            int y = start + i * ROW;
            if (line.slot() <= -2) {
                int buttons = width - PANEL_MARGIN - 128;
                addRenderableWidget(new FortuneButton(buttons, y, 60, 20, Component.translatable("gui.lotmcraft.connection_of_fate.disable"), b -> send(line, 3, 0))
                        .accent(FortuneGui.GOLD));
                addRenderableWidget(new FortuneButton(buttons + 64, y, 64, 20, Component.translatable("gui.lotmcraft.connection_of_fate.remove_mark"), b -> send(line, 4, 0))
                        .accent(FortuneGui.MISFORTUNE));
                continue;
            }
            int buttons = width - PANEL_MARGIN - (itemCycle() ? 248 : 188);
            int shift = 0;
            if (itemCycle()) {
                addRenderableWidget(new FortuneButton(buttons, y, 56, 20, Component.translatable("gui.lotmcraft.connection_of_fate.item_cycle"), b -> send(line, 5, 0))
                        .accent(FortuneGui.GOLD));
                shift = 60;
            }
            addRenderableWidget(new FortuneButton(buttons + shift, y, 58, 20, Component.translatable("gui.lotmcraft.connection_of_fate.invest"), b -> edit(line))
                    .accent(FortuneGui.LUCK).selected(editing != null && same(editing, line)));
            addRenderableWidget(new FortuneButton(buttons + shift + 62, y, 64, 20, Component.translatable("gui.lotmcraft.connection_of_fate.teleport"), b -> send(line, 0, 0))
                    .accent(FortuneGui.CYAN_DIM));
            addRenderableWidget(new FortuneButton(buttons + shift + 130, y, 52, 20, Component.translatable("gui.lotmcraft.connection_of_fate.break"), b -> send(line, 1, 0))
                    .accent(FortuneGui.MISFORTUNE));
        }
        amount = new EditBox(font, width / 2 - 100, height - PANEL_MARGIN - 28, 96, 20, Component.translatable("gui.lotmcraft.connection_of_fate.amount"));
        amount.setMaxLength(8);
        amount.setFilter(ConnectionOfFateScreen::number);
        amount.visible = editing != null;
        addRenderableWidget(amount);
        addRenderableWidget(new FortuneButton(width / 2 + 4, height - PANEL_MARGIN - 28, 96, 20, Component.translatable("gui.lotmcraft.connection_of_fate.set"), b -> confirm())
                .accent(FortuneGui.GOLD).selected(true)).visible = editing != null;
        if (editing != null) setInitialFocus(amount);
    }

    private boolean itemCycle() {
        return minecraft != null && minecraft.player != null && ClientBeyonderCache.getSequence(minecraft.player.getUUID()) <= 1;
    }

    private int visibleRows() {
        return Math.max(1, (height - PANEL_MARGIN * 2 - 78) / ROW);
    }

    private static boolean number(String text) {
        if (text.isEmpty() || "-".equals(text)) return true;
        int start = text.charAt(0) == '-' ? 1 : 0;
        if (start == text.length()) return false;
        for (int i = start; i < text.length(); i++) {
            if (!Character.isDigit(text.charAt(i))) return false;
        }
        return true;
    }

    private void edit(OpenConnectionOfFatePacket.MarkLine line) {
        editing = line;
        rebuildQueued = true;
    }

    private void confirm() {
        if (editing == null || amount == null || amount.getValue().isEmpty()) return;
        int value;
        try {
            value = Integer.parseInt(amount.getValue());
        } catch (NumberFormatException ignored) {
            return;
        }
        send(editing, 2, value);
    }

    private void send(OpenConnectionOfFatePacket.MarkLine line, int action, int value) {
        PacketHandler.sendToServer(new ConnectionOfFateActionPacket(action, line.markId(), line.holderId(), line.slot(), line.entityId(), value));
        if (action == 0) onClose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, lines.size() - visibleRows());
        int next = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, max);
        if (next != scroll) {
            scroll = next;
            String typed = amount == null ? "" : amount.getValue();
            rebuild();
            if (amount != null) amount.setValue(typed);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (editing != null && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            confirm();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        FortuneGui.backdrop(graphics, width, height);
        FortuneGui.panel(graphics, PANEL_MARGIN - 6, PANEL_MARGIN - 6, width - PANEL_MARGIN * 2 + 12, height - PANEL_MARGIN * 2 + 12);
        FortuneGui.divider(graphics, PANEL_MARGIN, PANEL_MARGIN + 16, width - PANEL_MARGIN * 2);
        int start = PANEL_MARGIN + 22;
        int visible = visibleRows();
        for (int i = 0; i < visible; i++) {
            int index = scroll + i;
            if (index >= lines.size()) break;
            OpenConnectionOfFatePacket.MarkLine line = lines.get(index);
            int y = start + i * ROW - 1;
            int accent = line.slot() <= -2 ? FortuneGui.GOLD : editing != null && same(editing, line) ? FortuneGui.GOLD : FortuneGui.CYAN_DIM;
            graphics.fill(PANEL_MARGIN, y, width - PANEL_MARGIN, y + 22, i % 2 == 0 ? 0xC0111923 : 0xC00C121A);
            graphics.fill(PANEL_MARGIN, y, PANEL_MARGIN + 2, y + 22, accent);
        }
        if (lines.size() > visible) {
            int trackX = width - PANEL_MARGIN + 2;
            int trackHeight = visible * ROW - 2;
            int thumb = Math.max(10, trackHeight * visible / lines.size());
            int thumbY = start + (trackHeight - thumb) * scroll / Math.max(1, lines.size() - visible);
            graphics.fill(trackX, start, trackX + 2, start + trackHeight, FortuneGui.TRACK);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumb, FortuneGui.GOLD_DIM);
        }
        if (editing != null) {
            int y = height - PANEL_MARGIN - 28;
            Component label = Component.translatable("gui.lotmcraft.connection_of_fate.amount");
            int labelX = width / 2 - 108 - font.width(label);
            FortuneGui.well(graphics, labelX - 8, y - 3, width / 2 + 108 - labelX + 8, 26, FortuneGui.GOLD);
            graphics.drawString(font, label, labelX, y + 6, FortuneGui.GOLD, true);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (rebuildQueued) {
            rebuildQueued = false;
            String typed = amount == null ? "" : amount.getValue();
            rebuild();
            if (amount != null) {
                amount.setValue(typed);
                setInitialFocus(amount);
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        FortuneGui.header(graphics, font, title, PANEL_MARGIN, PANEL_MARGIN + 3, width - PANEL_MARGIN * 2);
        if (lines.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("gui.lotmcraft.connection_of_fate.empty"), width / 2, PANEL_MARGIN + 36, 0xFF9AD4DC);
            return;
        }
        int textWidth = width - PANEL_MARGIN * 2 - (itemCycle() ? 267 : 207);
        int start = PANEL_MARGIN + 22;
        int visible = visibleRows();
        for (int i = 0; i < visible; i++) {
            int index = scroll + i;
            if (index >= lines.size()) break;
            OpenConnectionOfFatePacket.MarkLine line = lines.get(index);
            if (line.slot() <= -2) {
                Component name = Component.translatable(line.slot() == -2 ? "ability.lotmcraft.cycle_of_fate.cycle" : "ability.lotmcraft.cycle_of_fate.mark");
                Component label = "stilled".equals(line.item())
                        ? Component.translatable("gui.lotmcraft.connection_of_fate.cycle_stilled", name, line.x(), line.y(), line.z(), line.dimension())
                        : Component.translatable("gui.lotmcraft.connection_of_fate.cycle", name, line.x(), line.y(), line.z(), line.dimension());
                String shown = font.plainSubstrByWidth(label.getString(), textWidth);
                graphics.drawString(font, shown, PANEL_MARGIN + 7, start + i * ROW + 6, 0xFFF6E7A8);
                continue;
            }
            Component label = line.holder().isEmpty()
                    ? Component.translatable("gui.lotmcraft.connection_of_fate.ground", line.item(), line.x(), line.y(), line.z(), line.dimension())
                    : Component.translatable("gui.lotmcraft.connection_of_fate.held", line.item(), line.holder(), line.x(), line.y(), line.z(), line.dimension());
            String shown = font.plainSubstrByWidth(label.getString(), textWidth);
            int color = editing != null && same(editing, line) ? 0xFFF6E7A8 : 0xFFC0F6FC;
            graphics.drawString(font, shown, PANEL_MARGIN + 7, start + i * ROW + 6, color);
        }
    }

    private static boolean same(OpenConnectionOfFatePacket.MarkLine left, OpenConnectionOfFatePacket.MarkLine right) {
        return left.markId().equals(right.markId()) && left.holderId().equals(right.holderId()) && left.slot() == right.slot() && left.entityId().equals(right.entityId());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
