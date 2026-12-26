package de.jakob.lotm.gui.custom.characteristic_passing;

import de.jakob.lotm.beyonders.characteristic_passing.DuelGames;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MazeGame {
    public static final int COLUMNS = 17;
    public static final int ROWS = 11;
    public static final int CELL = 14;
    private static final long INTRO = 1000L;
    private static final long LIMIT = 45000L;
    private static final int[][] DIRECTIONS = DuelGames.DIRECTIONS;

    private final boolean[][] walls;
    private final int[] distance;
    private final List<Integer> inputs = new ArrayList<>();
    private final long start;
    private int x = 0;
    private int y = 0;
    private long endedAt = -1L;
    private long solvedIn = -1L;

    public MazeGame(Random random) {
        walls = DuelGames.mazeWalls(random);
        distance = DuelGames.mazeDistance(walls);
        start = Util.getMillis();
    }

    public static int width() {
        return COLUMNS * CELL;
    }

    public static int height() {
        return ROWS * CELL;
    }

    private long elapsed() {
        return Util.getMillis() - start - INTRO;
    }

    public void tick() {
        if (endedAt < 0 && elapsed() >= LIMIT) endedAt = Util.getMillis();
    }

    public boolean done() {
        return endedAt >= 0 && Util.getMillis() - endedAt > 800L;
    }

    public float score() {
        if (solvedIn >= 0) return 0.5f + 0.5f * Math.max(0f, 1f - solvedIn / (float) LIMIT);
        int total = distance[0];
        if (total <= 0) return 0f;
        return 0.4f * (1f - distance[y * COLUMNS + x] / (float) total);
    }

    public int[] inputs() {
        return inputs.stream().mapToInt(Integer::intValue).toArray();
    }

    public void key(int keyCode) {
        if (endedAt >= 0 || elapsed() < 0) return;
        int d = switch (keyCode) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> 0;
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> 1;
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> 2;
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> 3;
            default -> -1;
        };
        if (d < 0 || walls[y * COLUMNS + x][d]) return;
        inputs.add(d);
        inputs.add((int) elapsed());
        x += DIRECTIONS[d][0];
        y += DIRECTIONS[d][1];
        if (x == COLUMNS - 1 && y == ROWS - 1) {
            solvedIn = Math.max(0L, elapsed());
            endedAt = Util.getMillis();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, 1.6f));
        }
    }

    public void render(GuiGraphics graphics, Font font, int left, int top) {
        MinigameDraw.panel(graphics, left - 6, top - 6, left + width() + 6, top + height() + 6);
        graphics.fill(left, top, left + width(), top + height(), 0xFF1A120A);
        int exitX = left + (COLUMNS - 1) * CELL;
        int exitY = top + (ROWS - 1) * CELL;
        graphics.fill(exitX + 2, exitY + 2, exitX + CELL - 2, exitY + CELL - 2, MinigameDraw.GREEN);
        for (int i = 0; i < walls.length; i++) {
            int cx = left + (i % COLUMNS) * CELL;
            int cy = top + (i / COLUMNS) * CELL;
            if (walls[i][0]) graphics.fill(cx, cy, cx + CELL + 1, cy + 1, MinigameDraw.BORDER);
            if (walls[i][1]) graphics.fill(cx + CELL, cy, cx + CELL + 1, cy + CELL + 1, MinigameDraw.BORDER);
            if (walls[i][2]) graphics.fill(cx, cy + CELL, cx + CELL + 1, cy + CELL + 1, MinigameDraw.BORDER);
            if (walls[i][3]) graphics.fill(cx, cy, cx + 1, cy + CELL + 1, MinigameDraw.BORDER);
        }
        int px = left + x * CELL;
        int py = top + y * CELL;
        graphics.fill(px + 3, py + 3, px + CELL - 2, py + CELL - 2, MinigameDraw.GOLD);
        long remaining = endedAt >= 0 ? 0L : Math.max(0L, LIMIT - Math.max(0L, elapsed()));
        Component time = Component.translatable("lotmcraft.characteristic_passing.time", (remaining + 999L) / 1000L);
        graphics.drawString(font, time, left + width() - font.width(time), top + height() + 12, MinigameDraw.DIM);
    }
}
