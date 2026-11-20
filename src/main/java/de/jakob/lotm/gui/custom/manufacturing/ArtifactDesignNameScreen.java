package de.jakob.lotm.gui.custom.manufacturing;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.RenameArtifactDesignPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class ArtifactDesignNameScreen extends Screen {
    private final int index;
    private final String initial;
    private EditBox name;

    public ArtifactDesignNameScreen(int index, String initial) {
        super(Component.translatable("gui.lotmcraft.manufacturing.name_design"));
        this.index = index;
        this.initial = initial;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        this.name = new EditBox(this.font, centerX - 100, centerY - 10, 200, 20, Component.translatable("gui.lotmcraft.manufacturing.name_design"));
        this.name.setMaxLength(RenameArtifactDesignPacket.MAX_LENGTH);
        this.name.setValue(initial);
        this.addRenderableWidget(this.name);
        this.setInitialFocus(this.name);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> confirm())
                .bounds(centerX - 50, centerY + 16, 100, 20)
                .build());
    }

    private void confirm() {
        PacketHandler.sendToServer(new RenameArtifactDesignPacket(index, name.getValue()));
        this.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            confirm();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 26, 0xFFF4D58A);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
