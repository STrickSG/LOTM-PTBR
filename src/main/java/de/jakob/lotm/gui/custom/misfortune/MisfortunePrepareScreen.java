package de.jakob.lotm.gui.custom.misfortune;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MisfortuneGiftingAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.MisfortuneGiftActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MisfortunePrepareScreen extends Screen {
    private int bits;
    private boolean together;
    private final int cap;

    public MisfortunePrepareScreen(int bits, boolean together, int cap) {
        super(Component.translatable("gui.lotmcraft.misfortune_gift.prepare"));
        this.bits = bits;
        this.together = together;
        this.cap = cap;
    }

    private void toggle(int index) {
        int bit = 1 << index;
        if ((bits & bit) != 0) bits &= ~bit;
        else if (Integer.bitCount(bits) < cap) bits |= bit;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        int left = width / 2 - 90;
        int top = height / 2 - 118;
        for (int i = 0; i <= MisfortuneGiftingAbility.EVENTS.length; i++) {
            final int index = i;
            int y = top + 18 + i * 18;
            addRenderableWidget(Button.builder(Component.literal((bits & (1 << i)) != 0 ? "✔" : "·"), b -> toggle(index))
                    .bounds(left, y, 16, 16)
                    .tooltip(Tooltip.create(Component.translatable("gui.lotmcraft.misfortune_gift.cap", Integer.bitCount(bits), cap)))
                    .build());
            addRenderableWidget(Button.builder(Component.translatable(MisfortuneGiftingAbility.nameKey(i)), b -> toggle(index))
                    .bounds(left + 18, y, 150, 16).build());
        }
        int y = top + 18 + (MisfortuneGiftingAbility.EVENTS.length + 1) * 18;
        addRenderableWidget(Button.builder(Component.translatable(together
                        ? "gui.lotmcraft.misfortune_gift.together"
                        : "gui.lotmcraft.misfortune_gift.separate"), b -> {
                    together = !together;
                    rebuildWidgets();
                }).bounds(left, y, 168, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.misfortune_gift.save"), b -> {
            PacketHandler.sendToServer(new MisfortuneGiftActionPacket(MisfortuneGiftActionPacket.SAVE, bits, together, 0));
            onClose();
        }).bounds(left, y + 20, 168, 16).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 130, 0xFFC0F6FC);
        graphics.drawCenteredString(font, Component.translatable("gui.lotmcraft.misfortune_gift.cap", Integer.bitCount(bits), cap), width / 2, height / 2 - 118, 0xFF9AD4DC);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
