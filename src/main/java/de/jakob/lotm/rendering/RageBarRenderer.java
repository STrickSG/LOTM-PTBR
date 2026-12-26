package de.jakob.lotm.rendering;

import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class RageBarRenderer {
    public static final int WIDTH = 8;
    public static final int GAP = 3;
    private static final int BORDER = 0xFF2A120C;
    private static final int TRACK = 0xE0140806;
    private static final int LOW = 0xFFB0301A;
    private static final int HIGH = 0xFFFF8A2A;
    private static final int FULL = 0xFFFFD27A;
    private static final int TICK = 0x60000000;

    private RageBarRenderer() {
    }

    public static boolean visible(Minecraft mc) {
        if (mc.player == null) return false;
        return "tyrant".equals(ClientBeyonderCache.getPathway(mc.player.getUUID()))
                && ClientBeyonderCache.getSequence(mc.player.getUUID()) <= 8;
    }

    public static int space(Minecraft mc) {
        return visible(mc) ? WIDTH + GAP : 0;
    }

    public static void render(GuiGraphics g, int x, int y, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (!visible(mc)) return;
        int max = Math.max(1, RageHandler.cap(ClientBeyonderCache.getSequence(mc.player.getUUID())));
        int rage = Math.max(0, Math.min(max, RageHandler.clientRage));
        boolean full = rage >= max;

        if (full) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(Util.getMillis() / 160.0);
            int alpha = (int) (0x40 + 0x70 * pulse);
            g.fill(x - 2, y - 2, x + WIDTH + 2, y + height + 2, (alpha << 24) | 0xFF8A2A);
        }
        g.fill(x, y, x + WIDTH, y + height, BORDER);
        g.fill(x + 1, y + 1, x + WIDTH - 1, y + height - 1, TRACK);

        int inner = height - 2;
        int filled = Math.round(inner * rage / (float) max);
        if (filled > 0) {
            int top = y + 1 + inner - filled;
            g.fillGradient(x + 1, top, x + WIDTH - 1, y + height - 1, full ? FULL : HIGH, LOW);
            g.fill(x + 1, top, x + WIDTH - 1, top + 1, 0xC0FFFFFF);
            g.fill(x + 2, top + 1, x + 3, y + height - 2, 0x40FFFFFF);
        }
        for (int quarter = 1; quarter < max * 4 / RageHandler.THRESHOLD; quarter++) {
            int tick = y + 1 + inner - Math.round(inner * quarter * (RageHandler.THRESHOLD / 4) / (float) max);
            g.fill(x + 1, tick, x + WIDTH - 1, tick + 1, TICK);
        }
        for (int step = RageHandler.THRESHOLD; step < max; step += RageHandler.THRESHOLD) {
            int line = y + 1 + inner - Math.round(inner * step / (float) max);
            g.fill(x - 1, line, x + WIDTH + 1, line + 1, 0xE0FFFFFF);
        }
    }
}
