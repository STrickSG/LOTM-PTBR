package de.jakob.lotm.gui.custom.red_priest;

import de.jakob.lotm.beyonders.abilities.red_priest.PreciseWeaponizationAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.PreciseWeaponizationPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

public class PreciseWeaponizationScreen extends Screen {

    private static final int PANEL_W = 220, PANEL_H = 132;
    private static final int INK = 0xFFE8D9C0, INK_DIM = 0xFF9C8A74, BAD = 0xFFE0483A, GOOD = 0xFFD9AE5B;

    private EditBox xBox;
    private EditBox zBox;
    private Button launch;

    public PreciseWeaponizationScreen() {
        super(Component.translatable("gui.lotmcraft.precise_weaponization.title"));
    }

    @Override
    protected void init() {
        Player player = Minecraft.getInstance().player;
        int left = (width - PANEL_W) / 2, top = (height - PANEL_H) / 2;

        xBox = new EditBox(font, left + 30, top + 40, 70, 18, Component.literal("X"));
        zBox = new EditBox(font, left + 130, top + 40, 70, 18, Component.literal("Z"));
        for (EditBox box : new EditBox[]{xBox, zBox}) {
            box.setMaxLength(9);
            box.setFilter(s -> s.isEmpty() || s.equals("-") || s.matches("-?\\d{1,8}"));
            box.setResponder(s -> refresh());
            addRenderableWidget(box);
        }
        if (player != null) {
            xBox.setValue(Integer.toString(player.getBlockX()));
            zBox.setValue(Integer.toString(player.getBlockZ()));
        }

        launch = addRenderableWidget(Button.builder(Component.translatable("gui.lotmcraft.precise_weaponization.launch"), b -> submit())
                .bounds(left + 20, top + PANEL_H - 30, 86, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(left + PANEL_W - 106, top + PANEL_H - 30, 86, 20).build());
        setInitialFocus(xBox);
        refresh();
    }

    private Integer parse(EditBox box) {
        try {
            return Integer.parseInt(box.getValue());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private double distance() {
        Player player = Minecraft.getInstance().player;
        Integer x = parse(xBox), z = parse(zBox);
        if (player == null || x == null || z == null) return -1;
        return Math.sqrt(Math.pow(x + 0.5 - player.getX(), 2) + Math.pow(z + 0.5 - player.getZ(), 2));
    }

    private void refresh() {
        if (launch == null) return;
        double d = distance();
        launch.active = d >= 0 && d <= PreciseWeaponizationAbility.MAX_DISTANCE;
    }

    private void submit() {
        Integer x = parse(xBox), z = parse(zBox);
        if (x == null || z == null || !launch.active) return;
        PacketHandler.sendToServer(new PreciseWeaponizationPacket(x, z));
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            submit();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        int left = (width - PANEL_W) / 2, top = (height - PANEL_H) / 2;
        g.drawCenteredString(font, title, width / 2, top + 10, GOOD);
        g.drawString(font, "X", left + 18, top + 45, INK, false);
        g.drawString(font, "Z", left + 118, top + 45, INK, false);
        g.drawCenteredString(font, Component.translatable("gui.lotmcraft.precise_weaponization.hint"), width / 2, top + 24, INK_DIM);

        double d = distance();
        Component status = d < 0
                ? Component.translatable("gui.lotmcraft.precise_weaponization.invalid")
                : Component.translatable("gui.lotmcraft.precise_weaponization.distance", (int) Math.round(d), PreciseWeaponizationAbility.MAX_DISTANCE);
        g.drawCenteredString(font, status, width / 2, top + 70, d >= 0 && d <= PreciseWeaponizationAbility.MAX_DISTANCE ? INK : BAD);
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        int left = (width - PANEL_W) / 2, top = (height - PANEL_H) / 2;
        g.fill(left - 2, top - 2, left + PANEL_W + 2, top + PANEL_H + 2, 0xFF3A0E0A);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xF0161010);
        g.fill(left + 8, top + 20, left + PANEL_W - 8, top + 21, 0xFF6E1A14);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
