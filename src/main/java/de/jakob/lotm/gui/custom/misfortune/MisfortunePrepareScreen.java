package de.jakob.lotm.gui.custom.misfortune;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MisfortuneGiftingAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.MisfortuneGiftActionPacket;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MisfortunePrepareScreen extends Screen {
    private int bits;
    private boolean together;
    private int line;
    private final int cap;
    private final int[] gifts;
    private final int[] choices;
    private boolean luckPage;

    public MisfortunePrepareScreen(int bits, boolean together, int cap, int line, int[] lines) {
        super(Component.translatable("gui.lotmcraft.misfortune_gift.prepare"));
        this.bits = bits;
        this.together = together;
        this.cap = cap;
        this.line = line;
        int giftCount = MisfortuneGiftingAbility.GIFT_BASE.length;
        this.gifts = new int[giftCount];
        this.choices = new int[MisfortuneGiftingAbility.LUCK_EVENTS.length];
        for (int i = 0; i < gifts.length; i++) {
            gifts[i] = lines != null && i < lines.length ? lines[i] : MisfortuneGiftingAbility.GIFT_BASE[i];
        }
        for (int i = 0; i < choices.length; i++) {
            int source = giftCount + i;
            choices[i] = lines != null && source < lines.length ? lines[source] : MisfortuneGiftingAbility.LUCK_BASE[i];
        }
    }

    private int sequence() {
        return minecraft != null && minecraft.player != null
                ? ClientBeyonderCache.getSequence(minecraft.player.getUUID())
                : 4;
    }

    private void toggle(int index) {
        int bit = 1 << index;
        if ((bits & bit) != 0) bits &= ~bit;
        else if (Integer.bitCount(bits) < cap) bits |= bit;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        int left = width / 2 - 170;
        int top = height / 2 - 90;
        if (luckPage) luckPage(left, top);
        else giftPage(width / 2 - 100, height / 2 - 100);
    }

    private void giftPage(int left, int top) {
        for (int i = 0; i < MisfortuneGiftingAbility.GIFT_BASE.length; i++) {
            final int index = i;
            int y = top + i * 18;
            addRenderableWidget(Button.builder(Component.literal((bits & (1 << i)) != 0 ? "✔" : "·"), b -> toggle(index))
                    .bounds(left, y, 16, 16)
                    .tooltip(Tooltip.create(Component.translatable("gui.lotmcraft.misfortune_gift.cap", Integer.bitCount(bits), cap)))
                    .build());
            addRenderableWidget(Button.builder(Component.translatable(MisfortuneGiftingAbility.nameKey(i)), b -> toggle(index))
                    .bounds(left + 18, y, 120, 16).build());
            addRenderableWidget(Button.builder(Component.literal(Integer.toString(gifts[index])), b -> {
                gifts[index] = MisfortuneGiftingAbility.nextChoice(MisfortuneGiftingAbility.GIFT_BASE[index], sequence(), gifts[index]);
                rebuildWidgets();
            }).bounds(left + 140, y, 48, 16).build());
        }
        footer(left, top + MisfortuneGiftingAbility.GIFT_BASE.length * 18 + 6, 188);
    }

    private void luckPage(int left, int top) {
        for (int i = 0; i < MisfortuneGiftingAbility.LUCK_EVENTS.length; i++) {
            final int event = i;
            final int index = MisfortuneGiftingAbility.EVENTS.length + 1 + i;
            int column = i < 7 ? 0 : 1;
            int row = i % 7;
            int x = left + column * 180;
            int y = top + row * 18;
            addRenderableWidget(Button.builder(Component.literal((bits & (1 << index)) != 0 ? "✔" : "·"), b -> toggle(index))
                    .bounds(x, y, 16, 16).build());
            addRenderableWidget(Button.builder(Component.translatable(MisfortuneGiftingAbility.nameKey(index)), b -> toggle(index))
                    .bounds(x + 18, y, 100, 16).build());
            addRenderableWidget(Button.builder(Component.literal(Integer.toString(choices[event])), b -> {
                choices[event] = MisfortuneGiftingAbility.nextChoice(MisfortuneGiftingAbility.LUCK_BASE[event], sequence(), choices[event]);
                rebuildWidgets();
            }).bounds(x + 120, y, 48, 16).build());
        }
        footer(left, top + 7 * 18 + 6, 348);
    }

    private void footer(int left, int y, int width) {
        addRenderableWidget(Button.builder(Component.translatable(together
                        ? "gui.lotmcraft.misfortune_gift.together"
                        : "gui.lotmcraft.misfortune_gift.separate"), b -> {
                    together = !together;
                    rebuildWidgets();
                }).bounds(left, y, width, 16).build());
        int next = y + 18;
        addRenderableWidget(Button.builder(Component.translatable(luckPage
                        ? "gui.lotmcraft.misfortune_gift.gifts"
                        : "gui.lotmcraft.misfortune_gift.luck"), b -> {
                    luckPage = !luckPage;
                    rebuildWidgets();
                }).bounds(left, next, width / 2 - 2, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.misfortune_gift.line", line), b -> {
            line = MisfortuneGiftingAbility.nextShared(line);
            rebuildWidgets();
        }).bounds(left + width / 2 + 2, next, width / 2 - 2, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.misfortune_gift.save"), b -> {
            PacketHandler.sendToServer(new MisfortuneGiftActionPacket(
                    MisfortuneGiftActionPacket.SAVE, bits, together, 0, line, MisfortuneGiftingAbility.joinLines(gifts, choices)));
            onClose();
        }).bounds(left, next + 18, width, 16).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 128, 0xFFC0F6FC);
        graphics.drawCenteredString(font, Component.translatable("gui.lotmcraft.misfortune_gift.cap", Integer.bitCount(bits), cap), width / 2, height / 2 - 116, 0xFF9AD4DC);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
