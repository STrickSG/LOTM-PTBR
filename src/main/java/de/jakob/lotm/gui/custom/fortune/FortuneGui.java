package de.jakob.lotm.gui.custom.fortune;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class FortuneGui {
    public static final int GOLD = 0xFFE2BC5C;
    public static final int GOLD_DIM = 0xFF7A6230;
    public static final int CYAN = 0xFFC0F6FC;
    public static final int CYAN_DIM = 0xFF5FA8B4;
    public static final int TEXT = 0xFFE6F1F3;
    public static final int TEXT_DIM = 0xFF8EA6AE;
    public static final int TEXT_MUTED = 0xFF5E6B74;
    public static final int LUCK = 0xFF7FD99A;
    public static final int MISFORTUNE = 0xFFE27474;
    public static final int TRACK = 0xFF1A232D;
    public static final int WELL = 0xE00C1219;

    private static final int BG_TOP = 0xF2131B28;
    private static final int BG_BOTTOM = 0xF2070B12;
    private static final int FRAME_INNER = 0xFF24303C;
    private static final String ELLIPSIS = "…";

    private FortuneGui() {
    }

    public static void backdrop(GuiGraphics graphics, int width, int height) {
        graphics.fillGradient(0, 0, width, height, 0xA0050810, 0xC0000000);
    }

    public static void panel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x60000000);
        graphics.fillGradient(x, y, x + w, y + h, BG_TOP, BG_BOTTOM);
        graphics.renderOutline(x, y, w, h, GOLD_DIM);
        graphics.renderOutline(x + 2, y + 2, w - 4, h - 4, FRAME_INNER);
        corner(graphics, x, y, 1, 1);
        corner(graphics, x + w - 1, y, -1, 1);
        corner(graphics, x, y + h - 1, 1, -1);
        corner(graphics, x + w - 1, y + h - 1, -1, -1);
    }

    private static void corner(GuiGraphics graphics, int x, int y, int dx, int dy) {
        int x2 = x + dx * 7;
        int y2 = y + dy * 7;
        graphics.fill(Math.min(x, x2), y, Math.max(x, x2) + 1, y + 1, GOLD);
        graphics.fill(x, Math.min(y, y2), x + 1, Math.max(y, y2) + 1, GOLD);
        graphics.fill(x + dx * 2, y + dy * 2, x + dx * 2 + 1, y + dy * 2 + 1, GOLD);
    }

    public static void header(GuiGraphics graphics, Font font, Component title, int x, int y, int w) {
        int cx = x + w / 2;
        int tw = font.width(title);
        int lineY = y + 4;
        int leftEnd = cx - tw / 2 - 8;
        int rightStart = cx + tw / 2 + 8;
        if (leftEnd > x + 12) {
            graphics.fill(x + 12, lineY, leftEnd, lineY + 1, GOLD_DIM);
            diamond(graphics, x + 12, lineY, 2, GOLD);
            diamond(graphics, leftEnd, lineY, 1, GOLD);
        }
        if (rightStart < x + w - 12) {
            graphics.fill(rightStart, lineY, x + w - 12, lineY + 1, GOLD_DIM);
            diamond(graphics, x + w - 12, lineY, 2, GOLD);
            diamond(graphics, rightStart, lineY, 1, GOLD);
        }
        graphics.drawCenteredString(font, title, cx, y, GOLD);
    }

    public static void divider(GuiGraphics graphics, int x, int y, int w) {
        int cx = x + w / 2;
        graphics.fill(x, y, cx - 5, y + 1, 0x807A6230);
        graphics.fill(cx + 6, y, x + w, y + 1, 0x807A6230);
        diamond(graphics, cx, y, 2, GOLD_DIM);
    }

    public static void diamond(GuiGraphics graphics, int cx, int cy, int r, int color) {
        for (int i = -r; i <= r; i++) {
            int half = r - Math.abs(i);
            graphics.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, color);
        }
    }

    public static void disc(GuiGraphics graphics, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
            graphics.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    public static void ring(GuiGraphics graphics, int cx, int cy, int r, int color) {
        int steps = Math.max(24, (int) (Math.PI * 2 * r * 1.5));
        int lastX = Integer.MIN_VALUE, lastY = Integer.MIN_VALUE;
        for (int i = 0; i < steps; i++) {
            double angle = Math.PI * 2 * i / steps;
            int px = cx + (int) Math.round(Math.cos(angle) * r);
            int py = cy + (int) Math.round(Math.sin(angle) * r);
            if (px == lastX && py == lastY) continue;
            graphics.fill(px, py, px + 1, py + 1, color);
            lastX = px;
            lastY = py;
        }
    }

    public static void bar(GuiGraphics graphics, int x, int y, int w, int h, float progress, int color) {
        graphics.fill(x, y, x + w, y + h, TRACK);
        int filled = Math.round(w * Math.max(0f, Math.min(1f, progress)));
        if (filled > 0) graphics.fill(x, y, x + filled, y + h, color);
    }

    public static void well(GuiGraphics graphics, int x, int y, int w, int h, int accent) {
        graphics.fill(x, y, x + w, y + h, WELL);
        graphics.renderOutline(x, y, w, h, (accent & 0x00FFFFFF) | 0x50000000);
        graphics.fill(x, y, x + 2, y + h, accent);
    }

    public static void stat(GuiGraphics graphics, Font font, Component text, int x, int y, int w, int h, int accent) {
        well(graphics, x, y, w, h, accent);
        drawFitted(graphics, font, text, x + w / 2 + 1, y + (h - 8) / 2, w - 10, accent, true);
    }

    public static boolean fits(Font font, Component text, int maxWidth) {
        return font.width(text) <= maxWidth;
    }

    public static void drawFitted(GuiGraphics graphics, Font font, Component text, int x, int y, int maxWidth, int color, boolean centered) {
        if (fits(font, text, maxWidth)) {
            if (centered) graphics.drawCenteredString(font, text, x, y, color);
            else graphics.drawString(font, text, x, y, color, true);
            return;
        }
        String shown = font.plainSubstrByWidth(text.getString(), Math.max(0, maxWidth - font.width(ELLIPSIS))) + ELLIPSIS;
        if (centered) graphics.drawCenteredString(font, shown, x, y, color);
        else graphics.drawString(font, shown, x, y, color, true);
    }

    public static int alpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
}
