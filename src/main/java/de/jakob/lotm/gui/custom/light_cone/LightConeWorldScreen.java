package de.jakob.lotm.gui.custom.light_cone;

import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.LightConeWorldAbility;
import de.jakob.lotm.gui.custom.fortune.FortuneButton;
import de.jakob.lotm.gui.custom.fortune.FortuneGui;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenLightConeWorldPacket;
import de.jakob.lotm.network.packets.toServer.LightConeWorldSettingsPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

public class LightConeWorldScreen extends Screen {
    private static final int PANEL_WIDTH = 340;
    private static final int PANEL_HEIGHT = 196;
    private static final int INNER = 320;

    private int face;
    private final int[] enemy;
    private final int[] ally;
    private final boolean active;
    private final int activeSeconds;
    private final int lockSeconds;
    private int panelX;
    private int panelY;

    public LightConeWorldScreen(OpenLightConeWorldPacket packet) {
        super(Component.translatable("gui.lotmcraft.light_cone_world"));
        this.face = packet.face();
        this.enemy = copy(packet.enemy());
        this.ally = copy(packet.ally());
        this.active = packet.active();
        this.activeSeconds = packet.activeSeconds();
        this.lockSeconds = packet.lockSeconds();
    }

    private static int[] copy(int[] source) {
        int[] out = new int[LightConeWorldAbility.FACES];
        for (int i = 0; i < out.length; i++) out[i] = source != null && i < source.length ? source[i] : 1;
        return out;
    }

    private static int accent(int face) {
        if (face <= 2) return FortuneGui.MISFORTUNE;
        if (face == 3) return FortuneGui.CYAN_DIM;
        return FortuneGui.LUCK;
    }

    @Override
    protected void init() {
        panelX = width / 2 - PANEL_WIDTH / 2;
        panelY = height / 2 - PANEL_HEIGHT / 2;
        int left = panelX + 10;
        int y = panelY + 54;
        addRenderableWidget(new FortuneButton(left, y, 74, 18, Component.translatable("gui.lotmcraft.light_cone_world.random"), b -> {
            face = LightConeWorldAbility.RANDOM_FACE;
            rebuildWidgets();
        }).accent(FortuneGui.GOLD).selected(face == LightConeWorldAbility.RANDOM_FACE));
        for (int i = 1; i <= LightConeWorldAbility.FACES; i++) {
            final int value = i;
            addRenderableWidget(new FortuneButton(left + 77 + (i - 1) * 41, y, 38, 18, Component.literal(Integer.toString(i)), b -> {
                face = value;
                rebuildWidgets();
            }).accent(accent(i)).selected(face == i));
        }
        weightRow(left, panelY + 96, enemy);
        weightRow(left, panelY + 134, ally);
        addRenderableWidget(new FortuneButton(left, panelY + 166, 158, 20, Component.translatable("gui.lotmcraft.light_cone_world.reset"), b -> {
            Arrays.fill(enemy, 1);
            Arrays.fill(ally, 1);
            rebuildWidgets();
        }).accent(FortuneGui.CYAN_DIM));
        addRenderableWidget(new FortuneButton(left + 162, panelY + 166, 158, 20, Component.translatable("gui.lotmcraft.light_cone_world.save"), b -> {
            PacketHandler.sendToServer(new LightConeWorldSettingsPacket(face, enemy, ally));
            onClose();
        }).accent(FortuneGui.GOLD).selected(true));
    }

    private void weightRow(int left, int y, int[] weights) {
        int total = 0;
        for (int weight : weights) total += weight;
        for (int i = 0; i < LightConeWorldAbility.FACES; i++) {
            final int index = i;
            int chance = total > 0 ? Math.round(weights[i] * 100f / total) : 0;
            addRenderableWidget(new FortuneButton(left + i * 54, y, 50, 20, Component.translatable("gui.lotmcraft.light_cone_world.face_chance", i + 1, chance), b -> {
                int step = hasShiftDown() ? -1 : 1;
                int next = weights[index] + step;
                if (next > LightConeWorldAbility.MAX_WEIGHT) next = 0;
                if (next < 0) next = LightConeWorldAbility.MAX_WEIGHT;
                weights[index] = next;
                rebuildWidgets();
            }).accent(accent(i + 1)).progress(weights[i] / (float) LightConeWorldAbility.MAX_WEIGHT)
                    .tooltip(Component.translatable("gui.lotmcraft.light_cone_world.weight_hint", weights[i], LightConeWorldAbility.MAX_WEIGHT)));
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        FortuneGui.backdrop(graphics, width, height);
        FortuneGui.panel(graphics, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT);
        FortuneGui.divider(graphics, panelX + 10, panelY + 36, INNER);
        FortuneGui.divider(graphics, panelX + 10, panelY + 79, INNER);
        FortuneGui.divider(graphics, panelX + 10, panelY + 160, INNER);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        FortuneGui.header(graphics, font, title, panelX, panelY + 9, PANEL_WIDTH);
        int left = panelX + 10;
        Component status;
        int color;
        if (active) {
            status = Component.translatable("gui.lotmcraft.light_cone_world.status_active", activeSeconds);
            color = FortuneGui.GOLD;
        } else if (lockSeconds > 0) {
            status = Component.translatable("gui.lotmcraft.light_cone_world.status_recovering", lockSeconds);
            color = FortuneGui.MISFORTUNE;
        } else {
            status = Component.translatable("gui.lotmcraft.light_cone_world.status_ready");
            color = FortuneGui.LUCK;
        }
        graphics.drawCenteredString(font, status, panelX + PANEL_WIDTH / 2, panelY + 23, color);
        graphics.drawString(font, Component.translatable("gui.lotmcraft.light_cone_world.big"), left, panelY + 43, FortuneGui.TEXT_DIM, false);
        graphics.drawString(font, Component.translatable("gui.lotmcraft.light_cone_world.enemies"), left, panelY + 85, FortuneGui.TEXT_DIM, false);
        graphics.drawString(font, Component.translatable("gui.lotmcraft.light_cone_world.allies"), left, panelY + 123, FortuneGui.TEXT_DIM, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
