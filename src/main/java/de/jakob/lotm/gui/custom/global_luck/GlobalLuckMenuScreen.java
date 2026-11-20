package de.jakob.lotm.gui.custom.global_luck;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.GlobalLuckAbility;
import de.jakob.lotm.gui.custom.fortune.FortuneButton;
import de.jakob.lotm.gui.custom.fortune.FortuneGui;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.GlobalLuckRatesPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GlobalLuckMenuScreen extends Screen {
    private static final int PANEL_WIDTH = 340;
    private static final int PANEL_HEIGHT = 206;

    private int luckMult;
    private int misfortuneMult;
    private int baseGain;
    private int luckChance;
    private int misfortuneChance;
    private int panelX;
    private int panelY;

    public GlobalLuckMenuScreen(int luckMult, int misfortuneMult, int baseGain, int luckChance, int misfortuneChance) {
        super(Component.translatable("gui.lotmcraft.global_luck.world"));
        this.luckMult = luckMult;
        this.misfortuneMult = misfortuneMult;
        this.baseGain = baseGain;
        this.luckChance = luckChance;
        this.misfortuneChance = misfortuneChance;
    }

    @Override
    protected void init() {
        panelX = width / 2 - PANEL_WIDTH / 2;
        panelY = height / 2 - PANEL_HEIGHT / 2;
        int left = panelX + 10;
        int y = panelY;
        chanceRow(left, y + 54, true);
        chanceRow(left, y + 74, false);
        row(left, y + 102, true);
        row(left, y + 122, false);
        addRenderableWidget(new FortuneButton(left, y + 150, 320, 18, Component.translatable("gui.lotmcraft.global_luck.base", baseGain), b -> {
            baseGain = GlobalLuckAbility.nextBase(baseGain);
            PacketHandler.sendToServer(new GlobalLuckRatesPacket(0, 0, true, false, baseGain, true, luckChance, misfortuneChance));
            rebuildWidgets();
        }).accent(FortuneGui.CYAN_DIM));
        addRenderableWidget(new FortuneButton(left, y + 176, 158, 20, Component.translatable("gui.lotmcraft.global_luck.reset"), b -> {
            PacketHandler.sendToServer(new GlobalLuckRatesPacket(0, 0, true, true, 0, false, 0, 0));
            onClose();
        }).accent(FortuneGui.MISFORTUNE));
        addRenderableWidget(new FortuneButton(left + 162, y + 176, 158, 20, Component.translatable("gui.lotmcraft.global_luck.save"), b -> {
            PacketHandler.sendToServer(new GlobalLuckRatesPacket(luckMult, misfortuneMult, true, false, baseGain, false, luckChance, misfortuneChance));
            onClose();
        }).accent(FortuneGui.GOLD).selected(true));
    }

    private void chanceRow(int left, int y, boolean fortune) {
        int accent = fortune ? FortuneGui.LUCK : FortuneGui.MISFORTUNE;
        int value = fortune ? luckChance : misfortuneChance;
        addRenderableWidget(new FortuneButton(left, y, 36, 18, Component.literal("-10"), b -> changeChance(fortune, -10)).accent(accent));
        addRenderableWidget(new FortuneButton(left + 39, y, 22, 18, Component.literal("-"), b -> changeChance(fortune, -1)).accent(accent));
        addRenderableWidget(FortuneButton.display(left + 64, y, 192, 18, Component.translatable(fortune
                ? "gui.lotmcraft.global_luck.luck_chance" : "gui.lotmcraft.global_luck.misfortune_chance",
                value)).accent(accent).progress(value / 100f));
        addRenderableWidget(new FortuneButton(left + 259, y, 22, 18, Component.literal("+"), b -> changeChance(fortune, 1)).accent(accent));
        addRenderableWidget(new FortuneButton(left + 284, y, 36, 18, Component.literal("+10"), b -> changeChance(fortune, 10)).accent(accent));
    }

    private void changeChance(boolean fortune, int delta) {
        if (fortune) luckChance = Math.max(0, Math.min(100, luckChance + delta));
        else misfortuneChance = Math.max(0, Math.min(100, misfortuneChance + delta));
        rebuildWidgets();
    }

    private void row(int left, int y, boolean fortune) {
        int accent = fortune ? FortuneGui.LUCK : FortuneGui.MISFORTUNE;
        int value = fortune ? luckMult : misfortuneMult;
        addRenderableWidget(new FortuneButton(left, y, 36, 18, Component.literal("-1"), b -> change(fortune, -100)).accent(accent));
        addRenderableWidget(new FortuneButton(left + 39, y, 22, 18, Component.literal("-"), b -> change(fortune, -10)).accent(accent));
        addRenderableWidget(FortuneButton.display(left + 64, y, 192, 18, Component.translatable(fortune
                ? "gui.lotmcraft.global_luck.luck_mult" : "gui.lotmcraft.global_luck.misfortune_mult",
                GlobalLuckAbility.multiplierText(value))).accent(accent).progress(value / (float) GlobalLuckAbility.MAX_RATE));
        addRenderableWidget(new FortuneButton(left + 259, y, 22, 18, Component.literal("+"), b -> change(fortune, 10)).accent(accent));
        addRenderableWidget(new FortuneButton(left + 284, y, 36, 18, Component.literal("+1"), b -> change(fortune, 100)).accent(accent));
    }

    private void change(boolean fortune, int delta) {
        if (fortune) luckMult = clamp(luckMult + delta);
        else misfortuneMult = clamp(misfortuneMult + delta);
        rebuildWidgets();
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(GlobalLuckAbility.MAX_RATE, value));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        FortuneGui.backdrop(graphics, width, height);
        FortuneGui.panel(graphics, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT);
        FortuneGui.divider(graphics, panelX + 10, panelY + 47, 320);
        FortuneGui.divider(graphics, panelX + 10, panelY + 96, 320);
        FortuneGui.divider(graphics, panelX + 10, panelY + 144, 320);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        FortuneGui.header(graphics, font, title, panelX, panelY + 9, PANEL_WIDTH);
        int left = panelX + 10;
        int y = panelY + 23;
        Component luckText = Component.translatable("gui.lotmcraft.global_luck.luck", Math.round(baseGain * (luckMult / 100f)));
        Component misfortuneText = Component.translatable("gui.lotmcraft.global_luck.misfortune", Math.round(baseGain * (misfortuneMult / 100f)));
        FortuneGui.stat(graphics, font, luckText, left, y, 158, 18, FortuneGui.LUCK);
        FortuneGui.stat(graphics, font, misfortuneText, left + 162, y, 158, 18, FortuneGui.MISFORTUNE);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
