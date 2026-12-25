package de.jakob.lotm.gui.custom.passive_luck;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveLuckAbility;
import de.jakob.lotm.gui.custom.fortune.FortuneButton;
import de.jakob.lotm.gui.custom.fortune.FortuneGui;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.SetPassiveLuckPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class PassiveLuckScreen extends Screen {
    private static final int PANEL_WIDTH = 240;
    private static final int PANEL_HEIGHT = 164;

    private boolean dodge;
    private boolean disasters;
    private int fortune;
    private boolean luckOff;
    private int order;
    private final int sequence;
    private final int dodges;
    private int panelX;
    private int panelY;

    public PassiveLuckScreen(boolean dodge, boolean disasters, int fortune, boolean luckOff, int order, int sequence, int dodges) {
        super(Component.translatable("gui.lotmcraft.passive_luck"));
        this.dodges = dodges;
        this.dodge = dodge;
        this.disasters = disasters;
        this.fortune = fortune;
        this.luckOff = luckOff;
        this.order = order;
        this.sequence = sequence;
    }

    @Override
    protected void init() {
        if (fortune >= 3 && fortune <= 7 && fortune < sequence) {
            fortune = PassiveLuckAbility.FORTUNE_AUTO;
            send(SetPassiveLuckPacket.FORTUNE, fortune);
        }
        panelX = this.width / 2 - PANEL_WIDTH / 2;
        panelY = this.height / 2 - PANEL_HEIGHT / 2;
        int x = panelX + 10;
        int y = panelY + 26;

        addRenderableWidget(new FortuneButton(x, y, 220, 20, dodgeLabel(), button -> {
            dodge = !dodge;
            button.setMessage(dodgeLabel());
            ((FortuneButton) button).accent(toggleAccent(dodge));
            send(SetPassiveLuckPacket.DODGE, dodge ? 1 : 0);
        }).accent(toggleAccent(dodge)));
        y += 24;

        addRenderableWidget(new FortuneButton(x, y, 220, 20, disasterLabel(), button -> {
            disasters = !disasters;
            button.setMessage(disasterLabel());
            ((FortuneButton) button).accent(toggleAccent(disasters));
            send(SetPassiveLuckPacket.DISASTERS, disasters ? 1 : 0);
        }).accent(toggleAccent(disasters)));
        y += 24;

        addRenderableWidget(new FortuneButton(x, y, 220, 20, fortuneLabel(), button -> {
            fortune = nextFortune();
            button.setMessage(fortuneLabel());
            ((FortuneButton) button).accent(fortuneAccent());
            send(SetPassiveLuckPacket.FORTUNE, fortune);
        }).accent(fortuneAccent()));
        y += 24;

        addRenderableWidget(new FortuneButton(x, y, 220, 20, luckLabel(), button -> {
            luckOff = !luckOff;
            button.setMessage(luckLabel());
            ((FortuneButton) button).accent(toggleAccent(!luckOff));
            send(SetPassiveLuckPacket.LUCK, luckOff ? 1 : 0);
        }).accent(toggleAccent(!luckOff)));
        y += 24;

        addRenderableWidget(new FortuneButton(x, y, 220, 20, orderLabel(), button -> {
            order = (order + 1) % 3;
            button.setMessage(orderLabel());
            send(SetPassiveLuckPacket.ORDER, order);
        }).accent(FortuneGui.GOLD));
    }

    private static int toggleAccent(boolean on) {
        return on ? FortuneGui.LUCK : FortuneGui.MISFORTUNE;
    }

    private int fortuneAccent() {
        if (fortune == PassiveLuckAbility.FORTUNE_OFF) return FortuneGui.MISFORTUNE;
        if (fortune == PassiveLuckAbility.FORTUNE_AUTO) return FortuneGui.LUCK;
        return FortuneGui.CYAN_DIM;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        FortuneGui.backdrop(graphics, width, height);
        FortuneGui.panel(graphics, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        FortuneGui.header(graphics, this.font, this.title, panelX, panelY + 9, PANEL_WIDTH);
        graphics.drawCenteredString(this.font, Component.translatable("ability.lotmcraft.passive_luck.dodges", dodges),
                panelX + PANEL_WIDTH / 2, panelY + 148, FortuneGui.GOLD);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void send(int field, int value) {
        PacketHandler.sendToServer(new SetPassiveLuckPacket(field, value));
    }

    private int[] fortuneChoices() {
        int count = 2;
        for (int pool = 7; pool >= 3; pool--) if (pool >= sequence) count++;
        int[] choices = new int[count];
        int index = 0;
        choices[index++] = PassiveLuckAbility.FORTUNE_AUTO;
        for (int pool = 7; pool >= 3; pool--) if (pool >= sequence) choices[index++] = pool;
        choices[index] = PassiveLuckAbility.FORTUNE_OFF;
        return choices;
    }

    private int nextFortune() {
        int[] choices = fortuneChoices();
        for (int i = 0; i < choices.length; i++) {
            if (choices[i] == fortune) return choices[(i + 1) % choices.length];
        }
        return PassiveLuckAbility.FORTUNE_AUTO;
    }

    private Component dodgeLabel() {
        return Component.translatable(dodge ? "ability.lotmcraft.passive_luck.dodge_on" : "ability.lotmcraft.passive_luck.dodge_off");
    }

    private Component disasterLabel() {
        return Component.translatable(disasters ? "ability.lotmcraft.passive_luck.disasters_on" : "ability.lotmcraft.passive_luck.disasters_off");
    }

    private Component fortuneLabel() {
        String label = fortune == PassiveLuckAbility.FORTUNE_AUTO ? "auto" : fortune == PassiveLuckAbility.FORTUNE_OFF ? "off" : Integer.toString(fortune);
        return Component.translatable("ability.lotmcraft.passive_luck.fortune_pick", label);
    }

    private Component luckLabel() {
        return Component.translatable(luckOff ? "ability.lotmcraft.passive_luck.luck_off" : "ability.lotmcraft.passive_luck.luck_on");
    }

    private Component orderLabel() {
        String key = order == 1 ? "ability.lotmcraft.passive_luck.order_weak" : order == 2 ? "ability.lotmcraft.passive_luck.order_oldest" : "ability.lotmcraft.passive_luck.order_strong";
        return Component.translatable(key);
    }
}
