package de.jakob.lotm.gui.custom.math_maze;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.MathMazeAnswerPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class MathMazeScreen extends Screen {
    private static final int PANEL = 0xC0100C08;
    private static final int BORDER = 0xFFB08A4A;
    private static final int TEXT = 0xFFE8CF94;
    private static final int DIM = 0xFF8C8672;
    private static final int RED = 0xFFE05050;

    private final List<String> problems;
    private final int correct;
    private final List<EditBox> fields = new ArrayList<>();
    private boolean submitted = false;

    public MathMazeScreen(List<String> problems, int correct) {
        super(Component.translatable("lotmcraft.math_maze.title"));
        this.problems = problems;
        this.correct = correct;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private int top() {
        return height / 2 - 110;
    }

    @Override
    protected void init() {
        fields.clear();
        int left = width / 2 - 210;
        for (int i = 0; i < problems.size(); i++) {
            EditBox field = new EditBox(font, left + 290, top() + 44 + i * 30, 110, 18, Component.translatable("lotmcraft.math_maze.answer"));
            field.setMaxLength(64);
            fields.add(addRenderableWidget(field));
        }
        if (!fields.isEmpty()) setInitialFocus(fields.getFirst());
        addRenderableWidget(Button.builder(Component.translatable("lotmcraft.math_maze.submit"), button -> submit())
                .bounds(width / 2 - 60, top() + 44 + problems.size() * 30 + 8, 120, 20).build());
    }

    private void submit() {
        if (submitted) return;
        submitted = true;
        List<String> answers = new ArrayList<>();
        for (EditBox field : fields) answers.add(field.getValue());
        PacketHandler.sendToServer(new MathMazeAnswerPacket(answers));
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = width / 2 - 220;
        int right = width / 2 + 220;
        int bottom = top() + 44 + problems.size() * 30 + 40;
        graphics.fill(left - 1, top() - 1, right + 1, bottom + 1, BORDER);
        graphics.fill(left, top(), right, bottom, PANEL);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = width / 2 - 220;
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top() + 8, TEXT);
        Component status = correct >= 0 ? Component.translatable("lotmcraft.math_maze.retry", correct, problems.size())
                : Component.translatable("lotmcraft.math_maze.hint");
        graphics.drawCenteredString(font, status, width / 2, top() + 24, correct >= 0 ? RED : DIM);
        for (int i = 0; i < problems.size(); i++) {
            graphics.drawString(font, (i + 1) + ". " + problems.get(i), left + 10, top() + 49 + i * 30, TEXT);
        }
    }
}
