package de.jakob.lotm.gui.custom.environment_controller;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ControllerScreen extends Screen {
    private static final List<String> WORDS = List.of("§bBeyonder", "§3Sequence", "§3Pathway", "§aTrue Body", "§dTrue name");
    private final ControllerPanel panel = new ControllerPanel();

    public ControllerScreen() {
        super(Component.translatable("gui.lotmcraft.controller"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        Player player = minecraft == null ? null : minecraft.player;
        float hp = player != null ? player.getHealth() : 0f;
        float max = player != null ? player.getMaxHealth() : 20f;
        panel.render(g, font, (width - ControllerPanel.W) / 2, (height - ControllerPanel.H) / 2, hp, max, WORDS);
    }
}
