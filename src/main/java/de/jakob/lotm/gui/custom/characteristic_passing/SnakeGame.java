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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public class SnakeGame {
    public static final int COLUMNS = 24;
    public static final int ROWS = 15;
    public static final int CELL = 10;
    private static final long INTRO = 1500L;
    private static final long STEP = 120L;
    private static final long DURATION = 30000L;

    private final Random random;
    private final Deque<int[]> body = new ArrayDeque<>();
    private final List<Integer> turns = new ArrayList<>();
    private int steps = 0;
    private final long start;
    private long lastStep;
    private int dx = 1;
    private int dy = 0;
    private int nextDx = 1;
    private int nextDy = 0;
    private int appleX;
    private int appleY;
    private int apples = 0;
    private boolean dead = false;
    private long endedAt = -1L;

    public SnakeGame(Random random) {
        this.random = random;
        for (int i = 0; i < 3; i++) body.addFirst(new int[]{4 + i, ROWS / 2});
        placeApple();
        start = Util.getMillis();
        lastStep = start + INTRO;
    }

    private boolean occupied(int x, int y) {
        for (int[] part : body) if (part[0] == x && part[1] == y) return true;
        return false;
    }

    private void placeApple() {
        int[] apple = DuelGames.placeApple(random, body);
        appleX = apple[0];
        appleY = apple[1];
    }

    public void key(int keyCode) {
        int x = 0;
        int y = 0;
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> y = -1;
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> y = 1;
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> x = -1;
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> x = 1;
            default -> {
                return;
            }
        }
        if (x == -dx && y == -dy) return;
        nextDx = x;
        nextDy = y;
    }

    public void tick() {
        if (endedAt >= 0) return;
        long now = Util.getMillis();
        if (now - start - INTRO >= DURATION) {
            endedAt = now;
            return;
        }
        while (now - lastStep >= STEP && endedAt < 0) {
            lastStep += STEP;
            if (nextDx != dx || nextDy != dy) {
                turns.add(steps);
                turns.add(DuelGames.direction(nextDx, nextDy));
            }
            steps++;
            dx = nextDx;
            dy = nextDy;
            int[] head = body.peekFirst();
            int x = head[0] + dx;
            int y = head[1] + dy;
            boolean eating = x == appleX && y == appleY;
            if (!eating) body.pollLast();
            if (x < 0 || y < 0 || x >= COLUMNS || y >= ROWS || occupied(x, y)) {
                dead = true;
                endedAt = now;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS, 0.5f));
                return;
            }
            body.addFirst(new int[]{x, y});
            if (eating) {
                apples++;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, 1.2f));
                if (body.size() >= COLUMNS * ROWS) {
                    endedAt = now;
                    return;
                }
                placeApple();
            }
        }
    }

    public boolean done() {
        return endedAt >= 0 && Util.getMillis() - endedAt > 800L;
    }

    public int apples() {
        return apples;
    }

    public int steps() {
        return steps;
    }

    public int[] inputs() {
        return turns.stream().mapToInt(Integer::intValue).toArray();
    }

    public void render(GuiGraphics graphics, Font font, int left, int top) {
        int width = COLUMNS * CELL;
        int height = ROWS * CELL;
        MinigameDraw.panel(graphics, left - 4, top - 4, left + width + 4, top + height + 4);
        graphics.fill(left, top, left + width, top + height, 0xFF1A120A);
        graphics.fill(left + appleX * CELL + 1, top + appleY * CELL + 1, left + appleX * CELL + CELL - 1, top + appleY * CELL + CELL - 1, MinigameDraw.RED);
        boolean first = true;
        for (int[] part : body) {
            int color = dead ? MinigameDraw.DIM : first ? MinigameDraw.GOLD : MinigameDraw.GREEN;
            graphics.fill(left + part[0] * CELL + 1, top + part[1] * CELL + 1, left + part[0] * CELL + CELL - 1, top + part[1] * CELL + CELL - 1, color);
            first = false;
        }
        long now = Util.getMillis();
        long left0 = Math.max(0L, DURATION - Math.max(0L, now - start - INTRO));
        if (endedAt >= 0) left0 = 0L;
        graphics.drawString(font, Component.translatable("lotmcraft.characteristic_passing.snake_score", apples), left, top + height + 8, MinigameDraw.TEXT);
        Component time = Component.translatable("lotmcraft.characteristic_passing.time", (left0 + 999L) / 1000L);
        graphics.drawString(font, time, left + width - font.width(time), top + height + 8, MinigameDraw.DIM);
    }
}
