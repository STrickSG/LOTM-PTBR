package de.jakob.lotm.gui.custom.misfortune;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.MisfortuneGiftingAbility;
import de.jakob.lotm.gui.custom.fortune.FortuneButton;
import de.jakob.lotm.gui.custom.fortune.FortuneGui;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.MisfortuneGiftActionPacket;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MisfortunePrepareScreen extends Screen {
    private static final int PANEL_WIDTH = 368;
    private static final int INNER = 348;
    private static final int COLUMN = 172;
    private static final int ROW = 18;
    private static final int ROWS_TOP = 59;

    private int bits;
    private boolean together;
    private int line;
    private final int cap;
    private final int[] gifts;
    private final int[] choices;
    private boolean luckPage;
    private int panelX;
    private int panelY;
    private int panelHeight;
    private int rows;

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
        int count = luckPage ? MisfortuneGiftingAbility.LUCK_EVENTS.length : MisfortuneGiftingAbility.GIFT_BASE.length;
        rows = (count + 1) / 2;
        panelHeight = ROWS_TOP + rows * ROW + 8 + 18 + 10;
        panelX = width / 2 - PANEL_WIDTH / 2;
        panelY = height / 2 - panelHeight / 2;
        int left = panelX + 10;
        tabs(left, panelY + 22);
        if (luckPage) luckPage(left, panelY + ROWS_TOP);
        else giftPage(left, panelY + ROWS_TOP);
        footer(left, panelY + ROWS_TOP + rows * ROW + 8);
    }

    private void tabs(int left, int y) {
        addRenderableWidget(new FortuneButton(left, y, COLUMN, 16, Component.translatable("gui.lotmcraft.misfortune_gift.gifts"), b -> {
            luckPage = false;
            rebuildWidgets();
        }).accent(FortuneGui.GOLD).selected(!luckPage));
        addRenderableWidget(new FortuneButton(left + INNER - COLUMN, y, COLUMN, 16, Component.translatable("gui.lotmcraft.misfortune_gift.luck"), b -> {
            luckPage = true;
            rebuildWidgets();
        }).accent(FortuneGui.GOLD).selected(luckPage));
    }

    private void entry(int x, int y, int index, Component name, int value, Runnable cycle) {
        boolean on = (bits & (1 << index)) != 0;
        int accent = on ? FortuneGui.CYAN : FortuneGui.CYAN_DIM;
        addRenderableWidget(new FortuneButton(x, y, 16, 16, Component.literal(on ? "✔" : ""), b -> toggle(index))
                .accent(accent).selected(on)
                .tooltip(Component.translatable("gui.lotmcraft.misfortune_gift.cap", Integer.bitCount(bits), cap)));
        addRenderableWidget(new FortuneButton(x + 18, y, 108, 16, name, b -> toggle(index))
                .accent(accent).selected(on).alignLeft().fullTextTooltip());
        addRenderableWidget(new FortuneButton(x + 128, y, 44, 16, Component.literal(Integer.toString(value)), b -> cycle.run())
                .accent(FortuneGui.MISFORTUNE));
    }

    private void giftPage(int left, int top) {
        for (int i = 0; i < MisfortuneGiftingAbility.GIFT_BASE.length; i++) {
            final int index = i;
            int x = left + (i < rows ? 0 : INNER - COLUMN);
            int y = top + (i % rows) * ROW;
            entry(x, y, i, Component.translatable(MisfortuneGiftingAbility.nameKey(i)), gifts[index], () -> {
                gifts[index] = MisfortuneGiftingAbility.nextChoice(MisfortuneGiftingAbility.GIFT_BASE[index], sequence(), gifts[index]);
                rebuildWidgets();
            });
        }
    }

    private void luckPage(int left, int top) {
        for (int i = 0; i < MisfortuneGiftingAbility.LUCK_EVENTS.length; i++) {
            final int event = i;
            final int index = MisfortuneGiftingAbility.EVENTS.length + 1 + i;
            int x = left + (i < rows ? 0 : INNER - COLUMN);
            int y = top + (i % rows) * ROW;
            entry(x, y, index, Component.translatable(MisfortuneGiftingAbility.nameKey(index)), choices[event], () -> {
                choices[event] = MisfortuneGiftingAbility.nextChoice(MisfortuneGiftingAbility.LUCK_BASE[event], sequence(), choices[event]);
                rebuildWidgets();
            });
        }
    }

    private void footer(int left, int y) {
        int third = (INNER - 8) / 3;
        addRenderableWidget(new FortuneButton(left, y, third, 18, Component.translatable(together
                ? "gui.lotmcraft.misfortune_gift.together"
                : "gui.lotmcraft.misfortune_gift.separate"), b -> {
            together = !together;
            rebuildWidgets();
        }).accent(FortuneGui.CYAN_DIM).fullTextTooltip());
        int highest = MisfortuneGiftingAbility.togetherCeiling(bits, MisfortuneGiftingAbility.joinLines(gifts, choices));
        line = Math.min(line, highest);
        addRenderableWidget(new FortuneButton(left + third + 4, y, third, 18, Component.translatable("gui.lotmcraft.misfortune_gift.line", line), b -> {
            line = MisfortuneGiftingAbility.nextShared(line, highest);
            rebuildWidgets();
        }).accent(FortuneGui.MISFORTUNE).fullTextTooltip());
        addRenderableWidget(new FortuneButton(left + INNER - third, y, third, 18, Component.translatable("gui.lotmcraft.misfortune_gift.save"), b -> {
            PacketHandler.sendToServer(new MisfortuneGiftActionPacket(
                    MisfortuneGiftActionPacket.SAVE, bits, together, 0, line, MisfortuneGiftingAbility.joinLines(gifts, choices)));
            onClose();
        }).accent(FortuneGui.GOLD).selected(true));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        FortuneGui.backdrop(graphics, width, height);
        FortuneGui.panel(graphics, panelX, panelY, PANEL_WIDTH, panelHeight);
        FortuneGui.divider(graphics, panelX + 10, panelY + ROWS_TOP - 5, INNER);
        FortuneGui.divider(graphics, panelX + 10, panelY + ROWS_TOP + rows * ROW + 3, INNER);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        FortuneGui.header(graphics, font, title, panelX, panelY + 9, PANEL_WIDTH);
        int used = Integer.bitCount(bits);
        int left = panelX + 10;
        int y = panelY + 42;
        Component counter = Component.translatable("gui.lotmcraft.misfortune_gift.cap", used, cap);
        graphics.drawString(font, counter, left, y, used >= cap ? FortuneGui.GOLD : FortuneGui.CYAN, true);
        int barX = left + font.width(counter) + 8;
        FortuneGui.bar(graphics, barX, y + 3, left + INNER - barX, 3, cap > 0 ? used / (float) cap : 0f, used >= cap ? FortuneGui.GOLD : FortuneGui.CYAN_DIM);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
