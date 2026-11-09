package de.jakob.lotm.gui.custom.global_luck;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.GlobalLuckAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.GlobalLuckRatesPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GlobalLuckMenuScreen extends Screen {
    private int luckMult;
    private int misfortuneMult;
    private int baseGain;
    private int luckChance;
    private int misfortuneChance;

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
        int left = width / 2 - 160;
        int y = height / 2 - 50;
        chanceRow(left, y, true);
        chanceRow(left, y + 22, false);
        row(left, y + 44, true);
        row(left, y + 66, false);
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.global_luck.base", baseGain), b -> {
            baseGain = GlobalLuckAbility.nextBase(baseGain);
            PacketHandler.sendToServer(new GlobalLuckRatesPacket(0, 0, true, false, baseGain, true, luckChance, misfortuneChance));
            rebuildWidgets();
        }).bounds(left, y + 88, 320, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.global_luck.reset"), b -> {
            PacketHandler.sendToServer(new GlobalLuckRatesPacket(0, 0, true, true, 0, false, 0, 0));
            onClose();
        }).bounds(left, y + 110, 158, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.global_luck.save"), b -> {
            PacketHandler.sendToServer(new GlobalLuckRatesPacket(luckMult, misfortuneMult, true, false, baseGain, false, luckChance, misfortuneChance));
            onClose();
        }).bounds(left + 162, y + 110, 158, 16).build());
    }

    private void chanceRow(int left, int y, boolean fortune) {
        addRenderableWidget(Button.builder(Component.literal("-10"), b -> changeChance(fortune, -10)).bounds(left, y, 42, 16).build());
        addRenderableWidget(Button.builder(Component.literal("-"), b -> changeChance(fortune, -1)).bounds(left + 46, y, 20, 16).build());
        addRenderableWidget(Button.builder(Component.translatable(fortune
                ? "gui.lotmcraft.global_luck.luck_chance" : "gui.lotmcraft.global_luck.misfortune_chance",
                fortune ? luckChance : misfortuneChance), b -> {
        }).bounds(left + 70, y, 180, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> changeChance(fortune, 1)).bounds(left + 254, y, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+10"), b -> changeChance(fortune, 10)).bounds(left + 278, y, 42, 16).build());
    }

    private void changeChance(boolean fortune, int delta) {
        if (fortune) luckChance = Math.max(0, Math.min(100, luckChance + delta));
        else misfortuneChance = Math.max(0, Math.min(100, misfortuneChance + delta));
        rebuildWidgets();
    }

    private void row(int left, int y, boolean fortune) {
        addRenderableWidget(Button.builder(Component.literal("-1"), b -> change(fortune, -100)).bounds(left, y, 42, 16).build());
        addRenderableWidget(Button.builder(Component.literal("-"), b -> change(fortune, -10)).bounds(left + 46, y, 20, 16).build());
        addRenderableWidget(Button.builder(Component.translatable(fortune
                ? "gui.lotmcraft.global_luck.luck_mult" : "gui.lotmcraft.global_luck.misfortune_mult",
                GlobalLuckAbility.multiplierText(fortune ? luckMult : misfortuneMult)), b -> {
        }).bounds(left + 70, y, 180, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> change(fortune, 10)).bounds(left + 254, y, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+1"), b -> change(fortune, 100)).bounds(left + 278, y, 42, 16).build());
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 82, 0xFFC0F6FC);
        int left = width / 2 - 160;
        int y = height / 2 - 68;
        Component luckText = Component.translatable("gui.lotmcraft.global_luck.luck", Math.round(baseGain * (luckMult / 100f)));
        Component misfortuneText = Component.translatable("gui.lotmcraft.global_luck.misfortune", Math.round(baseGain * (misfortuneMult / 100f)));
        graphics.drawString(font, luckText, left, y, 0xFFC0F6FC, false);
        graphics.drawString(font, misfortuneText, left + 320 - font.width(misfortuneText), y, 0xFFC0F6FC, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
