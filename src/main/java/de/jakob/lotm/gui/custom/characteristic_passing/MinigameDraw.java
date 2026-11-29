package de.jakob.lotm.gui.custom.characteristic_passing;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class MinigameDraw {
    public static final int PANEL = 0xC0100C08;
    public static final int BORDER = 0xFFB08A4A;
    public static final int TEXT = 0xFFE8CF94;
    public static final int DIM = 0xFF8C8672;
    public static final int GOLD = 0xFFF4D58A;
    public static final int ACCENT = 0xFFD9A94F;
    public static final int GREEN = 0xFF55C255;
    public static final int YELLOW = 0xFFD8C040;
    public static final int RED = 0xFFE05050;

    private MinigameDraw() {
    }

    public static void panel(GuiGraphics graphics, int left, int top, int right, int bottom) {
        graphics.fill(left - 1, top - 1, right + 1, bottom + 1, BORDER);
        graphics.fill(left, top, right, bottom, PANEL);
    }

    public static void disc(GuiGraphics graphics, float cx, float cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.sqrt(radius * radius - dy * dy);
            graphics.fill(Math.round(cx) - half, Math.round(cy) + dy, Math.round(cx) + half + 1, Math.round(cy) + dy + 1, color);
        }
    }

    public static void ring(GuiGraphics graphics, float cx, float cy, float radius, int color) {
        int points = Math.max(24, (int) (radius * 3));
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            int x = Math.round(cx + (float) Math.cos(angle) * radius);
            int y = Math.round(cy + (float) Math.sin(angle) * radius);
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    public static int alpha(int color, float alpha) {
        return (Mth.clamp((int) (alpha * 255), 0, 255) << 24) | (color & 0xFFFFFF);
    }
}
