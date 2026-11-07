package de.jakob.lotm.gui.custom.global_luck;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.GlobalLuckAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenPlayerRatesPacket;
import de.jakob.lotm.network.packets.toServer.PlayerRatesPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.UUID;

public class PlayerRatesScreen extends Screen {
    private final UUID[] ids;
    private final String[] names;
    private final int[] luckChance;
    private final int[] misfortuneChance;
    private final int[] luckMult;
    private final int[] misfortuneMult;
    private final int[] luckBase;
    private final int[] misfortuneBase;
    private int index;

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

    @Override
    protected void init() {
        int left = width / 2 - 160;
        int y = height / 2 - 50;
        if (ids.length == 0) return;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            index = (index - 1 + ids.length) % ids.length;
            rebuildWidgets();
        }).bounds(left, y, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal(names[index]), b -> {
        }).bounds(left + 24, y, 272, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            index = (index + 1) % ids.length;
            rebuildWidgets();
        }).bounds(left + 300, y, 20, 16).build());
        chanceRow(left, y + 22, true);
        chanceRow(left, y + 44, false);
        multRow(left, y + 66, true);
        multRow(left, y + 88, false);
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.global_luck.reset"), b -> {
            PacketHandler.sendToServer(new PlayerRatesPacket(ids[index], names[index], 0, 0, 100, 100, true));
            onClose();
        }).bounds(left, y + 114, 158, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.global_luck.save"), b -> {
            PacketHandler.sendToServer(new PlayerRatesPacket(ids[index], names[index], luckChance[index], misfortuneChance[index], luckMult[index], misfortuneMult[index], false));
            onClose();
        }).bounds(left + 162, y + 114, 158, 16).build());
    }

    private void chanceRow(int left, int y, boolean fortune) {
        addRenderableWidget(Button.builder(Component.literal("-10"), b -> changeChance(fortune, -10)).bounds(left, y, 42, 16).build());
        addRenderableWidget(Button.builder(Component.literal("-"), b -> changeChance(fortune, -1)).bounds(left + 46, y, 20, 16).build());
        addRenderableWidget(Button.builder(Component.translatable(fortune
                ? "gui.lotmcraft.global_luck.luck_chance" : "gui.lotmcraft.global_luck.misfortune_chance",
                fortune ? luckChance[index] : misfortuneChance[index]), b -> {
        }).bounds(left + 70, y, 180, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> changeChance(fortune, 1)).bounds(left + 254, y, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+10"), b -> changeChance(fortune, 10)).bounds(left + 278, y, 42, 16).build());
    }

    private void multRow(int left, int y, boolean fortune) {
        addRenderableWidget(Button.builder(Component.literal("-1"), b -> changeMult(fortune, -100)).bounds(left, y, 42, 16).build());
        addRenderableWidget(Button.builder(Component.literal("-"), b -> changeMult(fortune, -10)).bounds(left + 46, y, 20, 16).build());
        addRenderableWidget(Button.builder(Component.translatable(fortune
                ? "gui.lotmcraft.global_luck.luck_mult" : "gui.lotmcraft.global_luck.misfortune_mult",
                GlobalLuckAbility.multiplierText(fortune ? luckMult[index] : misfortuneMult[index])), b -> {
        }).bounds(left + 70, y, 180, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> changeMult(fortune, 10)).bounds(left + 254, y, 20, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+1"), b -> changeMult(fortune, 100)).bounds(left + 278, y, 42, 16).build());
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 78, 0xFFC0F6FC);
        if (ids.length == 0) return;
        int y = height / 2 - 64;
        graphics.drawString(font, Component.translatable("gui.lotmcraft.global_luck.luck", GlobalLuckAbility.scaledAmount(luckBase[index], luckMult[index])), width / 2 - 150, y, 0xFFC0F6FC, false);
        graphics.drawString(font, Component.translatable("gui.lotmcraft.global_luck.misfortune", GlobalLuckAbility.scaledAmount(misfortuneBase[index], misfortuneMult[index])), width / 2 + 10, y, 0xFFC0F6FC, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
