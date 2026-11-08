package de.jakob.lotm.gui.custom.fate;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.FateKeeperActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public class FateKeeperScreen extends Screen {
    private final List<String> lines;

    public FateKeeperScreen(List<String> lines) {
        super(Component.translatable("gui.lotmcraft.fate_keeper"));
        this.lines = lines;
    }

    @Override
    protected void init() {
        int left = width / 2 - 160;
        int top = 36;
        if (lines.isEmpty()) return;
        for (int i = 0; i < lines.size(); i++) {
            final int index = i;
            int y = top + i * 22;
            addRenderableWidget(Button.builder(Component.literal(lines.get(i)), b -> {})
                    .bounds(left, y, 220, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.fate_keeper.shorten"), b -> send(index, 2))
                    .bounds(left + 224, y, 32, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.fate_keeper.prolong"), b -> send(index, 1))
                    .bounds(left + 258, y, 32, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.fate_keeper.remove"), b -> send(index, 0))
                    .bounds(left + 292, y, 28, 20).build());
        }
    }

    private void send(int index, int action) {
        PacketHandler.sendToServer(new FateKeeperActionPacket(index, action));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 16, 0xFFC0F6FC);
        if (lines.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("gui.lotmcraft.fate_keeper.empty"), width / 2, 48, 0xFF9AD4DC);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
