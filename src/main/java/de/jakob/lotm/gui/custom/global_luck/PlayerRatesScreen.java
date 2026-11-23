package de.jakob.lotm.gui.custom.global_luck;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.GlobalLuckAbility;
import de.jakob.lotm.gui.custom.fortune.FortuneButton;
import de.jakob.lotm.gui.custom.fortune.FortuneGui;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenPlayerRatesPacket;
import de.jakob.lotm.network.packets.toServer.PlayerRatesPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.UUID;

public class PlayerRatesScreen extends Screen {
    private static final int PANEL_WIDTH = 340;
    private static final int PANEL_HEIGHT = 202;
    private static final int EMPTY_HEIGHT = 28;

    private final UUID[] ids;
    private final String[] names;
    private final int[] luckChance;
    private final int[] misfortuneChance;
    private final int[] luckMult;
    private final int[] misfortuneMult;
    private final int[] luckBase;
    private final int[] misfortuneBase;
    private int index;
    private int panelX;
    private int panelY;

    public PlayerRatesScreen(OpenPlayerRatesPacket packet) {
        super(Component.translatable("gui.lotmcraft.global_luck.players"));
        this.ids = packet.ids();
        this.names = packet.names();
        this.luckChance = packet.luckChance();
        this.misfortuneChance = packet.misfortuneChance();
        this.luckMult = packet.luckMult();
        this.misfortuneMult = packet.misfortuneMult();
        this.luckBase = packet.luckBase();
        this.misfortuneBase = packet.misfortuneBase();
    }

    private int panelHeight() {
        return ids.length == 0 ? EMPTY_HEIGHT : PANEL_HEIGHT;
    }

    @Override
    protected void init() {
        panelX = width / 2 - PANEL_WIDTH / 2;
        panelY = height / 2 - panelHeight() / 2;
        int left = panelX + 10;
        int y = panelY;
        if (ids.length == 0) return;
        addRenderableWidget(new FortuneButton(left, y + 24, 22, 18, Component.literal("<"), b -> {
            index = (index - 1 + ids.length) % ids.length;
            rebuildWidgets();
        }).accent(FortuneGui.GOLD));
        addRenderableWidget(FortuneButton.display(left + 25, y + 24, 270, 18, Component.literal(names[index])).accent(FortuneGui.GOLD));
        addRenderableWidget(new FortuneButton(left + 298, y + 24, 22, 18, Component.literal(">"), b -> {
            index = (index + 1) % ids.length;
            rebuildWidgets();
        }).accent(FortuneGui.GOLD));
        chanceRow(left, y + 75, true);
        chanceRow(left, y + 95, false);
        multRow(left, y + 123, true);
        multRow(left, y + 143, false);
        addRenderableWidget(new FortuneButton(left, y + 172, 158, 20, Component.translatable("gui.lotmcraft.global_luck.reset"), b -> {
            PacketHandler.sendToServer(new PlayerRatesPacket(ids[index], names[index], 0, 0, 100, 100, true));
            onClose();
        }).accent(FortuneGui.MISFORTUNE));
        addRenderableWidget(new FortuneButton(left + 162, y + 172, 158, 20, Component.translatable("gui.lotmcraft.global_luck.save"), b -> {
            PacketHandler.sendToServer(new PlayerRatesPacket(ids[index], names[index], luckChance[index], misfortuneChance[index], luckMult[index], misfortuneMult[index], false));
            onClose();
        }).accent(FortuneGui.GOLD).selected(true));
    }

    private void chanceRow(int left, int y, boolean fortune) {
        int accent = fortune ? FortuneGui.LUCK : FortuneGui.MISFORTUNE;
        int value = fortune ? luckChance[index] : misfortuneChance[index];
        addRenderableWidget(new FortuneButton(left, y, 36, 18, Component.literal("-10"), b -> changeChance(fortune, -10)).accent(accent));
        addRenderableWidget(new FortuneButton(left + 39, y, 22, 18, Component.literal("-"), b -> changeChance(fortune, -1)).accent(accent));
        addRenderableWidget(FortuneButton.display(left + 64, y, 192, 18, Component.translatable(fortune
                ? "gui.lotmcraft.global_luck.luck_chance" : "gui.lotmcraft.global_luck.misfortune_chance",
                value)).accent(accent).progress(value / 100f));
        addRenderableWidget(new FortuneButton(left + 259, y, 22, 18, Component.literal("+"), b -> changeChance(fortune, 1)).accent(accent));
        addRenderableWidget(new FortuneButton(left + 284, y, 36, 18, Component.literal("+10"), b -> changeChance(fortune, 10)).accent(accent));
    }

    private void multRow(int left, int y, boolean fortune) {
        int accent = fortune ? FortuneGui.LUCK : FortuneGui.MISFORTUNE;
        int value = fortune ? luckMult[index] : misfortuneMult[index];
        addRenderableWidget(new FortuneButton(left, y, 36, 18, Component.literal("-1"), b -> changeMult(fortune, -100)).accent(accent));
        addRenderableWidget(new FortuneButton(left + 39, y, 22, 18, Component.literal("-"), b -> changeMult(fortune, -10)).accent(accent));
        addRenderableWidget(FortuneButton.display(left + 64, y, 192, 18, Component.translatable(fortune
                ? "gui.lotmcraft.global_luck.luck_mult" : "gui.lotmcraft.global_luck.misfortune_mult",
                GlobalLuckAbility.multiplierText(value))).accent(accent).progress(value / (float) GlobalLuckAbility.MAX_RATE));
        addRenderableWidget(new FortuneButton(left + 259, y, 22, 18, Component.literal("+"), b -> changeMult(fortune, 10)).accent(accent));
        addRenderableWidget(new FortuneButton(left + 284, y, 36, 18, Component.literal("+1"), b -> changeMult(fortune, 100)).accent(accent));
    }

    private void changeChance(boolean fortune, int delta) {
        if (fortune) luckChance[index] = Math.max(0, Math.min(100, luckChance[index] + delta));
        else misfortuneChance[index] = Math.max(0, Math.min(100, misfortuneChance[index] + delta));
        rebuildWidgets();
    }

    private void changeMult(boolean fortune, int delta) {
        if (fortune) luckMult[index] = Math.max(0, Math.min(GlobalLuckAbility.MAX_RATE, luckMult[index] + delta));
        else misfortuneMult[index] = Math.max(0, Math.min(GlobalLuckAbility.MAX_RATE, misfortuneMult[index] + delta));
        rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        FortuneGui.backdrop(graphics, width, height);
        FortuneGui.panel(graphics, panelX, panelY, PANEL_WIDTH, panelHeight());
        if (ids.length == 0) return;
        FortuneGui.divider(graphics, panelX + 10, panelY + 68, 320);
        FortuneGui.divider(graphics, panelX + 10, panelY + 117, 320);
        FortuneGui.divider(graphics, panelX + 10, panelY + 166, 320);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        FortuneGui.header(graphics, font, title, panelX, panelY + 9, PANEL_WIDTH);
        if (ids.length == 0) return;
        int left = panelX + 10;
        String counter = (index + 1) + "/" + ids.length;
        graphics.drawString(font, counter, left + 291 - font.width(counter), panelY + 29, FortuneGui.TEXT_DIM, false);
        int y = panelY + 46;
        FortuneGui.stat(graphics, font, Component.translatable("gui.lotmcraft.global_luck.luck", GlobalLuckAbility.scaledAmount(luckBase[index], luckMult[index])), left, y, 158, 18, FortuneGui.LUCK);
        FortuneGui.stat(graphics, font, Component.translatable("gui.lotmcraft.global_luck.misfortune", GlobalLuckAbility.scaledAmount(misfortuneBase[index], misfortuneMult[index])), left + 162, y, 158, 18, FortuneGui.MISFORTUNE);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
