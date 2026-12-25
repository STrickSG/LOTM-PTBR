package de.jakob.lotm.gui.custom.characteristic_passing;

import de.jakob.lotm.beyonders.characteristic_passing.DuelGames;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.Arrays;
import java.util.Random;

public class RhythmGame {
    public static final int AREA_W = 260;
    public static final int AREA_H = 150;
    private static final int CIRCLES = 14;
    private static final long INTRO = 1500L;
    private static final long INTERVAL = 700L;
    private static final long APPROACH = 950L;
    private static final long LATE = 250L;
    private static final int RADIUS = 14;

    private final float[] circleX = new float[CIRCLES];
    private final float[] circleY = new float[CIRCLES];
    private final float[] circleScore = new float[CIRCLES];
    private final boolean[] circleDone = new boolean[CIRCLES];
    private final long[] circleDelta = new long[CIRCLES];
    private final long start;

    private String judgement = "";
    private int judgementColor = MinigameDraw.TEXT;
    private float judgementX;
    private float judgementY;
    private long judgementAt = -1L;

    public RhythmGame(Random random) {
        for (int i = 0; i < CIRCLES; i++) {
            circleX[i] = RADIUS + random.nextFloat() * (AREA_W - RADIUS * 2);
            circleY[i] = RADIUS + random.nextFloat() * (AREA_H - RADIUS * 2);
        }
        Arrays.fill(circleDelta, Long.MAX_VALUE);
        start = Util.getMillis();
    }

    private long hitTime(int index) {
        return start + INTRO + index * INTERVAL;
    }

    private void judge(int index, float score) {
        circleDone[index] = true;
        circleScore[index] = score;
        judgement = score >= 1f ? "300" : score >= 0.66f ? "100" : score > 0f ? "50" : "X";
        judgementColor = score >= 1f ? MinigameDraw.GOLD : score >= 0.66f ? MinigameDraw.GREEN : score > 0f ? MinigameDraw.YELLOW : MinigameDraw.RED;
        judgementX = circleX[index];
        judgementY = circleY[index];
        judgementAt = Util.getMillis();
    }

    public void tick() {
        long now = Util.getMillis();
        for (int i = 0; i < CIRCLES; i++) {
            if (!circleDone[i] && now > hitTime(i) + LATE) judge(i, 0f);
        }
    }

    public boolean done() {
        for (boolean value : circleDone) if (!value) return false;
        return Util.getMillis() > hitTime(CIRCLES - 1) + LATE + 400L;
    }

    public float score() {
        float total = 0f;
        for (float value : circleScore) total += value;
        return total / CIRCLES;
    }

    public long[] inputs() {
        return circleDelta.clone();
    }

    public void click(double mouseX, double mouseY, int left, int top) {
        long now = Util.getMillis();
        for (int i = 0; i < CIRCLES; i++) {
            if (circleDone[i]) continue;
            long delta = now - hitTime(i);
            if (delta < -400L) return;
            double dx = mouseX - (left + circleX[i]);
            double dy = mouseY - (top + circleY[i]);
            if (dx * dx + dy * dy > RADIUS * RADIUS) return;
            float score = DuelGames.hitScore(delta);
            circleDelta[i] = delta;
            judge(i, score);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, score > 0f ? 1.4f : 0.6f));
            return;
        }
    }

    public void render(GuiGraphics graphics, Font font, int left, int top) {
        MinigameDraw.panel(graphics, left - 8, top - 8, left + AREA_W + 8, top + AREA_H + 8);
        long now = Util.getMillis();
        for (int i = CIRCLES - 1; i >= 0; i--) {
            if (circleDone[i]) continue;
            long until = hitTime(i) - now;
            if (until > APPROACH) continue;
            float cx = left + circleX[i];
            float cy = top + circleY[i];
            float fade = Mth.clamp(1f - until / (float) APPROACH, 0f, 1f);
            MinigameDraw.disc(graphics, cx, cy, RADIUS, MinigameDraw.alpha(MinigameDraw.ACCENT, 0.35f + fade * 0.6f));
            MinigameDraw.disc(graphics, cx, cy, RADIUS - 3, MinigameDraw.alpha(0x2A1A0C, 0.9f));
            graphics.drawCenteredString(font, String.valueOf(i + 1), Math.round(cx), Math.round(cy) - 4, MinigameDraw.TEXT);
            if (until > 0) MinigameDraw.ring(graphics, cx, cy, RADIUS + RADIUS * 2f * until / APPROACH, MinigameDraw.alpha(MinigameDraw.GOLD, fade));
        }
        if (judgementAt >= 0 && now - judgementAt < 450L) {
            graphics.drawCenteredString(font, judgement, Math.round(left + judgementX), Math.round(top + judgementY) - 4, judgementColor);
        }
    }
}
