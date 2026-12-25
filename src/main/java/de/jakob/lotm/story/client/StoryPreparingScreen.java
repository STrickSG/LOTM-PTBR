package de.jakob.lotm.story.client;

import com.mojang.math.Axis;
import de.jakob.lotm.story.network.StoryNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Shown while the story prepares the world ("prepare" in the story file): a slowly turning brass sigil, ash drifting
 * down, the current step with a progress bar, and rotating tips. It can't be closed; it fades out by itself when the
 * world is ready.
 */
@OnlyIn(Dist.CLIENT)
public final class StoryPreparingScreen extends Screen {

    private static final int ASH = 80;
    private static final long TIP_MS = 7000;

    private final long openedAt = System.currentTimeMillis();
    private long closingAt = -1;
    private float shownProgress;
    private final float[] ashX = new float[ASH], ashSpeed = new float[ASH], ashPhase = new float[ASH], ashSize = new float[ASH];

    public StoryPreparingScreen() {
        super(Component.translatable("story.lotmcraft.prepare.title"));
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < ASH; i++) {
            ashX[i] = r.nextFloat();
            ashSpeed[i] = 0.012f + r.nextFloat() * 0.03f;
            ashPhase[i] = r.nextFloat() * 1000f;
            ashSize[i] = r.nextFloat() < 0.25f ? 2 : 1;
        }
        StoryNetwork.Prepare p = StoryClient.prepare();
        if (p != null) shownProgress = p.progress();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (StoryClient.prepare() == null && closingAt < 0) closingAt = System.currentTimeMillis();
        if (closingAt > 0 && System.currentTimeMillis() - closingAt > 900) minecraft.setScreen(null);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // drawn in render()
    }

    private float alpha() {
        float in = StoryUi.ease((System.currentTimeMillis() - openedAt) / 600f);
        return Math.min(in, backgroundAlpha());
    }

    private float backgroundAlpha() {
        return closingAt < 0 ? 1f : Mth.clamp(1f - StoryUi.ease((System.currentTimeMillis() - closingAt) / 900f), 0f, 1f);
    }

    boolean coversGame() {
        return closingAt < 0;
    }

    private static int argb(float a, int rgb) {
        return (Math.round(Mth.clamp(a, 0f, 1f) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float a = alpha();
        float t = (System.currentTimeMillis() - openedAt) / 1000f;
        int w = width, h = height;
        StoryNetwork.Prepare p = StoryClient.prepare();
        float target = p == null ? 1f : p.progress();
        shownProgress += (target - shownProgress) * 0.08f;

        // Night-ink background with a faint warm glow behind the sigil.
        float bg = backgroundAlpha();
        g.fillGradient(0, 0, w, h, argb(bg, 0x0B0A10), argb(bg, 0x050408));
        int cx = w / 2, cy = Math.max(48, h / 2 - 46);
        for (int r = 70; r > 0; r -= 10) g.fill(cx - r * 2, cy - r, cx + r * 2, cy + r, argb(a * 0.012f, 0xE3C58B));

        renderAsh(g, t, a);
        renderSigil(g, cx, cy, t, a);

        // Title.
        Component title = p == null ? this.title : p.title();
        g.pose().pushPose();
        g.pose().translate(cx, cy + 50, 0);
        g.pose().scale(1.6f, 1.6f, 1f);
        StoryUi.text(g, font, title, -font.width(title) / 2, 0, argb(a, StoryUi.GOLD));
        g.pose().popPose();

        // Current step with a breathing ellipsis.
        if (p != null && !p.stage().getString().isEmpty()) {
            int dots = (int) (t * 2) % 4;
            Component stage = p.stage().copy().append(".".repeat(dots));
            int sw = font.width(p.stage()) + font.width("...");
            StoryUi.text(g, font, stage, cx - sw / 2, cy + 72, argb(a * 0.9f, StoryUi.PARCHMENT));
        }

        // Progress bar: brass frame, ember fill, a glint sliding along it.
        int bw = Math.min(260, w - 60), bx = cx - bw / 2, by = cy + 88;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 5, argb(a * 0.8f, 0x6E5634));
        g.fill(bx, by, bx + bw, by + 4, argb(a, 0x15110C));
        int fw = Math.round(bw * Mth.clamp(shownProgress, 0f, 1f));
        if (fw > 0) {
            g.fillGradient(bx, by, bx + fw, by + 4, argb(a, 0xE3C58B), argb(a, 0xA8743A));
            int gx = bx + (int) ((t * 90) % Math.max(1, fw + 30)) - 15;
            for (int k = 0; k < 12; k++) {
                int x = gx + k;
                if (x >= bx && x < bx + fw) g.fill(x, by, x + 1, by + 4, argb(a * (0.35f - Math.abs(k - 6) * 0.05f), 0xFFF3D6));
            }
            g.fill(bx + fw - 1, by - 1, bx + fw + 1, by + 5, argb(a * (0.6f + 0.4f * Mth.sin(t * 6)), 0xFFE7B0));
        }
        String pct = Math.round(Mth.clamp(shownProgress, 0f, 1f) * 100) + "%";
        StoryUi.text(g, font, Component.literal(pct), cx - font.width(pct) / 2, by + 9, argb(a * 0.7f, StoryUi.GOLD_DIM));

        // Tips, one at a time, cross-fading.
        List<Component> tips = p == null ? List.of() : p.tips();
        if (!tips.isEmpty()) {
            long ms = System.currentTimeMillis() - openedAt;
            int i = (int) ((ms / TIP_MS) % tips.size());
            float local = (ms % TIP_MS) / (float) TIP_MS;
            float ta = Math.min(StoryUi.ease(local * 6f), StoryUi.ease((1f - local) * 6f));
            List<FormattedCharSequence> lines = font.split(tips.get(i), Math.min(360, w - 40));
            int ty = Math.max(by + 26, h - 30 - lines.size() * 10); // below the bar and its percentage, above the hint
            for (FormattedCharSequence line : lines) {
                StoryUi.text(g, font, line, cx - font.width(line) / 2, ty, argb(a * ta * 0.85f, StoryUi.MUTED));
                ty += 10;
            }
        }
        Component hint = Component.translatable("story.lotmcraft.prepare.hint");
        StoryUi.text(g, font, hint, cx - font.width(hint) / 2, h - 16, argb(a * 0.45f, StoryUi.MUTED));
    }

    private void renderAsh(GuiGraphics g, float t, float a) {
        for (int i = 0; i < ASH; i++) {
            float y = ((ashPhase[i] + t * ashSpeed[i] * 100f) % (height + 20)) - 10;
            float x = ashX[i] * width + Mth.sin(t * 0.6f + ashPhase[i]) * 10f;
            float fade = 0.15f + 0.3f * (0.5f + 0.5f * Mth.sin(t + ashPhase[i]));
            int s = (int) ashSize[i];
            g.fill((int) x, (int) y, (int) x + s, (int) y + s, argb(a * fade, 0xC9C2B6));
        }
    }

    /** A brass sigil: a ring of ticks, a counter-turning ring of runes, a slowly turning hexagram, a pulsing core. */
    private void renderSigil(GuiGraphics g, int cx, int cy, float t, float a) {
        int gold = StoryUi.GOLD, dim = StoryUi.GOLD_DIM;
        // Outer ring of ticks.
        for (int i = 0; i < 48; i++) {
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(i * 7.5f + t * 8f));
            boolean major = i % 4 == 0;
            g.fill(-1, -40, 0, major ? -34 : -37, argb(a * (major ? 0.9f : 0.5f), major ? gold : dim));
            g.pose().popPose();
        }
        // Counter-turning ring of little diamonds ("runes").
        for (int i = 0; i < 12; i++) {
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(i * 30f - t * 14f));
            g.pose().translate(0, -28, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(45f));
            float pulse = 0.5f + 0.5f * Mth.sin(t * 2.2f + i * 0.9f);
            g.fill(-2, -2, 2, 2, argb(a * (0.35f + 0.5f * pulse), gold));
            g.pose().popPose();
        }
        // Hexagram: two triangles of thin bars.
        for (int tri = 0; tri < 2; tri++) {
            for (int side = 0; side < 3; side++) {
                g.pose().pushPose();
                g.pose().translate(cx, cy, 0);
                g.pose().mulPose(Axis.ZP.rotationDegrees(t * 6f + tri * 60f + side * 120f));
                g.pose().translate(0, 9, 0);
                g.fill(-16, 0, 16, 1, argb(a * 0.8f, tri == 0 ? gold : dim));
                g.pose().popPose();
            }
        }
        // Core: a pulsing lantern-light.
        float pulse = 0.5f + 0.5f * Mth.sin(t * 2.5f);
        for (int r = 7; r >= 1; r -= 2) {
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(45f + t * 20f));
            g.fill(-r, -r, r, r, argb(a * (0.08f + 0.18f * pulse) * (8 - r) / 7f, 0xFFE7B0));
            g.pose().popPose();
        }
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, argb(a, 0xFFF3D6));
    }
}
