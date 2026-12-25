package de.jakob.lotm.gui.custom.characteristic_passing;

import de.jakob.lotm.beyonders.characteristic_passing.DuelGames;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MemoryGame {
    public static final int SIZE = 4;
    public static final int CARD = 34;
    public static final int GAP = 6;
    private static final long INTRO = 1000L;
    private static final long LIMIT = 45000L;
    private static final long REVEAL = 700L;
    private static final int[] COLORS = {0xFFE05050, 0xFF55C255, 0xFF4F8FE0, 0xFFD8C040, 0xFFB060D0, 0xFFE08A3A, 0xFF40C8C0, 0xFFE070A8};
    private static final String[] SYMBOLS = {"A", "B", "C", "D", "E", "F", "G", "H"};

    private final int[] cards;
    private final boolean[] matched = new boolean[SIZE * SIZE];
    private final List<Integer> clicks = new ArrayList<>();
    private final long start;
    private int first = -1;
    private int second = -1;
    private long mismatchAt = -1L;
    private int pairs = 0;
    private long endedAt = -1L;

    public MemoryGame(Random random) {
        cards = DuelGames.memoryDeck(random);
        start = Util.getMillis();
    }

    public static int width() {
        return SIZE * CARD + (SIZE - 1) * GAP;
    }

    private long elapsed() {
        return Util.getMillis() - start - INTRO;
    }

    public void tick() {
        if (endedAt >= 0) return;
        if (mismatchAt >= 0 && Util.getMillis() - mismatchAt >= REVEAL) {
            first = -1;
            second = -1;
            mismatchAt = -1L;
        }
        if (pairs == cards.length / 2 || elapsed() >= LIMIT) endedAt = Util.getMillis();
    }

    public boolean done() {
        return endedAt >= 0 && Util.getMillis() - endedAt > 800L;
    }

    public float score() {
        return pairs / (float) (cards.length / 2);
    }

    public int[] inputs() {
        return clicks.stream().mapToInt(Integer::intValue).toArray();
    }

    public void click(double mouseX, double mouseY, int left, int top) {
        if (endedAt >= 0 || elapsed() < 0 || mismatchAt >= 0) return;
        int column = (int) Math.floor((mouseX - left) / (CARD + GAP));
        int row = (int) Math.floor((mouseY - top) / (CARD + GAP));
        if (column < 0 || column >= SIZE || row < 0 || row >= SIZE) return;
        if (mouseX - left - column * (CARD + GAP) > CARD || mouseY - top - row * (CARD + GAP) > CARD) return;
        int index = row * SIZE + column;
        if (matched[index] || index == first) return;
        clicks.add(index);
        clicks.add((int) elapsed());
        Minecraft minecraft = Minecraft.getInstance();
        if (first < 0) {
            first = index;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f));
            return;
        }
        second = index;
        if (cards[first] == cards[second]) {
            matched[first] = true;
            matched[second] = true;
            pairs++;
            first = -1;
            second = -1;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, 1.4f));
        }
        else {
            mismatchAt = Util.getMillis();
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS, 0.7f));
        }
    }

    public void render(GuiGraphics graphics, Font font, int left, int top) {
        int size = width();
        MinigameDraw.panel(graphics, left - 8, top - 8, left + size + 8, top + size + 8);
        for (int i = 0; i < cards.length; i++) {
            int x = left + (i % SIZE) * (CARD + GAP);
            int y = top + (i / SIZE) * (CARD + GAP);
            boolean shown = matched[i] || i == first || i == second;
            graphics.fill(x - 1, y - 1, x + CARD + 1, y + CARD + 1, shown ? COLORS[cards[i]] : MinigameDraw.BORDER);
            graphics.fill(x, y, x + CARD, y + CARD, shown ? MinigameDraw.alpha(COLORS[cards[i]], matched[i] ? 0.45f : 0.85f) : 0xFF2A1A0C);
            if (shown) {
                graphics.pose().pushPose();
                graphics.pose().translate(x + CARD / 2f, y + CARD / 2f, 0);
                graphics.pose().scale(2f, 2f, 1f);
                graphics.drawCenteredString(font, SYMBOLS[cards[i]], 0, -4, 0xFFFFFFFF);
                graphics.pose().popPose();
            }
        }
        long remaining = endedAt >= 0 ? 0L : Math.max(0L, LIMIT - Math.max(0L, elapsed()));
        graphics.drawString(font, Component.translatable("lotmcraft.characteristic_passing.pairs", pairs, cards.length / 2), left, top + size + 14, MinigameDraw.TEXT);
        Component time = Component.translatable("lotmcraft.characteristic_passing.time", (remaining + 999L) / 1000L);
        graphics.drawString(font, time, left + size - font.width(time), top + size + 14, MinigameDraw.DIM);
    }
}
