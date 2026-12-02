package de.jakob.lotm.gui.custom.introspect;

import com.mojang.blaze3d.systems.RenderSystem;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientCorruptionCache;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class CharListTabPanel {

    public static final int WIDTH = 140;
    public static final int HEIGHT = 240;

    private static final int FIRST_SEQ = 9, LAST_SEQ = 1;
    private static final int COLS = FIRST_SEQ - LAST_SEQ + 1;
    private static final int BLOCK_H = 36;
    private static final int LIST_Y = 20;
    private static final int VISIBLE_BLOCKS = 5;

    private static final int TEXT_HEADING = 0xFFF4D58A;
    private static final int TEXT_BODY = 0xFFD8D0BC;
    private static final int TEXT_DIM = 0xFF8C8672;
    private static final int GREEN = 0xFF6FD67A;
    private static final int RULE = 0x66D9A94F;
    private static final ResourceLocation SPR_DRAWER = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "introspect/drawer");
    private static final ResourceLocation SPR_COUNTER = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "introspect/counter_plate");

    private int scroll = 0;
    private static Map<String, int[]> rows() {
        Map<String, int[]> rows = new LinkedHashMap<>();
        Player player = Minecraft.getInstance().player;
        if (player == null) return rows;

        String current = BeyonderData.getPathway(player, true);
        int[] live = BeyonderData.getCharStacks(player);
        String[] history = BeyonderData.getPathwayHistory(player);
        boolean hasAnyHistory = false;
        for (String h : history)
            if (h != null && !h.isEmpty()) {
                hasAnyHistory = true;
                break;
            }
        Map<String, int[]> adjacent = new LinkedHashMap<>();
        Map<String, int[]> nonAdjacent = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : ClientCorruptionCache.getNonAdjChars().entrySet()) {
            boolean na = entry.getKey().startsWith("!");
            String key = na ? entry.getKey().substring(1) : entry.getKey();
            int split = key.lastIndexOf(':');
            if (split < 0) continue;
            int seq = Integer.parseInt(key.substring(split + 1));
            if (seq < 0 || seq > 10) continue;
            (na ? nonAdjacent : adjacent).computeIfAbsent(key.substring(0, split), k -> new int[11])[seq] += entry.getValue();
        }
        List<String> order = new ArrayList<>();
        for (int i = history.length - 1; i >= 0; i--) {
            if (history[i] != null && !history[i].isEmpty() && !order.contains(history[i])) order.add(history[i]);
        }
        if (!current.isEmpty() && !current.equals("none") && !order.contains(current)) order.addFirst(current);
        for (String pathway : adjacent.keySet()) if (!order.contains(pathway)) order.add(pathway);
        for (String pathway : order) {
            int[] row = new int[11];
            for (int i = 0; live != null && i < row.length && i < live.length; i++) {
                boolean heldHere = i < history.length && pathway.equals(history[i]);
                boolean legacy = !hasAnyHistory && pathway.equals(current);
                if (heldHere || legacy) row[i] += live[i];
            }
            int[] kept = adjacent.get(pathway);
            for (int i = 0; kept != null && i < row.length && i < kept.length; i++) row[i] += kept[i];
            rows.put(pathway, row);
        }
        for (Map.Entry<String, int[]> e : nonAdjacent.entrySet()) {
            int[] row = rows.computeIfAbsent(e.getKey(), k -> new int[11]);
            for (int i = 0; i < 11; i++) {
                int v = e.getValue()[i];
                if (v > 0) row[i] += v + (row[i] == 0 ? 1 : 0);
            }
        }
        return rows;
    }
    private static int slotState(String pathway, int seq, int ownSeq, String[] history, boolean hasHistory) {
        if (!hasHistory || seq < ownSeq) return 0;
        if (ownSeq == 0 && !isNonAdjacent(pathway)) return 1;
        return seq < history.length && pathway.equals(history[seq]) ? 1 : 2;
    }
    private static void drawGold(GuiGraphics g, int x, int y, int w, int h) {
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 350.0);
        int glow = (0x30 + (int) (0x30 * pulse)) << 24 | 0xFFC83C;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, glow);
        g.fill(x, y, x + w, y + h, 0x77FFD25A);
        g.fill(x, y, x + w, y + 1, 0xFFFFE08A);
        g.fill(x, y + h - 1, x + w, y + h, 0xFFB8862B);
    }
    private static void drawRed(GuiGraphics g, int x, int y, int w, int h) {
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 300.0 + x * 0.3);
        int glow = (0x30 + (int) (0x38 * pulse)) << 24 | 0xFF2A2A;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, glow);
        g.fill(x, y, x + w, y + h, 0x77B01818);
        g.fill(x, y, x + w, y + 1, 0xFFFF6B6B);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF7A1010);
    }
    private static String role(String pathway, String original, String current) {
        String text = pathway.equals(original) ? "Original" : "adj";
        if (isNonAdjacent(pathway)) text = "non-adj";
        return pathway.equals(current) ? text + ", Current" : text;
    }
    private static boolean isNonAdjacent(String pathway) {
        for (String key : ClientCorruptionCache.getNonAdjChars().keySet()) {
            if (key.startsWith("!" + pathway + ":")) return true;
        }
        return false;
    }

    public void render(GuiGraphics g, Font font, int px, int py, int mouseX, int mouseY) {
        List<Map.Entry<String, int[]>> rows = new ArrayList<>(rows().entrySet());
        scroll = Math.max(0, Math.min(Math.max(0, rows.size() - VISIBLE_BLOCKS), scroll));
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.blitSprite(SPR_DRAWER, px, py, WIDTH, HEIGHT);
        g.drawString(font, Component.literal("Characteristics list").withStyle(ChatFormatting.BOLD), px + 5, py + 5, TEXT_HEADING, true);
        g.fill(px + 4, py + 14, px + WIDTH - 4, py + 15, RULE);
        if (rows.isEmpty()) {
            String none = "No characteristics";
            g.drawString(font, none, px + (WIDTH - font.width(none)) / 2, py + LIST_Y + 20, TEXT_DIM, false);
            return;
        }
        Player localPlayer = Minecraft.getInstance().player;
        int ownSeq = localPlayer == null ? 10 : BeyonderData.getSequence(localPlayer);
        String[] history = localPlayer == null ? new String[10] : BeyonderData.getPathwayHistory(localPlayer);
        boolean hasHistory = false;
        for (String h : history) if (h != null && !h.isEmpty()) hasHistory = true;

        String original = "";
        for (int k = history.length - 1; k >= 0; k--) {
            if (history[k] != null && !history[k].isEmpty()) { original = history[k]; break; }
        }
        String nowPathway = localPlayer == null ? "" : BeyonderData.getPathway(localPlayer, true);

        int cell = (WIDTH - 10) / COLS;
        int x0 = px + 5 + ((WIDTH - 10) - cell * COLS) / 2;
        int y = py + LIST_Y;
        for (int i = scroll; i < Math.min(rows.size(), scroll + VISIBLE_BLOCKS); i++) {
            Map.Entry<String, int[]> row = rows.get(i);
            boolean own = i == 0;
            g.blitSprite(SPR_COUNTER, px + 4, y, WIDTH - 8, BLOCK_H - 4);
            String title = CorruptionMeterRenderer.pathwayName(row.getKey()) + "  (" + role(row.getKey(), original, nowPathway) + ")";
            g.drawString(font, font.plainSubstrByWidth(title, WIDTH - 16), px + 8, y + 3, own ? TEXT_HEADING : TEXT_BODY, true);
            for (int c = 0; c < COLS; c++) {
                int seq = FIRST_SEQ - c;
                int cx = x0 + c * cell;
                int state = slotState(row.getKey(), seq, ownSeq, history, hasHistory);
                if (state == 1) drawGold(g, cx + 1, y + 11, cell - 2, 21);
                else if (state == 2) drawRed(g, cx + 1, y + 11, cell - 2, 21);

                String header = String.valueOf(seq);
                g.drawString(font, header, cx + (cell - font.width(header)) / 2, y + 13, state == 1 ? 0xFFFFF3C4 : state == 2 ? 0xFFFFC4C4 : TEXT_DIM, false);
                int count = row.getValue()[seq];
                String text = count > 0 ? String.valueOf(count - 1) : "-";
                int color = count > 0 ? (state == 2 ? 0xFFFFD0D0 : GREEN) : (state == 1 ? 0xFFE6D08A : state == 2 ? 0xFFE89A9A : TEXT_DIM);
                g.drawString(font, text, cx + (cell - font.width(text)) / 2, y + 23, color, false);
            }
            y += BLOCK_H;
        }
        if (rows.size() > VISIBLE_BLOCKS) {
            String hint = (scroll + 1) + "-" + Math.min(rows.size(), scroll + VISIBLE_BLOCKS) + "/" + rows.size();
            g.drawString(font, hint, px + WIDTH - font.width(hint) - 5, py + 5, TEXT_DIM, false);
        }
    }
    public boolean mouseScrolled(double mx, double my, int px, int py, double scrollY) {
        if (mx < px || mx > px + WIDTH || my < py || my > py + HEIGHT) return false;
        int maxScroll = Math.max(0, rows().size() - VISIBLE_BLOCKS);
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(scrollY)));
        return true;
    }
}