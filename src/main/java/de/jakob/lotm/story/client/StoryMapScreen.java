package de.jakob.lotm.story.client;

import com.mojang.math.Axis;
import de.jakob.lotm.story.network.StoryView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class StoryMapScreen extends Screen {

    private static final int PAPER = 0xFFE6D6B4, PAPER_DARK = 0xFFD2BE96, GRID = 0x22553A1E, INK = 0xFF3B2A1A,
            INK_SOFT = 0xAA3B2A1A, ROAD = 0xFF9A7448, ROAD_EDGE = 0x557A5530, OBJECTIVE = 0xFFC9962C, QUEST = 0xFFA4412F, PLACE = 0xFF3B4A5C;
    private static final int LIST_W = 150;

    private double centerX, centerZ;
    private double scale = 1; // pixels per block
    private boolean fitted;
    private boolean dragging;
    private int hovered = -1;
    private final List<int[]> pendingLabels = new ArrayList<>();

    public StoryMapScreen() {
        super(Component.translatable("story.lotmcraft.map.title"));
    }

    private int panelX() { return 14; }
    private int panelY() { return 14; }
    private int panelW() { return width - 28; }
    private int panelH() { return height - 28; }
    private int mapX() { return panelX() + 10; }
    private int mapY() { return panelY() + 26; }
    private int mapW() { return panelW() - 20 - (showList() ? LIST_W + 8 : 0); }
    private int mapH() { return panelH() - 26 - 30; }
    private boolean showList() { return panelW() > 360; }

    private List<StoryView.WaypointView> waypoints() {
        Player p = Minecraft.getInstance().player;
        String dim = p == null ? "" : p.level().dimension().location().toString();
        List<StoryView.WaypointView> out = new ArrayList<>();
        for (StoryView.WaypointView w : StoryClient.view().waypoints()) if (w.dimension().equals(dim)) out.add(w);
        out.sort((a, b) -> a.kind() != b.kind() ? Integer.compare(a.kind(), b.kind()) : Double.compare(dist(a), dist(b)));
        return out;
    }

    private static double dist(StoryView.WaypointView w) {
        Player p = Minecraft.getInstance().player;
        return p == null ? 0 : Math.sqrt(Mth.square(w.x() - p.getX()) + Mth.square(w.z() - p.getZ()));
    }

    @Override
    protected void init() {
        int by = panelY() + panelH() - 24;
        addRenderableWidget(new StoryButton(panelX() + panelW() - 10 - 84, by, 84, 17, CommonComponents.GUI_DONE, null, this::onClose));
        addRenderableWidget(new StoryButton(panelX() + panelW() - 10 - 84 - 6 - 96, by, 96, 17,
                Component.translatable("story.lotmcraft.map.center"), null, this::centerOnPlayer));
        addRenderableWidget(new StoryButton(panelX() + panelW() - 10 - 84 - 6 - 96 - 6 - 96, by, 96, 17,
                Component.translatable("story.lotmcraft.map.fit"), null, this::fitAll));
        if (!fitted) {
            fitAll();
            fitted = true;
        }
    }

    private void fitAll() {
        Player p = Minecraft.getInstance().player;
        if (p == null) return;
        double minX = p.getX(), maxX = p.getX(), minZ = p.getZ(), maxZ = p.getZ();
        for (StoryView.WaypointView w : waypoints()) {
            if (w.kind() == StoryView.WAYPOINT_PLACE && dist(w) > 1500) continue;
            minX = Math.min(minX, w.x()); maxX = Math.max(maxX, w.x());
            minZ = Math.min(minZ, w.z()); maxZ = Math.max(maxZ, w.z());
        }
        centerX = (minX + maxX) / 2;
        centerZ = (minZ + maxZ) / 2;
        double spanX = Math.max(96, maxX - minX), spanZ = Math.max(96, maxZ - minZ);
        scale = Mth.clamp(Math.min((mapW() - 40) / spanX, (mapH() - 40) / spanZ), 0.05, 4);
    }

    private void centerOnPlayer() {
        Player p = Minecraft.getInstance().player;
        if (p == null) return;
        centerX = p.getX();
        centerZ = p.getZ();
        scale = Math.max(scale, 0.75);
    }

    private float sx(double x) { return (float) (mapX() + mapW() / 2.0 + (x - centerX) * scale); }
    private float sy(double z) { return (float) (mapY() + mapH() / 2.0 + (z - centerZ) * scale); }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x9A07060A);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        Font font = this.font;
        StoryUi.panel(g, panelX(), panelY(), panelW(), panelH());
        StoryUi.text(g, font, title, panelX() + 12, panelY() + 9, StoryUi.GOLD);
        Component chapter = StoryClient.view().chapterTitle();
        if (!chapter.getString().isEmpty()) {
            int cw = font.width(chapter);
            StoryUi.text(g, font, chapter, panelX() + panelW() - 12 - cw, panelY() + 9, StoryUi.MUTED);
        }

        int x0 = mapX(), y0 = mapY(), x1 = x0 + mapW(), y1 = y0 + mapH();
        g.fill(x0 - 2, y0 - 2, x1 + 2, y1 + 2, 0xFF2A2018);
        g.fill(x0, y0, x1, y1, PAPER);
        g.enableScissor(x0, y0, x1, y1);
        drawPaper(g, x0, y0, x1, y1);
        drawGrid(g, x0, y0, x1, y1, font);
        String dim = player.level().dimension().location().toString();
        for (StoryView.RoadView road : StoryClient.view().roads()) {
            if (!road.dimension().equals(dim)) continue;
            int[] xz = road.xz();
            for (int i = 0; i + 3 < xz.length; i += 2) {
                line(g, sx(xz[i]), sy(xz[i + 1]), sx(xz[i + 2]), sy(xz[i + 3]), 4f, ROAD_EDGE);
            }
            for (int i = 0; i + 3 < xz.length; i += 2) {
                line(g, sx(xz[i]), sy(xz[i + 1]), sx(xz[i + 2]), sy(xz[i + 3]), 2f, ROAD);
            }
        }

        List<StoryView.WaypointView> list = waypoints();
        hovered = -1;
        long now = System.currentTimeMillis();
        for (int i = list.size() - 1; i >= 0; i--) {
            StoryView.WaypointView w = list.get(i);
            float px = sx(w.x()), py = sy(w.z());
            boolean inside = px >= x0 + 4 && px <= x1 - 4 && py >= y0 + 4 && py <= y1 - 4;
            if (!inside) {
                if (w.kind() != StoryView.WAYPOINT_OBJECTIVE) continue;
                px = Mth.clamp(px, x0 + 8, x1 - 8);
                py = Mth.clamp(py, y0 + 8, y1 - 8);
            }
            int color = color(w.kind());
            if (w.kind() == StoryView.WAYPOINT_OBJECTIVE) {
                float pulse = (now % 1600) / 1600f;
                int ring = Math.round(4 + pulse * 7);
                ringAt(g, px, py, ring, StoryUi.alpha(color, 1f - pulse));
            }
            marker(g, px, py, w.kind(), color);
            if (Math.abs(mouseX - px) <= 5 && Math.abs(mouseY - py) <= 5) hovered = i;
            if (inside && (w.kind() != StoryView.WAYPOINT_PLACE || scale > 0.4)) {
                String label = font.plainSubstrByWidth(w.name().getString(), 110);
                int lx = Math.round(px) + 7, ly = Math.round(py) - 4, lw = font.width(label);
                pendingLabels.add(new int[]{lx, ly, lw, w.kind() == StoryView.WAYPOINT_OBJECTIVE ? INK : INK_SOFT, i});
            }
        }

        List<int[]> placedLabels = new ArrayList<>();
        for (int k = pendingLabels.size() - 1; k >= 0; k--) {
            int[] l = pendingLabels.get(k);
            boolean clash = false;
            for (int[] o : placedLabels) {
                if (l[0] < o[0] + o[2] + 2 && o[0] < l[0] + l[2] + 2 && Math.abs(l[1] - o[1]) < 10) { clash = true; break; }
            }
            if (clash && hovered != l[4]) continue;
            placedLabels.add(l);
            g.fill(l[0] - 1, l[1] - 1, l[0] + l[2] + 1, l[1] + 9, 0x66E6D6B4);
            g.drawString(font, list.get(l[4]).name().getString().length() > 0 ? font.plainSubstrByWidth(list.get(l[4]).name().getString(), 110) : "",
                    l[0], l[1], l[3], false);
        }
        pendingLabels.clear();

        float ppx = sx(player.getX()), ppy = sy(player.getZ());
        if (ppx >= x0 && ppx <= x1 && ppy >= y0 && ppy <= y1) {
            g.pose().pushPose();
            g.pose().translate(ppx, ppy, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(player.getYRot() + 180));
            line(g, 0, -6, 0, 3, 2.5f, 0xFFFFFFFF);
            tri(g, 0xFF1E1610);
            g.pose().popPose();
        }
        g.disableScissor();

        StoryUi.text(g, font, Component.literal("N"), x1 - 14, y0 + 4, StoryUi.GOLD);
        int bar = niceLength(60 / scale);
        int barPx = (int) Math.round(bar * scale);
        g.fill(x0 + 8, y1 - 9, x0 + 8 + barPx, y1 - 7, INK);
        g.drawString(font, bar + " m", x0 + 12 + barPx, y1 - 13, INK, false);

        if (showList()) drawList(g, font, list, mouseX, mouseY);

        Component hint = Component.translatable("story.lotmcraft.map.hint");
        StoryUi.text(g, font, hint, panelX() + 12, panelY() + panelH() - 19, StoryUi.MUTED);

        if (hovered >= 0) {
            StoryView.WaypointView w = list.get(hovered);
            List<Component> tip = new ArrayList<>();
            tip.add(w.name().copy().withColor(color(w.kind()) | 0xFF000000));
            if (!w.quest().getString().isEmpty()) tip.add(w.quest().copy().withColor(0xFFB8AE9A));
            tip.add(Component.translatable("story.lotmcraft.map.distance", Math.round(dist(w))).withColor(0xFF8F8676));
            g.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    private void drawList(GuiGraphics g, Font font, List<StoryView.WaypointView> list, int mouseX, int mouseY) {
        int lx = mapX() + mapW() + 10, ly = mapY(), lh = mapH();
        g.fill(lx - 2, ly - 2, lx + LIST_W + 2, ly + lh + 2, 0x7A07060A);
        int y = ly + 4;
        if (list.isEmpty()) {
            for (FormattedCharSequence l : font.split(Component.translatable("story.lotmcraft.map.empty"), LIST_W - 8)) {
                StoryUi.text(g, font, l, lx + 4, y, StoryUi.MUTED);
                y += 10;
            }
            return;
        }
        int lastKind = -1;
        for (StoryView.WaypointView w : list) {
            if (y > ly + lh - 20) break;
            if (w.kind() != lastKind) {
                lastKind = w.kind();
                if (y > ly + 4) y += 3;
                StoryUi.text(g, font, Component.translatable("story.lotmcraft.map.kind." + w.kind()), lx + 4, y, StoryUi.GOLD_DIM);
                y += 12;
            }
            List<FormattedCharSequence> lines = font.split(w.name(), LIST_W - 22);
            int h = lines.size() * 10 + 10;
            boolean over = mouseX >= lx && mouseX < lx + LIST_W && mouseY >= y - 2 && mouseY < y + h - 2;
            if (over) g.fill(lx, y - 2, lx + LIST_W, y + h - 2, 0x30E3C58B);
            marker(g, lx + 8, y + 4, w.kind(), color(w.kind()));
            for (int i = 0; i < lines.size(); i++) StoryUi.text(g, font, lines.get(i), lx + 16, y + i * 10, StoryUi.TEXT);
            String d = Math.round(dist(w)) + " m " + arrow(w);
            StoryUi.text(g, font, Component.literal(d), lx + 16, y + lines.size() * 10, StoryUi.MUTED);
            y += h;
        }
    }

    public static String arrow(StoryView.WaypointView w) {
        Player p = Minecraft.getInstance().player;
        if (p == null) return "";
        double angle = Math.toDegrees(Math.atan2(-(w.x() - p.getX()), w.z() - p.getZ())) - p.getYRot();
        int i = Math.floorMod((int) Math.round(angle / 45.0), 8);
        return new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"}[i];
    }

    private static int color(int kind) {
        return switch (kind) {
            case StoryView.WAYPOINT_OBJECTIVE -> OBJECTIVE;
            case StoryView.WAYPOINT_QUEST -> QUEST;
            default -> PLACE;
        };
    }

    private static int niceLength(double blocks) {
        int[] steps = {10, 20, 25, 50, 100, 200, 250, 500, 1000, 2000, 5000};
        for (int s : steps) if (s >= blocks) return s;
        return 10000;
    }

    private void drawPaper(GuiGraphics g, int x0, int y0, int x1, int y1) {
        for (int i = 0; i < 6; i++) {
            int a = 0x14 - i * 3;
            int c = (a << 24) | 0x5A3A1A;
            g.fill(x0 + i, y0 + i, x1 - i, y0 + i + 1, c);
            g.fill(x0 + i, y1 - i - 1, x1 - i, y1 - i, c);
            g.fill(x0 + i, y0 + i, x0 + i + 1, y1 - i, c);
            g.fill(x1 - i - 1, y0 + i, x1 - i, y1 - i, c);
        }
        long seed = 0x5EEDL;
        for (int i = 0; i < 9; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            double wx = ((seed >>> 16) % 4000) - 2000, wz = ((seed >>> 32) % 4000) - 2000;
            float r = (float) (40 + ((seed >>> 48) % 60)) * (float) scale;
            ringAt(g, sx(wx), sy(wz), Math.round(Math.min(r, 400)), 0x10603A18);
        }
    }

    private void drawGrid(GuiGraphics g, int x0, int y0, int x1, int y1, Font font) {
        int step = niceLength(80 / scale);
        double left = centerX - (mapW() / 2.0) / scale, top = centerZ - (mapH() / 2.0) / scale;
        double firstX = Math.ceil(left / step) * step, firstZ = Math.ceil(top / step) * step;
        for (double x = firstX; sx(x) < x1; x += step) g.fill(Math.round(sx(x)), y0, Math.round(sx(x)) + 1, y1, GRID);
        for (double z = firstZ; sy(z) < y1; z += step) g.fill(x0, Math.round(sy(z)), x1, Math.round(sy(z)) + 1, GRID);
    }

    private static void marker(GuiGraphics g, float x, float y, int kind, int color) {
        int ix = Math.round(x), iy = Math.round(y);
        switch (kind) {
            case StoryView.WAYPOINT_OBJECTIVE -> {
                g.pose().pushPose();
                g.pose().translate(ix, iy, 0);
                g.pose().mulPose(Axis.ZP.rotationDegrees(45));
                g.fill(-4, -4, 4, 4, 0xFF2A1A0A);
                g.fill(-3, -3, 3, 3, color);
                g.fill(-1, -1, 1, 1, 0xFFFFF2C8);
                g.pose().popPose();
            }
            case StoryView.WAYPOINT_QUEST -> {
                g.fill(ix - 3, iy - 4, ix + 4, iy + 4, 0xFF2A1A0A);
                g.fill(ix - 4, iy - 3, ix + 5, iy + 3, 0xFF2A1A0A);
                g.fill(ix - 2, iy - 3, ix + 3, iy + 3, color);
                g.fill(ix - 3, iy - 2, ix + 4, iy + 2, color);
            }
            default -> {
                g.fill(ix - 3, iy - 3, ix + 3, iy + 3, 0xFF1E1610);
                g.fill(ix - 2, iy - 2, ix + 2, iy + 2, color);
            }
        }
    }

    private static void ringAt(GuiGraphics g, float x, float y, int r, int color) {
        int ix = Math.round(x), iy = Math.round(y);
        g.fill(ix - r, iy - r, ix + r, iy - r + 1, color);
        g.fill(ix - r, iy + r - 1, ix + r, iy + r, color);
        g.fill(ix - r, iy - r + 1, ix - r + 1, iy + r - 1, color);
        g.fill(ix + r - 1, iy - r + 1, ix + r, iy + r - 1, color);
    }

    private static void line(GuiGraphics g, float x1, float y1, float x2, float y2, float w, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) return;
        g.pose().pushPose();
        g.pose().translate(x1, y1, 0);
        g.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        g.pose().translate(-w / 2f, -w / 2f, 0);
        g.pose().scale(len + w, w, 1);
        g.fill(0, 0, 1, 1, color);
        g.pose().popPose();
    }

    private static void tri(GuiGraphics g, int color) {
        for (int row = 0; row < 6; row++) {
            int half = row / 2 + 1;
            g.fill(-half, -7 + row, half, -6 + row, color);
        }
        g.fill(-4, -1, 4, 1, color);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!overMap(mouseX, mouseY)) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        double wx = centerX + (mouseX - (mapX() + mapW() / 2.0)) / scale;
        double wz = centerZ + (mouseY - (mapY() + mapH() / 2.0)) / scale;
        scale = Mth.clamp(scale * (scrollY > 0 ? 1.25 : 0.8), 0.03, 6);
        centerX = wx - (mouseX - (mapX() + mapW() / 2.0)) / scale;
        centerZ = wz - (mouseY - (mapY() + mapH() / 2.0)) / scale;
        return true;
    }

    private boolean overMap(double mx, double my) {
        return mx >= mapX() && mx < mapX() + mapW() && my >= mapY() && my < mapY() + mapH();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (overMap(mouseX, mouseY)) {
            dragging = true;
            return true;
        }
        if (showList()) {
            int lx = mapX() + mapW() + 10;
            if (mouseX >= lx && mouseX < lx + LIST_W) {
                Font font = this.font;
                int y = mapY() + 4;
                int lastKind = -1;
                for (StoryView.WaypointView w : waypoints()) {
                    if (w.kind() != lastKind) {
                        lastKind = w.kind();
                        if (y > mapY() + 4) y += 3;
                        y += 12;
                    }
                    int h = font.split(w.name(), LIST_W - 22).size() * 10 + 10;
                    if (mouseY >= y - 2 && mouseY < y + h - 2) {
                        centerX = w.x();
                        centerZ = w.z();
                        scale = Math.max(scale, 0.6);
                        return true;
                    }
                    y += h;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            centerX -= dragX / scale;
            centerZ -= dragY / scale;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (StoryClient.MAP_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_SPACE) {
            centerOnPlayer();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
