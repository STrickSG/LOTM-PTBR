package de.jakob.lotm.gui.custom.mirror_view;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.MirrorViewSelectedPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MirrorViewScreen extends Screen {
    private final List<String> mirrors;

    public MirrorViewScreen(List<String> mirrors) {
        super(Component.translatable("gui.lotmcraft.mirror_view.title"));
        this.mirrors = mirrors;
    }

    @Override
    protected void init() {
        int width = 220;
        int top = this.height / 2 - mirrors.size() * 12 - 4;
        for (int i = 0; i < mirrors.size(); i++) {
            int index = i;
            this.addRenderableWidget(Button.builder(Component.literal(mirrors.get(i)), button -> choose(index))
                    .bounds(this.width / 2 - width / 2, top + i * 24, width, 20)
                    .build());
        }
    }

    private void choose(int index) {
        PacketHandler.sendToServer(new MirrorViewSelectedPacket(index));
        this.onClose();
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int top = this.height / 2 - mirrors.size() * 12 - 24;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top, 0x9FD8FF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
