package de.jakob.lotm.gui.custom.characteristic_passing;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.CharacteristicPassingActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class MythicalRebirthScreen extends Screen {
    private final UUID giver;
    private final String giverName;
    private final String pathway;
    private final int sequence;

    public MythicalRebirthScreen(UUID giver, String giverName, String pathway, int sequence) {
        super(Component.translatable("lotmcraft.characteristic_passing.rebirth_title"));
        this.giver = giver;
        this.giverName = giverName;
        this.pathway = pathway;
        this.sequence = sequence;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 2 + 20;
        addRenderableWidget(Button.builder(Component.translatable("lotmcraft.characteristic_passing.rebirth_accept"), button -> {
            CompoundTag tag = new CompoundTag();
            tag.putString("kind", "rebirth");
            tag.putUUID("giver", giver);
            PacketHandler.sendToServer(new CharacteristicPassingActionPacket(tag));
            onClose();
        }).bounds(center - 154, top, 150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("lotmcraft.characteristic_passing.rebirth_decline"), button -> onClose())
                .bounds(center + 4, top, 150, 20).build());
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        int top = height / 2 - 50;
        graphics.drawCenteredString(font, title, center, top, MinigameDraw.GOLD);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.rebirth_text", giverName,
                Component.translatable("lotm.pathway." + pathway), sequence), center, top + 20, MinigameDraw.TEXT);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.rebirth_warning"), center, top + 36, MinigameDraw.DIM);
    }
}
