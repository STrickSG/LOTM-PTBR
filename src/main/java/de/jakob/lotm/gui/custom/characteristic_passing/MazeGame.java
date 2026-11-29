package de.jakob.lotm.gui.custom.characteristic_passing;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public class MazeGame {
    public static final int COLUMNS = 17;
    public static final int ROWS = 11;
    public static final int CELL = 14;
    private static final long INTRO = 1000L;
    private static final long LIMIT = 45000L;
    private static final int[][] DIRECTIONS = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private final boolean[][] walls = new boolean[COLUMNS * ROWS][4];
    private final int[] distance = new int[COLUMNS * ROWS];
    private final long start;
    private int x = 0;
    private int y = 0;
    private long endedAt = -1L;
    private long solvedIn = -1L;

    public MazeGame(Random random) {
        for (boolean[] cell : walls) Arrays.fill(cell, true);
        boolean[] visited = new boolean[COLUMNS * ROWS];
        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(0);
        visited[0] = true;
        while (!stack.isEmpty()) {
            int current = stack.peek();
            List<Integer> options = new ArrayList<>();
            for (int d = 0; d < 4; d++) {
                int nx = current % COLUMNS + DIRECTIONS[d][0];
                int ny = current / COLUMNS + DIRECTIONS[d][1];
                if (nx >= 0 && ny >= 0 && nx < COLUMNS && ny < ROWS && !visited[ny * COLUMNS + nx]) options.add(d);
            }
            if (options.isEmpty()) {
                stack.pop();
                continue;
            }
            Collections.shuffle(options, random);
            int d = options.get(0);
            int next = (current / COLUMNS + DIRECTIONS[d][1]) * COLUMNS + current % COLUMNS + DIRECTIONS[d][0];
            walls[current][d] = false;
            walls[next][(d + 2) % 4] = false;
            visited[next] = true;
            stack.push(next);
        }
        Arrays.fill(distance, -1);
        Deque<Integer> queue = new ArrayDeque<>();
        int exit = COLUMNS * ROWS - 1;
        distance[exit] = 0;
        queue.add(exit);
        while (!queue.isEmpty()) {
            int current = queue.poll();
            for (int d = 0; d < 4; d++) {
                if (walls[current][d]) continue;
                int next = (current / COLUMNS + DIRECTIONS[d][1]) * COLUMNS + current % COLUMNS + DIRECTIONS[d][0];
                if (distance[next] >= 0) continue;
                distance[next] = distance[current] + 1;
                queue.add(next);
            }
        }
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
