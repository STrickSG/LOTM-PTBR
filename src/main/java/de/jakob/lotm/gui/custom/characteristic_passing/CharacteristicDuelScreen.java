package de.jakob.lotm.gui.custom.characteristic_passing;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.CharacteristicPassingActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CharacteristicDuelScreen extends Screen {
    private enum Phase { RHYTHM, SNAKE, MEMORY, PUZZLE, MAZE, WAITING, BOARD, RESULT }

    private record Box(int x, int y, int w, int h, Component label, Runnable action, boolean selected, boolean enabled) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        }
    }

    private static final int CELL = 40;
    private static final int BUTTON_H = 18;

    private final String opponent;
    private final RhythmGame rhythm;
    private final long snakeSeed;
    private final long memorySeed;
    private final long puzzleSeed;
    private final long mazeSeed;
    private SnakeGame snake;
    private MemoryGame memory;
    private SlidingPuzzleGame puzzle;
    private MazeGame maze;
    private Phase phase = Phase.RHYTHM;
    private boolean ended = false;

    private int[] board = new int[9];
    private int mark = 1;
    private boolean myTurn = false;

    private CompoundTag result;
    private int outcome = -1;
    private int giver = -1;
    private int type = -1;
    private boolean confirmed = false;

    public CharacteristicDuelScreen(long seed, String opponent) {
        super(Component.translatable("lotmcraft.characteristic_passing.title"));
        this.opponent = opponent;
        Random random = new Random(seed);
        this.rhythm = new RhythmGame(random);
        this.snakeSeed = random.nextLong();
        this.memorySeed = random.nextLong();
        this.puzzleSeed = random.nextLong();
        this.mazeSeed = random.nextLong();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void action(CompoundTag tag) {
        PacketHandler.sendToServer(new CharacteristicPassingActionPacket(tag));
    }

    private void submit(int phase, int[] inputs) {
        CompoundTag tag = kind("game");
        tag.putInt("phase", phase);
        tag.putIntArray("inputs", inputs);
        if (phase == 1) tag.putInt("steps", snake.steps());
        action(tag);
    }

    private static CompoundTag kind(String kind) {
        CompoundTag tag = new CompoundTag();
        tag.putString("kind", kind);
        return tag;
    }

    public void receive(CompoundTag tag) {
        switch (tag.getString("kind")) {
            case "waiting" -> {
                if (phase.ordinal() <= Phase.WAITING.ordinal()) phase = Phase.WAITING;
            }
            case "board" -> {
                board = tag.getIntArray("board");
                mark = tag.getInt("mark");
                myTurn = tag.getBoolean("turn");
                if (phase != Phase.RESULT) phase = Phase.BOARD;
            }
            case "result" -> {
                result = tag;
                phase = Phase.RESULT;
            }
            default -> {
            }
        }
    }

    public void end() {
        ended = true;
        onClose();
    }

    @Override
    public void tick() {
        super.tick();
        if (phase == Phase.RHYTHM) {
            rhythm.tick();
            if (rhythm.done()) {
                CompoundTag tag = kind("game");
                tag.putInt("phase", 0);
                tag.putLongArray("inputs", rhythm.inputs());
                action(tag);
                snake = new SnakeGame(new Random(snakeSeed));
                phase = Phase.SNAKE;
            }
        }
        else if (phase == Phase.SNAKE) {
            snake.tick();
            if (snake.done()) {
                submit(1, snake.inputs());
                memory = new MemoryGame(new Random(memorySeed));
                phase = Phase.MEMORY;
            }
        }
        else if (phase == Phase.MEMORY) {
            memory.tick();
            if (memory.done()) {
                submit(2, memory.inputs());
                puzzle = new SlidingPuzzleGame(new Random(puzzleSeed));
                phase = Phase.PUZZLE;
            }
        }
        else if (phase == Phase.PUZZLE) {
            puzzle.tick();
            if (puzzle.done()) {
                submit(3, puzzle.inputs());
                maze = new MazeGame(new Random(mazeSeed));
                phase = Phase.MAZE;
            }
        }
        else if (phase == Phase.MAZE) {
            maze.tick();
            if (maze.done()) {
                phase = Phase.WAITING;
                submit(4, maze.inputs());
            }
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (!ended) action(kind("forfeit"));
    }

    private int boardLeft() {
        return width / 2 - CELL * 3 / 2;
    }

    private int boardTop() {
        return height / 2 - CELL * 3 / 2;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        switch (phase) {
            case RHYTHM -> rhythm.click(mouseX, mouseY, (width - RhythmGame.AREA_W) / 2, (height - RhythmGame.AREA_H) / 2);
            case MEMORY -> memory.click(mouseX, mouseY, (width - MemoryGame.width()) / 2, (height - MemoryGame.width()) / 2);
            case PUZZLE -> puzzle.click(mouseX, mouseY, (width - SlidingPuzzleGame.width()) / 2, (height - SlidingPuzzleGame.width()) / 2);
            case BOARD -> {
                if (!myTurn) return true;
                int column = (int) Math.floor((mouseX - boardLeft()) / CELL);
                int row = (int) Math.floor((mouseY - boardTop()) / CELL);
                if (column < 0 || column > 2 || row < 0 || row > 2 || board[row * 3 + column] != 0) return true;
                CompoundTag tag = kind("move");
                tag.putInt("cell", row * 3 + column);
                action(tag);
                myTurn = false;
            }
            case RESULT -> {
                for (Box box : boxes()) {
                    if (box.enabled() && box.contains(mouseX, mouseY)) {
                        box.action().run();
                        break;
                    }
                }
            }
            default -> {
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (phase == Phase.SNAKE) snake.key(keyCode);
        if (phase == Phase.PUZZLE) puzzle.key(keyCode);
        if (phase == Phase.MAZE) maze.key(keyCode);
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private CompoundTag giverOptions(int index) {
        if (result == null) return new CompoundTag();
        return result.getCompound(index == 0 ? "self" : "opponent");
    }

    private void selectGiver(int index) {
        giver = index;
        if (index == 2) {
            type = -1;
            return;
        }
        CompoundTag options = giverOptions(index);
        int[] mythical = options.getIntArray("mythical");
        type = options.getBoolean("item") ? -1 : mythical.length > 0 ? mythical[0] : -1;
    }

    private boolean ready() {
        if (outcome < 0 || giver < 0 || confirmed) return false;
        if (giver == 2) return true;
        CompoundTag options = giverOptions(giver);
        if (!options.getBoolean("can")) return false;
        if (type < 0) return options.getBoolean("item");
        for (int value : options.getIntArray("mythical")) if (value == type) return true;
        return false;
    }

    private void confirm() {
        confirmed = true;
        CompoundTag tag = kind("choose");
        tag.putInt("outcome", outcome);
        tag.putInt("giver", giver);
        tag.putInt("type", type);
        action(tag);
    }

    private List<Box> boxes() {
        List<Box> boxes = new ArrayList<>();
        if (result == null || !result.getBoolean("winner")) return boxes;
        int center = width / 2;
        int top = height / 2 - 20;
        String[] outcomes = {"heal", "sanity", "spirituality", "kill"};
        int count = result.getBoolean("canKill") ? 4 : 3;
        int buttonWidth = (306 - (count - 1) * 6) / count;
        for (int i = 0; i < count; i++) {
            int index = i;
            boxes.add(new Box(center - 153 + i * (buttonWidth + 6), top, buttonWidth, BUTTON_H, Component.translatable("lotmcraft.characteristic_passing.outcome." + outcomes[i]),
                    () -> {
                        outcome = index;
                        if (index == 3 && giver == 1) selectGiver(2);
                    }, outcome == i, true));
        }
        String[] givers = {"self", "opponent", "nobody"};
        for (int i = 0; i < 3; i++) {
            int index = i;
            boolean enabled = i == 2 || (giverOptions(i).getBoolean("can") && !(i == 1 && outcome == 3));
            boxes.add(new Box(center - 150 + i * 102, top + 34, 96, BUTTON_H, Component.translatable("lotmcraft.characteristic_passing.giver." + givers[i]),
                    () -> selectGiver(index), giver == i, enabled));
        }
        if (giver == 0 || giver == 1) {
            CompoundTag options = giverOptions(giver);
            List<Integer> types = new ArrayList<>();
            if (options.getBoolean("item")) types.add(-1);
            for (int value : options.getIntArray("mythical")) types.add(value);
            int start = center - types.size() * 102 / 2;
            for (int i = 0; i < types.size(); i++) {
                int value = types.get(i);
                Component label = value < 0 ? Component.translatable("lotmcraft.characteristic_passing.type.item")
                        : Component.translatable("lotmcraft.characteristic_passing.type.mythical", value);
                boxes.add(new Box(start + i * 102, top + 68, 96, BUTTON_H, label, () -> type = value, type == value, true));
            }
        }
        boxes.add(new Box(center - 60, top + 100, 120, BUTTON_H, Component.translatable("lotmcraft.characteristic_passing.confirm"), this::confirm, false, ready()));
        return boxes;
    }

    private void renderBox(GuiGraphics graphics, Box box, int mouseX, int mouseY) {
        int border = !box.enabled() ? MinigameDraw.DIM : box.selected() ? MinigameDraw.GOLD : box.contains(mouseX, mouseY) ? MinigameDraw.ACCENT : MinigameDraw.BORDER;
        graphics.fill(box.x() - 1, box.y() - 1, box.x() + box.w() + 1, box.y() + box.h() + 1, border);
        graphics.fill(box.x(), box.y(), box.x() + box.w(), box.y() + box.h(), box.selected() ? 0xE0402A10 : MinigameDraw.PANEL);
        graphics.drawCenteredString(font, box.label(), box.x() + box.w() / 2, box.y() + 5, box.enabled() ? MinigameDraw.TEXT : MinigameDraw.DIM);
    }

    private void renderBoard(GuiGraphics graphics) {
        int left = boardLeft();
        int top = boardTop();
        MinigameDraw.panel(graphics, left - 10, top - 10, left + CELL * 3 + 10, top + CELL * 3 + 10);
        for (int i = 1; i < 3; i++) {
            graphics.fill(left + i * CELL - 1, top, left + i * CELL + 1, top + CELL * 3, MinigameDraw.BORDER);
            graphics.fill(left, top + i * CELL - 1, left + CELL * 3, top + i * CELL + 1, MinigameDraw.BORDER);
        }
        for (int i = 0; i < 9; i++) {
            if (board[i] == 0) continue;
            int cx = left + (i % 3) * CELL + CELL / 2;
            int cy = top + (i / 3) * CELL + CELL / 2;
            boolean mine = board[i] == mark;
            graphics.pose().pushPose();
            graphics.pose().translate(cx, cy, 0);
            graphics.pose().scale(3f, 3f, 1f);
            graphics.drawCenteredString(font, board[i] == 1 ? "X" : "O", 0, -4, mine ? MinigameDraw.GREEN : MinigameDraw.RED);
            graphics.pose().popPose();
        }
        Component info = Component.translatable(myTurn ? "lotmcraft.characteristic_passing.your_turn" : "lotmcraft.characteristic_passing.their_turn");
        graphics.drawCenteredString(font, info, width / 2, top - 28, myTurn ? MinigameDraw.GOLD : MinigameDraw.DIM);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.you_are", mark == 1 ? "X" : "O"), width / 2, top + CELL * 3 + 18, MinigameDraw.DIM);
    }

    private Component line(String who, String side) {
        return Component.translatable("lotmcraft.characteristic_passing.line", Component.translatable(who), Math.round(result.getFloat(side + "Points")),
                Math.round(result.getFloat(side + "Rhythm") * 100), result.getInt(side + "Snake"), Math.round(result.getFloat(side + "Memory") * 100),
                Math.round(result.getFloat(side + "Puzzle") * 100), Math.round(result.getFloat(side + "Maze") * 100));
    }

    private void renderResult(GuiGraphics graphics, int mouseX, int mouseY) {
        int center = width / 2;
        int top = height / 2 - 100;
        MinigameDraw.panel(graphics, center - 162, top, center + 162, top + 230);
        boolean winner = result.getBoolean("winner");
        String title = result.getBoolean("forfeited") ? "lotmcraft.characteristic_passing.opponent_forfeited"
                : winner ? "lotmcraft.characteristic_passing.won" : "lotmcraft.characteristic_passing.lost";
        graphics.drawCenteredString(font, Component.translatable(title), center, top + 10, winner ? MinigameDraw.GREEN : MinigameDraw.RED);
        graphics.drawCenteredString(font, line("lotmcraft.characteristic_passing.you", "my"), center, top + 28, MinigameDraw.TEXT);
        graphics.drawCenteredString(font, line("lotmcraft.characteristic_passing.opponent", "their"), center, top + 40, MinigameDraw.DIM);
        int tictactoe = result.getInt("tictactoe");
        if (tictactoe > -2) {
            String key = tictactoe == 1 ? "lotmcraft.characteristic_passing.ttt_won" : tictactoe == 0 ? "lotmcraft.characteristic_passing.ttt_lost" : "lotmcraft.characteristic_passing.ttt_draw";
            graphics.drawCenteredString(font, Component.translatable(key), center, top + 52, MinigameDraw.DIM);
        }
        if (!winner) {
            graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.waiting_choice"), center, height / 2, MinigameDraw.DIM);
            return;
        }
        int row = height / 2 - 20;
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.pick_outcome"), center, row - 12, MinigameDraw.GOLD);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.pick_giver"), center, row + 22, MinigameDraw.GOLD);
        if (giver == 0 || giver == 1) graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.pick_type"), center, row + 56, MinigameDraw.GOLD);
        for (Box box : boxes()) renderBox(graphics, box, mouseX, mouseY);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.versus", opponent), width / 2, 12, MinigameDraw.GOLD);
        switch (phase) {
            case RHYTHM -> {
                int left = (width - RhythmGame.AREA_W) / 2;
                int top = (height - RhythmGame.AREA_H) / 2;
                rhythm.render(graphics, font, left, top);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.rhythm"), width / 2, top - 30, MinigameDraw.TEXT);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.artifact_forging.rhythm_hint"), width / 2, top + RhythmGame.AREA_H + 16, MinigameDraw.DIM);
            }
            case SNAKE -> {
                int left = (width - SnakeGame.COLUMNS * SnakeGame.CELL) / 2;
                int top = (height - SnakeGame.ROWS * SnakeGame.CELL) / 2;
                snake.render(graphics, font, left, top);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.snake"), width / 2, top - 26, MinigameDraw.TEXT);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.snake_hint"), width / 2, top + SnakeGame.ROWS * SnakeGame.CELL + 22, MinigameDraw.DIM);
            }
            case MEMORY -> {
                int left = (width - MemoryGame.width()) / 2;
                int top = (height - MemoryGame.width()) / 2;
                memory.render(graphics, font, left, top);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.memory"), width / 2, top - 26, MinigameDraw.TEXT);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.memory_hint"), width / 2, top + MemoryGame.width() + 28, MinigameDraw.DIM);
            }
            case PUZZLE -> {
                int left = (width - SlidingPuzzleGame.width()) / 2;
                int top = (height - SlidingPuzzleGame.width()) / 2;
                puzzle.render(graphics, font, left, top);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.puzzle"), width / 2, top - 26, MinigameDraw.TEXT);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.puzzle_hint"), width / 2, top + SlidingPuzzleGame.width() + 28, MinigameDraw.DIM);
            }
            case MAZE -> {
                int left = (width - MazeGame.width()) / 2;
                int top = (height - MazeGame.height()) / 2;
                maze.render(graphics, font, left, top);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.maze"), width / 2, top - 24, MinigameDraw.TEXT);
                graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.maze_hint"), width / 2, top + MazeGame.height() + 26, MinigameDraw.DIM);
            }
            case WAITING -> graphics.drawCenteredString(font, Component.translatable("lotmcraft.characteristic_passing.waiting"), width / 2, height / 2, MinigameDraw.DIM);
            case BOARD -> renderBoard(graphics);
            case RESULT -> renderResult(graphics, mouseX, mouseY);
        }
    }
}
