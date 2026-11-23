package de.jakob.lotm.story.client;

import de.jakob.lotm.story.network.StoryView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public final class StoryHud {

    private static final int WIDTH = 164;
    private static final int MAX_QUESTS = 3;
    private static final long FLASH_MS = 1800;

    private static final Map<String, Integer> lastProgress = new HashMap<>();
    private static final Map<String, Long> flashes = new HashMap<>();
    private static StoryView seenView;
    private static long shownSince;

    private StoryHud() {}

    private interface Row {
        int height();
        void draw(GuiGraphics g, Font font, int x, int y, int w, long now);
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        StoryView view = StoryClient.view();
        if (!view.enabled() || !StoryClient.hudVisible || mc.options.hideGui || mc.player == null) return;
        if (mc.getDebugOverlay().showDebugScreen() || mc.screen instanceof StoryDialogueScreen) return;
        if (view.active().isEmpty() && view.choices().isEmpty()) {
            shownSince = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (shownSince == 0) shownSince = now;
        trackProgress(view, now);

        Font font = mc.font;
        int inner = WIDTH - 16;
        List<Row> rows = new ArrayList<>();

        if (!view.chapterTitle().getString().isEmpty()) {
            List<FormattedCharSequence> chapterLines = font.split(view.chapterTitle(), inner - 13);
            rows.add(new Row() {
                public int height() { return chapterLines.size() * 10 + 3; }
                public void draw(GuiGraphics g, Font f, int x, int y, int w, long t) {
                    StoryUi.icon(g, StoryUi.ICON_CHAPTER, x, y);
                    for (int i = 0; i < chapterLines.size(); i++) StoryUi.text(g, f, chapterLines.get(i), x + 13, y + 1 + i * 10, StoryUi.GOLD);
                }
            });
        }

        int shown = 0;
        for (StoryView.QuestView quest : view.active()) {
            if (shown++ >= MAX_QUESTS) {
                int more = view.active().size() - MAX_QUESTS;
                rows.add(simple(Component.translatable("story.lotmcraft.hud.more", more), StoryUi.MUTED, null, 0));
                break;
            }
            if (!rows.isEmpty()) rows.add(spacer(3));
            List<FormattedCharSequence> titleLines = font.split(quest.title(), inner - 13);
            rows.add(new Row() {
                public int height() { return titleLines.size() * 10 + 1; }
                public void draw(GuiGraphics g, Font f, int x, int y, int w, long t) {
                    StoryUi.icon(g, StoryUi.ICON_QUEST, x, y);
                    for (int i = 0; i < titleLines.size(); i++) StoryUi.text(g, f, titleLines.get(i), x + 13, y + 1 + i * 10, StoryUi.PARCHMENT);
                }
            });
            int left = StoryClient.secondsLeft(quest);
            if (left >= 0) {
                rows.add(simple(Component.literal(StoryUi.time(left)), left < 30 ? StoryUi.FAILED : StoryUi.TEXT, StoryUi.ICON_TIMER, 13));
            }
            int index = 0;
            for (StoryView.ObjectiveView o : quest.objectives()) {
                String key = quest.id() + "#" + index++;
                if (o.locked()) continue;
                rows.add(objectiveRow(font, o, key, inner));
            }
            StoryView.WaypointView target = nearestWaypoint(view, quest.id(), mc.player);
            if (target != null) {
                long d = Math.round(Math.sqrt(net.minecraft.util.Mth.square(target.x() - mc.player.getX())
                        + net.minecraft.util.Mth.square(target.z() - mc.player.getZ())));
                Component hint = Component.translatable("story.lotmcraft.hud.waypoint", StoryMapScreen.arrow(target), d,
                        StoryClient.MAP_KEY.getTranslatedKeyMessage());
                rows.add(simple(hint, StoryUi.GOLD_DIM, null, 13));
            }
        }

        if (!view.choices().isEmpty()) {
            rows.add(spacer(4));
            Component text = Component.translatable("story.lotmcraft.hud.decision", StoryClient.JOURNAL_KEY.getTranslatedKeyMessage());
            rows.add(simple(text, StoryUi.DECISION, StoryUi.ICON_DECISION, 0));
        }

        int height = 8;
        for (Row r : rows) height += r.height();
        float slide = StoryUi.ease((now - shownSince) / 350f);
        int x = g.guiWidth() - WIDTH - 6 + Math.round((1 - slide) * (WIDTH + 10));
        int y = Math.max(36, g.guiHeight() / 4);
        g.blitSprite(StoryUi.HUD, x, y, WIDTH, height);
        int cy = y + 5;
        for (Row r : rows) {
            r.draw(g, font, x + 8, cy, inner, now);
            cy += r.height();
        }
    }

    private static Row objectiveRow(Font font, StoryView.ObjectiveView o, String key, int inner) {
        boolean done = o.done();
        boolean counted = o.target() > 1;
        String count = counted ? Math.min(o.progress(), o.target()) + "/" + o.target() : "";
        int textWidth = inner - 13 - (counted ? font.width(count) + 4 : 0);
        List<FormattedCharSequence> lines = font.split(o.text(), textWidth);
        return new Row() {
            public int height() { return lines.size() * 10 + (counted && !done ? 4 : 1); }
            public void draw(GuiGraphics g, Font f, int x, int y, int w, long t) {
                Long flash = flashes.get(key);
                if (flash != null && t - flash < FLASH_MS) {
                    float a = 1f - (t - flash) / (float) FLASH_MS;
                    g.fill(x - 4, y - 1, x + w + 2, y + height() - 1, StoryUi.alpha(0x50E3C58B, a));
                }
                StoryUi.icon(g, done ? StoryUi.ICON_CHECK : StoryUi.ICON_BOX, x + 2, y);
                int color = done ? StoryUi.DONE : StoryUi.TEXT;
                for (int i = 0; i < lines.size(); i++) StoryUi.text(g, f, lines.get(i), x + 13, y + 1 + i * 10, color);
                if (counted) {
                    StoryUi.text(g, f, Component.literal(count), x + w - f.width(count), y + 1, done ? StoryUi.DONE : StoryUi.GOLD_DIM);
                    if (!done) StoryUi.bar(g, x + 13, y + lines.size() * 10, w - 13, o.progress(), o.target());
                }
            }
        };
    }

    private static Row simple(Component text, int color, net.minecraft.resources.ResourceLocation icon, int indent) {
        Font font = Minecraft.getInstance().font;
        int textX = indent + (icon != null ? 13 : 0);
        List<FormattedCharSequence> lines = font.split(text, WIDTH - 16 - textX);
        return new Row() {
            public int height() { return lines.size() * 10 + 1; }
            public void draw(GuiGraphics g, Font f, int x, int y, int w, long t) {
                if (icon != null) StoryUi.icon(g, icon, x + indent, y);
                for (int i = 0; i < lines.size(); i++) StoryUi.text(g, f, lines.get(i), x + textX, y + 1 + i * 10, color);
            }
        };
    }

    private static StoryView.WaypointView nearestWaypoint(StoryView view, String questId, net.minecraft.world.entity.player.Player p) {
        String dim = p.level().dimension().location().toString();
        StoryView.WaypointView best = null;
        double bestD = Double.MAX_VALUE;
        for (StoryView.WaypointView w : view.waypoints()) {
            if (!w.questId().equals(questId) || !w.dimension().equals(dim)) continue;
            double d = net.minecraft.util.Mth.square(w.x() - p.getX()) + net.minecraft.util.Mth.square(w.z() - p.getZ());
            if (w.kind() == StoryView.WAYPOINT_OBJECTIVE) d -= 1e12;
            if (d < bestD) { bestD = d; best = w; }
        }
        return best;
    }

    private static Row spacer(int h) {
        return new Row() {
            public int height() { return h; }
            public void draw(GuiGraphics g, Font f, int x, int y, int w, long t) {}
        };
    }

    private static void trackProgress(StoryView view, long now) {
        if (view == seenView) return;
        boolean first = seenView == null;
        seenView = view;
        for (StoryView.QuestView quest : view.active()) {
            int index = 0;
            for (StoryView.ObjectiveView o : quest.objectives()) {
                String key = quest.id() + "#" + index++;
                Integer before = lastProgress.put(key, o.progress());
                if (!first && (before == null ? o.progress() > 0 : o.progress() > before)) flashes.put(key, now);
            }
        }
        flashes.values().removeIf(t -> now - t > FLASH_MS);
    }
}
