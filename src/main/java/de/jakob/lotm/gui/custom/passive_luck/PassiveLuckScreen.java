package de.jakob.lotm.gui.custom.passive_luck;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveLuckAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.SetPassiveLuckPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class PassiveLuckScreen extends Screen {
    private boolean dodge;
    private boolean disasters;
    private int fortune;
    private boolean luckOff;
    private int order;
    private final int sequence;

    public PassiveLuckScreen(boolean dodge, boolean disasters, int fortune, boolean luckOff, int order, int sequence) {
        super(Component.translatable("gui.lotmcraft.passive_luck"));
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
        int x = this.width / 2 - 100;
        int y = this.height / 2 - 78;

        addRenderableWidget(Button.builder(dodgeLabel(), button -> {
            dodge = !dodge;
            button.setMessage(dodgeLabel());
            send(SetPassiveLuckPacket.DODGE, dodge ? 1 : 0);
        }).bounds(x, y, 200, 20).build());
        y += 24;

        addRenderableWidget(Button.builder(disasterLabel(), button -> {
            disasters = !disasters;
            button.setMessage(disasterLabel());
            send(SetPassiveLuckPacket.DISASTERS, disasters ? 1 : 0);
        }).bounds(x, y, 200, 20).build());
        y += 24;

        addRenderableWidget(Button.builder(fortuneLabel(), button -> {
            fortune = nextFortune();
            button.setMessage(fortuneLabel());
            send(SetPassiveLuckPacket.FORTUNE, fortune);
        }).bounds(x, y, 200, 20).build());
        y += 24;

        addRenderableWidget(Button.builder(luckLabel(), button -> {
            luckOff = !luckOff;
            button.setMessage(luckLabel());
            send(SetPassiveLuckPacket.LUCK, luckOff ? 1 : 0);
        }).bounds(x, y, 200, 20).build());
        y += 24;

        addRenderableWidget(Button.builder(orderLabel(), button -> {
            order = (order + 1) % 3;
            button.setMessage(orderLabel());
            send(SetPassiveLuckPacket.ORDER, order);
        }).bounds(x, y, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 102, 0xFFC0F6FC);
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
