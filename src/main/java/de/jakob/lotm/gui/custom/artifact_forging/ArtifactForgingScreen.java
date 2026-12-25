package de.jakob.lotm.gui.custom.artifact_forging;

import de.jakob.lotm.beyonders.artifacts.ArtifactForging;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toServer.ArtifactForgingResultPacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.Random;

public class ArtifactForgingScreen extends Screen {
    private enum Phase { RHYTHM, HEAT, DONE }

    private static final int CIRCLES = 12;
    private static final long INTRO = 1500L;
    private static final long INTERVAL = 750L;
    private static final long APPROACH = 1000L;
    private static final long LATE = 250L;
    private static final int RADIUS = 14;
    private static final int AREA_W = 260;
    private static final int AREA_H = 150;

    private static final int STRIKES = 5;
    private static final int BAR_W = 220;
    private static final int BAR_H = 14;
    private static final float ZONE = 0.14f;
    private static final float MARGIN = 0.07f;
    private static final long STRIKE_PAUSE = 450L;

    private static final int COLOR_PANEL = 0xC0100C08;
    private static final int COLOR_BORDER = 0xFFB08A4A;
    private static final int COLOR_TEXT = 0xFFE8CF94;
    private static final int COLOR_DIM = 0xFF8C8672;
    private static final int COLOR_CIRCLE = 0xFFD9A94F;
    private static final int COLOR_RING = 0xFFF4D58A;
    private static final int COLOR_GREEN = 0xFF55C255;
    private static final int COLOR_YELLOW = 0xFFD8C040;
    private static final int COLOR_BAR = 0xFF5A2A18;
    private static final int COLOR_CURSOR = 0xFFFFFFFF;

    private final float[] circleX = new float[CIRCLES];
    private final float[] circleY = new float[CIRCLES];
    private final float[] circleScore = new float[CIRCLES];
    private final boolean[] circleDone = new boolean[CIRCLES];
    private final int[] hitDelta = new int[CIRCLES];
    private final int[] strikeElapsed = new int[STRIKES];
    private final float[] zoneCenter = new float[STRIKES];

    private Phase phase = Phase.RHYTHM;
    private long phaseStart;
    private int strike = 0;
    private float heatTotal = 0f;
    private long lastStrikeAt = -1L;
    private float lastStrikeScore = 0f;
    private float lastStrikeCursor = 0f;
    private long cursorOffset = 0L;

    private String judgement = "";
    private int judgementColor = COLOR_TEXT;
    private float judgementX;
    private float judgementY;
    private long judgementAt = -1L;

    private float rhythm = 0f;
    private float heat = 0f;
    private boolean sent = false;
    private long doneAt;
    private final float threshold;

    public ArtifactForgingScreen(long seed, float threshold) {
        super(Component.translatable("lotmcraft.artifact_forging.title"));
        this.threshold = threshold;
        Random random = new Random(seed);
        for (int i = 0; i < CIRCLES; i++) {
            circleX[i] = RADIUS + random.nextFloat() * (AREA_W - RADIUS * 2);
            circleY[i] = RADIUS + random.nextFloat() * (AREA_H - RADIUS * 2);
        }
        for (int i = 0; i < STRIKES; i++) zoneCenter[i] = 0.15f + random.nextFloat() * 0.7f;
        Arrays.fill(hitDelta, Integer.MAX_VALUE);
        phaseStart = Util.getMillis();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private long now() {
        return Util.getMillis();
    }

    private long hitTime(int index) {
        return phaseStart + INTRO + index * INTERVAL;
    }

    private int areaLeft() {
        return (width - AREA_W) / 2;
    }

    private int areaTop() {
        return (height - AREA_H) / 2;
    }

    private void play(float pitch) {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, pitch));
    }

    private void judge(int index, float score) {
        circleDone[index] = true;
        circleScore[index] = score;
        judgement = score >= 1f ? "300" : score >= 0.66f ? "100" : score > 0f ? "50" : "X";
        judgementColor = score >= 1f ? COLOR_RING : score >= 0.66f ? COLOR_GREEN : score > 0f ? COLOR_YELLOW : 0xFFE05050;
        judgementX = circleX[index];
        judgementY = circleY[index];
        judgementAt = now();
    }

    private void tickRhythm() {
        long now = now();
        boolean all = true;
        for (int i = 0; i < CIRCLES; i++) {
            if (!circleDone[i] && now > hitTime(i) + LATE) judge(i, 0f);
            all &= circleDone[i];
        }
        if (!all || now < hitTime(CIRCLES - 1) + LATE + 400L) return;
        float total = 0f;
        for (float score : circleScore) total += score;
        rhythm = total / CIRCLES;
        phase = Phase.HEAT;
        phaseStart = now;
        cursorOffset = 0L;
    }

    private long elapsed() {
        return now() - phaseStart - INTRO - cursorOffset;
    }

    private float cursor() {
        return ArtifactForging.cursor(elapsed(), strike);
    }

    private boolean heatReady() {
        long now = now();
        return now >= phaseStart + INTRO && (lastStrikeAt < 0 || now - lastStrikeAt >= STRIKE_PAUSE);
    }

    private void strike() {
        if (phase != Phase.HEAT || strike >= STRIKES || !heatReady()) return;
        long elapsed = elapsed();
        strikeElapsed[strike] = (int) Math.max(0L, elapsed);
        float position = ArtifactForging.cursor(elapsed, strike);
        float score = ArtifactForging.strikeScore(position, zoneCenter[strike]);
        heatTotal += score;
        lastStrikeScore = score;
        lastStrikeCursor = position;
        lastStrikeAt = now();
        play(score >= 1f ? 1.6f : score > 0f ? 1.1f : 0.6f);
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_USE, 1.2f, 0.3f));
        strike++;
        cursorOffset = lastStrikeAt + STRIKE_PAUSE - phaseStart - INTRO;
        if (strike >= STRIKES) {
            heat = heatTotal / STRIKES;
            phase = Phase.DONE;
            doneAt = now();
            send();
        }
    }

    private void send() {
        if (sent) return;
        sent = true;
        PacketHandler.sendToServer(new ArtifactForgingResultPacket(hitDelta, strikeElapsed));
    }

    @Override
    public void tick() {
        super.tick();
        if (phase == Phase.RHYTHM) tickRhythm();
        if (phase == Phase.DONE && now() - doneAt > 1800L) onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (phase == Phase.HEAT) {
            strike();
            return true;
        }
        if (phase != Phase.RHYTHM) return true;
        long now = now();
        for (int i = 0; i < CIRCLES; i++) {
            if (circleDone[i]) continue;
            long delta = now - hitTime(i);
            if (delta < -400L) break;
            double dx = mouseX - (areaLeft() + circleX[i]);
            double dy = mouseY - (areaTop() + circleY[i]);
            if (dx * dx + dy * dy > RADIUS * RADIUS) break;
            hitDelta[i] = (int) delta;
            float score = ArtifactForging.hitScore(delta);
            judge(i, score);
            play(score > 0f ? 1.4f : 0.6f);
            break;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (phase == Phase.HEAT && keyCode == GLFW.GLFW_KEY_SPACE) {
            strike();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        super.removed();
        send();
    }

    private void disc(GuiGraphics graphics, float cx, float cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.sqrt(radius * radius - dy * dy);
            graphics.fill(Math.round(cx) - half, Math.round(cy) + dy, Math.round(cx) + half + 1, Math.round(cy) + dy + 1, color);
        }
    }

    private void ring(GuiGraphics graphics, float cx, float cy, float radius, int color) {
        int points = Math.max(24, (int) (radius * 3));
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            int x = Math.round(cx + (float) Math.cos(angle) * radius);
            int y = Math.round(cy + (float) Math.sin(angle) * radius);
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    private void panel(GuiGraphics graphics, int left, int top, int right, int bottom) {
        graphics.fill(left - 1, top - 1, right + 1, bottom + 1, COLOR_BORDER);
        graphics.fill(left, top, right, bottom, COLOR_PANEL);
    }

    private static int alpha(int color, float alpha) {
        return (Mth.clamp((int) (alpha * 255), 0, 255) << 24) | (color & 0xFFFFFF);
    }

    private void renderRhythm(GuiGraphics graphics) {
        int left = areaLeft();
        int top = areaTop();
        panel(graphics, left - 8, top - 8, left + AREA_W + 8, top + AREA_H + 8);
        long now = now();
        for (int i = CIRCLES - 1; i >= 0; i--) {
            if (circleDone[i]) continue;
            long until = hitTime(i) - now;
            if (until > APPROACH) continue;
            float cx = left + circleX[i];
            float cy = top + circleY[i];
            float fade = Mth.clamp(1f - until / (float) APPROACH, 0f, 1f);
            disc(graphics, cx, cy, RADIUS, alpha(COLOR_CIRCLE, 0.35f + fade * 0.6f));
            disc(graphics, cx, cy, RADIUS - 3, alpha(0x2A1A0C, 0.9f));
            graphics.drawCenteredString(font, String.valueOf(i + 1), Math.round(cx), Math.round(cy) - 4, COLOR_TEXT);
            if (until > 0) ring(graphics, cx, cy, RADIUS + RADIUS * 2f * until / APPROACH, alpha(COLOR_RING, fade));
        }
        if (judgementAt >= 0 && now - judgementAt < 450L) {
            graphics.drawCenteredString(font, judgement, Math.round(left + judgementX), Math.round(top + judgementY) - 4, judgementColor);
        }
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.artifact_forging.rhythm"), width / 2, top - 30, COLOR_TEXT);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.artifact_forging.rhythm_hint"), width / 2, top + AREA_H + 16, COLOR_DIM);
    }

    private void renderHeat(GuiGraphics graphics) {
        int left = (width - BAR_W) / 2;
        int top = height / 2 - BAR_H / 2;
        panel(graphics, left - 12, top - 40, left + BAR_W + 12, top + BAR_H + 40);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.artifact_forging.heat"), width / 2, top - 54, COLOR_TEXT);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.artifact_forging.strikes", Math.min(strike + 1, STRIKES), STRIKES), width / 2, top - 30, COLOR_DIM);
        graphics.fill(left, top, left + BAR_W, top + BAR_H, COLOR_BAR);
        if (strike < STRIKES) {
            float center = zoneCenter[strike];
            int yellowLeft = left + Math.round((center - ZONE / 2 - MARGIN) * BAR_W);
            int yellowRight = left + Math.round((center + ZONE / 2 + MARGIN) * BAR_W);
            int greenLeft = left + Math.round((center - ZONE / 2) * BAR_W);
            int greenRight = left + Math.round((center + ZONE / 2) * BAR_W);
            graphics.fill(Math.max(left, yellowLeft), top, Math.min(left + BAR_W, yellowRight), top + BAR_H, COLOR_YELLOW);
            graphics.fill(Math.max(left, greenLeft), top, Math.min(left + BAR_W, greenRight), top + BAR_H, COLOR_GREEN);
        }
        long now = now();
        boolean flashing = lastStrikeAt >= 0 && now - lastStrikeAt < STRIKE_PAUSE;
        float position = flashing ? lastStrikeCursor : cursor();
        int x = left + Math.round(position * BAR_W);
        graphics.fill(x - 1, top - 4, x + 2, top + BAR_H + 4, COLOR_CURSOR);
        if (flashing) {
            String text = lastStrikeScore >= 1f ? "+" : lastStrikeScore > 0f ? "~" : "X";
            int color = lastStrikeScore >= 1f ? COLOR_GREEN : lastStrikeScore > 0f ? COLOR_YELLOW : 0xFFE05050;
            graphics.drawCenteredString(font, text, x, top + BAR_H + 8, color);
        }
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.artifact_forging.heat_hint"), width / 2, top + BAR_H + 24, COLOR_DIM);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.artifact_forging.score", Math.round(rhythm * 100)), width / 2, top - 18, COLOR_DIM);
    }

    private void renderDone(GuiGraphics graphics) {
        int top = height / 2 - 30;
        panel(graphics, width / 2 - 110, top, width / 2 + 110, top + 60);
        boolean success = rhythm >= threshold && heat >= threshold;
        graphics.drawCenteredString(font, Component.translatable(success ? "lotmcraft.artifact_forging.done_success" : "lotmcraft.artifact_forging.done_failed"),
                width / 2, top + 10, success ? COLOR_GREEN : 0xFFE05050);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.artifact_forging.result", Math.round(rhythm * 100), Math.round(heat * 100)), width / 2, top + 28, COLOR_TEXT);
        graphics.drawCenteredString(font, Component.translatable("lotmcraft.artifact_forging.threshold", Math.round(threshold * 100)), width / 2, top + 42, COLOR_DIM);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        switch (phase) {
            case RHYTHM -> renderRhythm(graphics);
            case HEAT -> renderHeat(graphics);
            case DONE -> renderDone(graphics);
        }
    }
}
