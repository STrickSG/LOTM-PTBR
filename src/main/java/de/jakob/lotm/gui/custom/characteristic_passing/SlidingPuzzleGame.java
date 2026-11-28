package de.jakob.lotm.gui.custom.characteristic_passing;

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

public class SlidingPuzzleGame {
    public static final int SIZE = 3;
    public static final int TILE = 46;
    public static final int GAP = 4;
    private static final long INTRO = 1000L;
    private static final long LIMIT = 60000L;

    private final int[] tiles = new int[SIZE * SIZE];
    private final long start;
    private int moves = 0;
    private long endedAt = -1L;
    private long solvedIn = -1L;

    public SlidingPuzzleGame(Random random) {
        for (int i = 0; i < tiles.length; i++) tiles[i] = (i + 1) % tiles.length;
        int empty = tiles.length - 1;
        int previous = -1;
        for (int step = 0; step < 80 || solved(); step++) {
            List<Integer> options = new ArrayList<>();
            for (int neighbour : neighbours(empty)) if (neighbour != previous) options.add(neighbour);
            int next = options.get(random.nextInt(options.size()));
            tiles[empty] = tiles[next];
            tiles[next] = 0;
            previous = empty;
            empty = next;
        }
        start = Util.getMillis();
    }

    public static int width() {
        return SIZE * TILE + (SIZE - 1) * GAP;
    }

    private static List<Integer> neighbours(int index) {
        List<Integer> result = new ArrayList<>();
        int row = index / SIZE;
        int column = index % SIZE;
        if (row > 0) result.add(index - SIZE);
        if (row < SIZE - 1) result.add(index + SIZE);
        if (column > 0) result.add(index - 1);
        if (column < SIZE - 1) result.add(index + 1);
        return result;
    }

    private boolean solved() {
        for (int i = 0; i < tiles.length - 1; i++) if (tiles[i] != i + 1) return false;
        return true;
    }

    private int emptyIndex() {
        for (int i = 0; i < tiles.length; i++) if (tiles[i] == 0) return i;
        return -1;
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
        int correct = 0;
        for (int i = 0; i < tiles.length - 1; i++) if (tiles[i] == i + 1) correct++;
        return 0.4f * correct / (tiles.length - 1);
    }

    private void move(int index) {
        if (endedAt >= 0 || elapsed() < 0) return;
        int empty = emptyIndex();
        if (!neighbours(empty).contains(index)) return;
        tiles[empty] = tiles[index];
        tiles[index] = 0;
        moves++;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WOOD_PLACE, 1.4f));
        if (solved()) {
            solvedIn = Math.max(0L, elapsed());
            endedAt = Util.getMillis();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, 1.6f));
        }
    }

    public void click(double mouseX, double mouseY, int left, int top) {
        int column = (int) Math.floor((mouseX - left) / (TILE + GAP));
        int row = (int) Math.floor((mouseY - top) / (TILE + GAP));
        if (column < 0 || column >= SIZE || row < 0 || row >= SIZE) return;
        move(row * SIZE + column);
    }

    public void key(int keyCode) {
        int empty = emptyIndex();
        int row = empty / SIZE;
        int column = empty % SIZE;
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> {
                if (row < SIZE - 1) move(empty + SIZE);
            }
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> {
                if (row > 0) move(empty - SIZE);
            }
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> {
                if (column < SIZE - 1) move(empty + 1);
            }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> {
                if (column > 0) move(empty - 1);
            }
            default -> {
            }
        }
    }

    public void render(GuiGraphics graphics, Font font, int left, int top) {
        int size = width();
        MinigameDraw.panel(graphics, left - 8, top - 8, left + size + 8, top + size + 8);
        for (int i = 0; i < tiles.length; i++) {
            if (tiles[i] == 0) continue;
            int x = left + (i % SIZE) * (TILE + GAP);
            int y = top + (i / SIZE) * (TILE + GAP);
            boolean placed = tiles[i] == i + 1;
            graphics.fill(x - 1, y - 1, x + TILE + 1, y + TILE + 1, placed ? MinigameDraw.GREEN : MinigameDraw.BORDER);
            graphics.fill(x, y, x + TILE, y + TILE, 0xFF3A2614);
            graphics.pose().pushPose();
            graphics.pose().translate(x + TILE / 2f, y + TILE / 2f, 0);
            graphics.pose().scale(2.5f, 2.5f, 1f);
            graphics.drawCenteredString(font, String.valueOf(tiles[i]), 0, -4, placed ? MinigameDraw.GREEN : MinigameDraw.TEXT);
            graphics.pose().popPose();
        }
        long remaining = endedAt >= 0 ? 0L : Math.max(0L, LIMIT - Math.max(0L, elapsed()));
        graphics.drawString(font, Component.translatable("lotmcraft.characteristic_passing.moves", moves), left, top + size + 14, MinigameDraw.TEXT);
        Component time = Component.translatable("lotmcraft.characteristic_passing.time", (remaining + 999L) / 1000L);
        graphics.drawString(font, time, left + size - font.width(time), top + size + 14, MinigameDraw.DIM);
    }
}
