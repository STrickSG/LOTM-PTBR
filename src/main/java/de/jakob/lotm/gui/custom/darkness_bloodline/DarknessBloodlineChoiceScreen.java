package de.jakob.lotm.gui.custom.darkness_bloodline;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.DarknessBloodlineChoicePacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class DarknessBloodlineChoiceScreen extends Screen {
    private static final int BUTTON_W = 110;
    private static final int BUTTON_H = 20;
    private static final int COLUMNS = 3;
    private final List<String> pathways;
    private String confirming;

    public DarknessBloodlineChoiceScreen(List<String> pathways) {
        super(Component.translatable("gui.lotmcraft.darkness_bloodline.title"));
        this.pathways = pathways;
    }

    @Override
    protected void init() {
        clearWidgets();
        int rows = (pathways.size() + COLUMNS - 1) / COLUMNS;
        int left = (width - COLUMNS * (BUTTON_W + 4)) / 2;
        int top = Math.max(40, (height - rows * (BUTTON_H + 4)) / 2);
        for (int i = 0; i < pathways.size(); i++) {
            String pathway = pathways.get(i);
            int color = BeyonderData.pathwayInfos.containsKey(pathway) ? BeyonderData.pathwayInfos.get(pathway).color() : 0xFFFFFF;
            Component label = pathway.equals(confirming)
                    ? Component.translatable("gui.lotmcraft.darkness_bloodline.confirm", Component.translatable("lotm.pathway." + pathway)).withColor(color)
                    : Component.translatable("lotm.pathway." + pathway).withColor(color);
            addRenderableWidget(Button.builder(label, b -> pick(pathway))
                    .bounds(left + (i % COLUMNS) * (BUTTON_W + 4), top + (i / COLUMNS) * (BUTTON_H + 4), BUTTON_W, BUTTON_H).build());
        }
    }

    private void pick(String pathway) {
        if (!pathway.equals(confirming)) {
            confirming = pathway;
            init();
            return;
        }
        PacketHandler.sendToServer(new DarknessBloodlineChoicePacket(pathway));
        onClose();
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int rows = (pathways.size() + COLUMNS - 1) / COLUMNS;
        int top = Math.max(40, (height - rows * (BUTTON_H + 4)) / 2);
        graphics.drawCenteredString(font, title, width / 2, top - 30, 0xFFD8C8FF);
        graphics.drawCenteredString(font, Component.translatable("gui.lotmcraft.darkness_bloodline.hint"), width / 2, top - 16, 0xFF9C94B8);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
