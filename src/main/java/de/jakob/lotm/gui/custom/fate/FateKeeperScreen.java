package de.jakob.lotm.gui.custom.fate;

import de.jakob.lotm.gui.custom.fortune.FortuneButton;
import de.jakob.lotm.gui.custom.fortune.FortuneGui;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.FateKeeperActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

public class FateKeeperScreen extends Screen {
    private static final int PANEL_WIDTH = 340;
    private static final int ROW = 24;
    private static final int TOP = 26;

    private final List<String> lines;
    private int scroll;
    private int panelX;
    private int panelY;
    private int panelHeight;

    public FateKeeperScreen(List<String> lines) {
        super(Component.translatable("gui.lotmcraft.fate_keeper"));
        this.lines = lines;
    }

    private int visibleRows() {
        return Math.max(1, Math.min(lines.size(), (height - 60) / ROW));
    }

    @Override
    protected void init() {
        panelHeight = lines.isEmpty() ? TOP + 22 : TOP + visibleRows() * ROW + 6;
        panelX = width / 2 - PANEL_WIDTH / 2;
        panelY = height / 2 - panelHeight / 2;
        scroll = Mth.clamp(scroll, 0, Math.max(0, lines.size() - visibleRows()));
        int left = panelX + 10;
        int top = panelY + TOP;
        if (lines.isEmpty()) return;
        for (int row = 0; row < visibleRows(); row++) {
            final int index = scroll + row;
            if (index >= lines.size()) break;
            int y = top + row * ROW;
            addRenderableWidget(FortuneButton.display(left, y, 218, 20, Component.literal(lines.get(index)))
                    .accent(FortuneGui.CYAN_DIM).alignLeft().fullTextTooltip());
            addRenderableWidget(new FortuneButton(left + 222, y, 30, 20, Component.translatable("gui.lotmcraft.fate_keeper.shorten"), b -> send(index, 2))
                    .accent(FortuneGui.GOLD));
            addRenderableWidget(new FortuneButton(left + 255, y, 30, 20, Component.translatable("gui.lotmcraft.fate_keeper.prolong"), b -> send(index, 1))
                    .accent(FortuneGui.LUCK));
            addRenderableWidget(new FortuneButton(left + 288, y, 30, 20, Component.translatable("gui.lotmcraft.fate_keeper.remove"), b -> send(index, 0))
                    .accent(FortuneGui.MISFORTUNE));
        }
    }

    private void send(int index, int action) {
        PacketHandler.sendToServer(new FateKeeperActionPacket(index, action));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int next = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, lines.size() - visibleRows()));
        if (next != scroll) {
            scroll = next;
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        FortuneGui.backdrop(graphics, width, height);
        FortuneGui.panel(graphics, panelX, panelY, PANEL_WIDTH, panelHeight);
        FortuneGui.divider(graphics, panelX + 10, panelY + TOP - 5, PANEL_WIDTH - 20);
        int visible = visibleRows();
        if (lines.size() > visible) {
            int trackX = panelX + PANEL_WIDTH - 6;
            int trackTop = panelY + TOP;
            int trackHeight = visible * ROW - 4;
            int thumb = Math.max(10, trackHeight * visible / lines.size());
            int thumbY = trackTop + (trackHeight - thumb) * scroll / Math.max(1, lines.size() - visible);
            graphics.fill(trackX, trackTop, trackX + 2, trackTop + trackHeight, FortuneGui.TRACK);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumb, FortuneGui.GOLD_DIM);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        FortuneGui.header(graphics, font, title, panelX, panelY + 9, PANEL_WIDTH);
        if (lines.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("gui.lotmcraft.fate_keeper.empty"), width / 2, panelY + TOP + 4, 0xFF9AD4DC);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
