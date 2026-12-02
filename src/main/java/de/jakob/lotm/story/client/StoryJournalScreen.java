package de.jakob.lotm.story.client;

import de.jakob.lotm.story.network.StoryHistory;
import de.jakob.lotm.story.network.StoryView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class StoryJournalScreen extends Screen {

    private static final int ROW = 13;
    public static final int TAB_QUESTS = 0, TAB_STORY = 1, TAB_KNOWLEDGE = 2, TAB_DOCUMENTS = 3, TAB_LOG = 4;
    private static final String[] TAB_KEYS = {"story.lotmcraft.journal.tab.quests", "story.lotmcraft.journal.tab.story",
            "story.lotmcraft.journal.tab.knowledge", "story.lotmcraft.journal.tab.documents", "story.lotmcraft.journal.tab.log"};
    private static final int TAB_COUNT = TAB_KEYS.length, TAB_W = 50;

    private record DocRow(int y0, int y1, StoryHistory.Document doc) {}
    private final List<DocRow> docRows = new ArrayList<>();
    private static int lastTab = TAB_QUESTS;

    private record Line(int x, @Nullable ResourceLocation icon, @Nullable FormattedCharSequence text, int color, int h,
                        boolean rail, @Nullable ResourceLocation node, boolean center, boolean divider) {
        static Line gap(int h, boolean rail) { return new Line(0, null, null, 0, h, rail, null, false, false); }
    }

    private int tab;
    private final List<Line> lines = new ArrayList<>();
    private int linesHeight;
    private int scrollPx;
    private int laidOutVersion = -1;
    private boolean stickToBottom = true;

    private record Entry(Component label, @Nullable StoryView.QuestView quest, @Nullable StoryView.ChoiceView choice, int count, boolean complete) {
        Entry(Component label, @Nullable StoryView.QuestView quest, @Nullable StoryView.ChoiceView choice, int count) {
            this(label, quest, choice, count, false);
        }
        boolean header() { return quest == null && choice == null; }
        /** Header rows and the creative "complete quest" rows can't be selected. */
        boolean selectable() { return !header() && !complete; }
    }

    private boolean builtCreative;

    private boolean creative() {
        return minecraft != null && minecraft.player != null && minecraft.player.isCreative();
    }

    private final List<Entry> entries = new ArrayList<>();
    private int selected = -1;
    private int scroll;
    private StoryButton decideButton;
    private StoryView lastView;
    private final long openedAt = System.currentTimeMillis();

    public StoryJournalScreen() {
        this(lastTab);
    }

    public StoryJournalScreen(int tab) {
        super(Component.translatable("story.lotmcraft.journal"));
        this.tab = tab;
        lastTab = tab;
    }

    private int panelW() { return Math.min(width - 24, 460); }
    private int panelH() { return Math.min(height - 24, 262); }
    private int panelX() { return (width - panelW()) / 2; }
    private int panelY() { return (height - panelH()) / 2; }
    private int headerH() { return 40; }
    private int listX() { return panelX() + 12; }
    private int listW() { return (int) (panelW() * 0.38); }
    private int listY() { return panelY() + headerH() + 6; }
    private int listH() { return panelY() + panelH() - 34 - listY(); }
    private int detailX() { return listX() + listW() + 14; }
    private int detailW() { return panelX() + panelW() - 12 - detailX(); }

    @Override
    protected void init() {
        rebuildEntries();
        int tw = TAB_W;
        for (int i = 0; i < TAB_COUNT; i++) {
            int t = i;
            addRenderableWidget(new StoryButton(panelX() + panelW() - 12 - (TAB_COUNT - i) * (tw + 3) + 3, panelY() + 8, tw, 15,
                    Component.translatable(TAB_KEYS[i]), null, () -> setTab(t)));
        }
        if (tab != TAB_QUESTS) StoryClient.requestHistory();
        laidOutVersion = -1;
        int by = panelY() + panelH() - 27;
        int bx = panelX() + 12;
        addRenderableWidget(new StoryButton(bx, by, 96, 17, trackerLabel(), null, this::toggleTracker));
        decideButton = addRenderableWidget(new StoryButton(bx + 100, by, 80, 17,
                Component.translatable("story.lotmcraft.journal.decide"), null, this::openDecision));
        StoryButton lost = addRenderableWidget(new StoryButton(bx + 184, by, 86, 17,
                Component.translatable("story.lotmcraft.journal.recover"), null,
                () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(de.jakob.lotm.story.network.StoryNetwork.RecoverItems.INSTANCE)));
        lost.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("story.lotmcraft.journal.recover.tip")));
        addRenderableWidget(new StoryButton(panelX() + panelW() - 12 - 84, by, 84, 17, CommonComponents.GUI_DONE, null, this::onClose));
        addRenderableWidget(new StoryButton(panelX() + panelW() - 12 - 84 - 6 - 72, by, 72, 17,
                Component.translatable("story.lotmcraft.journal.map"), null, () -> minecraft.setScreen(new StoryMapScreen())));
    }

    private void setTab(int t) {
        if (t == tab) return;
        tab = t;
        lastTab = t;
        laidOutVersion = -1;
        stickToBottom = true;
        scrollPx = 0;
        if (t != TAB_QUESTS) StoryClient.requestHistory();
    }

    private void toggleTracker() {
        StoryClient.hudVisible = !StoryClient.hudVisible;
        rebuildWidgets();
    }

    private void openDecision() {
        Entry e = selectedEntry();
        StoryView.ChoiceView choice = e != null && e.choice() != null ? e.choice()
                : StoryClient.view().choices().isEmpty() ? null : StoryClient.view().choices().get(0);
        if (choice == null) return;
        StoryDialogueScreen dialogue = new StoryDialogueScreen();
        dialogue.addChoice(choice.token());
        minecraft.setScreen(dialogue);
    }

    private Component trackerLabel() {
        return Component.translatable("story.lotmcraft.journal.tracker",
                StoryClient.hudVisible ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private void rebuildEntries() {
        StoryView v = StoryClient.view();
        Entry old = selectedEntry();
        String selectedId = old != null && old.quest() != null ? old.quest().id() : null;
        entries.clear();
        if (!v.choices().isEmpty()) {
            entries.add(new Entry(Component.translatable("story.lotmcraft.journal.decisions"), null, null, v.choices().size()));
            for (StoryView.ChoiceView c : v.choices()) {
                Component label = c.lines().isEmpty() ? c.speaker() : c.lines().get(c.lines().size() - 1);
                entries.add(new Entry(label, null, c, 0));
            }
        }
        entries.add(new Entry(Component.translatable("story.lotmcraft.journal.active"), null, null, v.active().size()));
        builtCreative = creative();
        for (StoryView.QuestView q : v.active()) {
            entries.add(new Entry(q.title(), q, null, 0));
            if (builtCreative) entries.add(new Entry(Component.translatable("story.lotmcraft.journal.complete_quest"), q, null, 0, true));
        }
        if (!v.history().isEmpty()) {
            entries.add(new Entry(Component.translatable("story.lotmcraft.journal.history"), null, null, v.history().size()));
            for (StoryView.QuestView q : v.history()) entries.add(new Entry(q.title(), q, null, 0));
        }
        selected = -1;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            if (!e.selectable()) continue;
            if (selectedId == null) { selected = i; break; }
            if (e.quest() != null && e.quest().id().equals(selectedId)) { selected = i; break; }
        }
        if (selected < 0) for (int i = 0; i < entries.size(); i++) if (entries.get(i).selectable()) { selected = i; break; }
    }

    private @Nullable Entry selectedEntry() {
        return selected >= 0 && selected < entries.size() ? entries.get(selected) : null;
    }

    @Override
    public void tick() {
        if (lastView != StoryClient.view() || builtCreative != creative()) {
            lastView = StoryClient.view();
            rebuildEntries();
            if (tab != TAB_QUESTS) StoryClient.requestHistory();
        }
        if (decideButton != null) decideButton.visible = tab == TAB_QUESTS && !StoryClient.view().choices().isEmpty();
        if (tab != TAB_QUESTS && laidOutVersion != StoryClient.historyVersion()) layout();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (tab == TAB_DOCUMENTS) {
            if (mx < contentX() || mx > contentX() + contentW() || my < listY() || my > listY() + contentH()) return false;
            int y = (int) my - listY() + scrollPx;
            for (DocRow r : docRows) {
                if (y >= r.y0() && y < r.y1()) {
                    minecraft.setScreen(new StoryDocumentScreen(r.doc(), this));
                    return true;
                }
            }
            return false;
        }
        if (tab != TAB_QUESTS) return false;
        if (mx >= listX() && mx < listX() + listW() && my >= listY() && my < listY() + listH()) {
            int i = (int) ((my - listY()) / ROW) + scroll;
            if (i >= 0 && i < entries.size()) {
                Entry e = entries.get(i);
                if (e.complete()) {
                    if (creative()) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                                new de.jakob.lotm.story.network.StoryNetwork.CompleteQuest(e.quest().id()));
                        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    }
                } else if (e.selectable()) selected = i;
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab != TAB_QUESTS) {
            scrollPx = Mth.clamp(scrollPx - (int) Math.signum(sy) * 30, 0, maxScrollPx());
            stickToBottom = scrollPx >= maxScrollPx();
            return true;
        }
        scroll = Mth.clamp(scroll - (int) Math.signum(sy), 0, maxScroll());
        return true;
    }

    private int maxScroll() {
        return Math.max(0, entries.size() - listH() / ROW);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (StoryClient.JOURNAL_KEY.matches(keyCode, scanCode) || StoryClient.LOG_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_TAB) {
            setTab((tab + (hasShiftDown() ? TAB_COUNT - 1 : 1)) % TAB_COUNT);
            return true;
        }
        if (tab != TAB_QUESTS) {
            int page = Math.max(20, contentH() - 30);
            switch (keyCode) {
                case org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP -> scrollPx = Math.max(0, scrollPx - page);
                case org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN -> scrollPx = Math.min(maxScrollPx(), scrollPx + page);
                case org.lwjgl.glfw.GLFW.GLFW_KEY_HOME -> scrollPx = 0;
                case org.lwjgl.glfw.GLFW.GLFW_KEY_END -> scrollPx = maxScrollPx();
                default -> { return super.keyPressed(keyCode, scanCode, modifiers); }
            }
            stickToBottom = scrollPx >= maxScrollPx();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        float open = StoryUi.ease((System.currentTimeMillis() - openedAt) / 250f);
        int lift = Math.round((1 - open) * 12);
        StoryUi.panel(g, panelX(), panelY() + lift, panelW(), panelH());
        if (tab == TAB_QUESTS) g.fill(listX() - 3, listY() - 3, listX() + listW() + 3, listY() + listH() + 2, 0x7A07060A);
        else g.fill(contentX() - 3, listY() - 3, contentX() + contentW() + 3, listY() + listH() + 2, 0x7A07060A);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = panelX(), y = panelY(), w = panelW(), h = panelH();
        StoryView v = StoryClient.view();
        if (!v.enabled()) {
            Component msg = Component.translatable("story.lotmcraft.journal.disabled");
            StoryUi.text(g, font, msg, x + (w - font.width(msg)) / 2, y + h / 2 - 4, StoryUi.MUTED);
            return;
        }

        g.pose().pushPose();
        g.pose().translate(x + 14, y + 10, 0);
        g.pose().scale(1.35f, 1.35f, 1f);
        StoryUi.text(g, font, v.storyTitle(), 0, 0, StoryUi.GOLD);
        g.pose().popPose();
        Component chapter = v.chapterTitle().getString().isEmpty() ? Component.empty()
                : v.chapterDescription().getString().isEmpty() ? v.chapterTitle()
                : v.chapterTitle().copy().append(Component.literal("  ·  ")).append(v.chapterDescription());
        if (v.finished()) {
            Component done = Component.translatable("story.lotmcraft.journal.finished");
            StoryUi.text(g, font, done, x + w - 14 - font.width(done), y + 26, StoryUi.DECISION);
        }
        StoryUi.text(g, font, Component.literal(font.substrByWidth(chapter, w - 30 - (v.finished() ? 90 : 0)).getString()),
                x + 15, y + 25, StoryUi.MUTED);
        int tw = TAB_W, tx = x + w - 12 - (TAB_COUNT - tab) * (tw + 3) + 3;
        g.fill(tx + 4, y + 23, tx + tw - 4, y + 24, StoryUi.GOLD);
        StoryUi.divider(g, x + 10, y + headerH() - 3, w - 20);

        if (tab == TAB_QUESTS) {
            renderList(g, mx, my);
            renderDetails(g);
        } else {
            renderLines(g, mx, my);
        }
    }

    private int contentX() { return listX(); }
    private int contentW() { return panelX() + panelW() - 12 - contentX() - 4; }
    private int contentH() { return listH(); }
    private int maxScrollPx() { return Math.max(0, linesHeight - contentH()); }

    private void layout() {
        laidOutVersion = StoryClient.historyVersion();
        lines.clear();
        docRows.clear();
        StoryHistory h = StoryClient.history();
        if (tab == TAB_STORY) layoutStory(h);
        else if (tab == TAB_KNOWLEDGE) layoutKnowledge(h);
        else if (tab == TAB_DOCUMENTS) layoutDocuments(h);
        else layoutLog(h);
        linesHeight = 0;
        for (Line l : lines) linesHeight += l.h();
        if (tab == TAB_LOG && stickToBottom) scrollPx = maxScrollPx();
        else scrollPx = Mth.clamp(scrollPx, 0, maxScrollPx());
    }

    private void wrap(Component text, int x, int color, int lineH, boolean rail) {
        int w = contentX() + contentW() - x;
        for (FormattedCharSequence seq : font.split(text, Math.max(20, w))) lines.add(new Line(x, null, seq, color, lineH, rail, null, false, false));
    }

    private void wrapCentered(Component text, int color, int lineH) {
        for (FormattedCharSequence seq : font.split(text, contentW() - 20)) lines.add(new Line(0, null, seq, color, lineH, false, null, true, false));
    }

    private void layoutStory(StoryHistory h) {
        int cx = contentX();
        int tx = cx + 16, ix = cx + 28;
        if (h.chapters().isEmpty()) {
            wrap(Component.translatable(laidOutVersion <= 0 ? "story.lotmcraft.journal.loading" : "story.lotmcraft.journal.story_empty"),
                    cx + 4, StoryUi.MUTED, 11, false);
            return;
        }
        int quests = 0, decisions = 0;
        for (StoryHistory.Chapter c : h.chapters()) {
            for (StoryHistory.Item i : c.items()) {
                if (i.kind() == StoryHistory.Item.COMPLETED) quests++;
                if (i.kind() == StoryHistory.Item.DECISION) decisions++;
            }
        }
        wrap(Component.translatable("story.lotmcraft.journal.stats", h.chapters().size(), quests, decisions), cx + 4, StoryUi.GOLD_DIM, 11, false);
        lines.add(Line.gap(6, false));
        for (int ci = 0; ci < h.chapters().size(); ci++) {
            StoryHistory.Chapter c = h.chapters().get(ci);
            boolean current = c.current();
            Component title = c.title().copy();
            if (current) title = title.copy().append(Component.literal("   ")).append(
                    Component.translatable("story.lotmcraft.journal.here").withColor(StoryUi.DECISION & 0xFFFFFF));
            List<FormattedCharSequence> tl = font.split(title, contentX() + contentW() - tx);
            for (int k = 0; k < tl.size(); k++) {
                lines.add(new Line(tx, null, tl.get(k), current ? StoryUi.GOLD : StoryUi.PARCHMENT, 11, ci > 0 || k > 0,
                        k == 0 ? StoryUi.ICON_CHAPTER : null, false, false));
            }
            if (!c.description().getString().isEmpty()) wrap(c.description(), tx, StoryUi.MUTED, 10, true);
            lines.add(Line.gap(3, true));
            for (StoryHistory.Item i : c.items()) {
                ResourceLocation icon;
                Component text;
                int color;
                switch (i.kind()) {
                    case StoryHistory.Item.COMPLETED -> { icon = StoryUi.ICON_CHECK; text = i.text(); color = StoryUi.TEXT; }
                    case StoryHistory.Item.FAILED -> { icon = StoryUi.ICON_FAILED; text = i.text(); color = StoryUi.FAILED; }
                    case StoryHistory.Item.ACTIVE -> { icon = StoryUi.ICON_QUEST; text = i.text(); color = StoryUi.PARCHMENT; }
                    default -> {
                        icon = StoryUi.ICON_DECISION;
                        text = i.detail().getString().isEmpty() ? i.text()
                                : Component.empty().append(i.detail()).append(Component.literal(": ").withColor(StoryUi.MUTED & 0xFFFFFF))
                                .append(Component.literal("\u201C").append(i.text()).append("\u201D").withColor(StoryUi.DECISION & 0xFFFFFF));
                        color = StoryUi.MUTED;
                    }
                }
                List<FormattedCharSequence> il = font.split(text, contentX() + contentW() - ix - 2);
                for (int k = 0; k < il.size(); k++) lines.add(new Line(ix, k == 0 ? icon : null, il.get(k), color, 11, true, null, false, false));
                if (i.kind() == StoryHistory.Item.ACTIVE && !i.detail().getString().isEmpty()) {
                    wrap(Component.literal("\u2192 ").append(i.detail()), ix + 4, StoryUi.GOLD_DIM, 10, true);
                }
            }
            lines.add(Line.gap(8, true));
        }
        if (h.finished()) {
            lines.add(new Line(tx, null, Component.translatable("story.lotmcraft.journal.ending").getVisualOrderText(), StoryUi.GOLD, 11,
                    true, StoryUi.ICON_CHECK, false, false));
        } else {
            lines.add(new Line(tx, null, Component.translatable("story.lotmcraft.journal.next").getVisualOrderText(), 0xFF5D5666, 11,
                    true, StoryUi.ICON_BOX, false, false));
        }
    }

    private int heightSoFar() {
        int y = 0;
        for (Line l : lines) y += l.h();
        return y;
    }

    private void layoutKnowledge(StoryHistory h) {
        int cx = contentX();
        int tx = cx + 16, ix = cx + 28;
        if (h.topics().isEmpty()) {
            wrap(Component.translatable(laidOutVersion <= 0 ? "story.lotmcraft.journal.loading" : "story.lotmcraft.journal.knowledge_empty"),
                    cx + 4, StoryUi.MUTED, 11, false);
            return;
        }
        wrap(Component.translatable("story.lotmcraft.journal.knowledge_intro"), cx + 4, StoryUi.GOLD_DIM, 11, false);
        lines.add(Line.gap(6, false));
        for (int ti = 0; ti < h.topics().size(); ti++) {
            StoryHistory.Topic t = h.topics().get(ti);
            List<FormattedCharSequence> tl = font.split(t.title(), contentX() + contentW() - tx);
            for (int k = 0; k < tl.size(); k++) {
                lines.add(new Line(tx, null, tl.get(k), StoryUi.GOLD, 11, ti > 0 || k > 0, k == 0 ? StoryUi.ICON_CHAPTER : null, false, false));
            }
            lines.add(Line.gap(3, true));
            for (StoryHistory.Knowledge e : t.entries()) {
                boolean titled = !e.title().getString().isEmpty();
                if (titled) {
                    List<FormattedCharSequence> el = font.split(e.title(), contentX() + contentW() - ix - 2);
                    for (int k = 0; k < el.size(); k++) lines.add(new Line(ix, k == 0 ? StoryUi.ICON_DECISION : null, el.get(k),
                            StoryUi.PARCHMENT, 11, true, null, false, false));
                    wrap(e.text(), ix + 4, StoryUi.TEXT, 10, true);
                } else {
                    List<FormattedCharSequence> el = font.split(e.text(), contentX() + contentW() - ix - 2);
                    for (int k = 0; k < el.size(); k++) lines.add(new Line(ix, k == 0 ? StoryUi.ICON_DECISION : null, el.get(k),
                            StoryUi.TEXT, 10, true, null, false, false));
                }
                lines.add(Line.gap(4, true));
            }
            lines.add(Line.gap(6, true));
        }
    }

    private void layoutDocuments(StoryHistory h) {
        int cx = contentX() + 4;
        if (h.documents().isEmpty()) {
            wrap(Component.translatable(laidOutVersion <= 0 ? "story.lotmcraft.journal.loading" : "story.lotmcraft.journal.documents_empty"),
                    cx, StoryUi.MUTED, 11, false);
            return;
        }
        wrap(Component.translatable("story.lotmcraft.journal.documents_intro"), cx, StoryUi.GOLD_DIM, 11, false);
        lines.add(Line.gap(6, false));
        List<StoryHistory.Document> docs = new ArrayList<>(h.documents());
        java.util.Collections.reverse(docs);
        for (StoryHistory.Document d : docs) {
            int y0 = heightSoFar();
            lines.add(Line.gap(3, false));
            lines.add(new Line(cx + 14, StoryUi.ICON_CHAPTER, Component.literal(font.substrByWidth(d.title(), contentW() - 30).getString())
                    .getVisualOrderText(), StoryUi.PARCHMENT, 11, false, null, false, false));
            Component kind = Component.translatable("story.lotmcraft.document.style." + d.style());
            Component sub = d.author().getString().isEmpty() ? kind
                    : Component.literal("\u2014 ").append(d.author()).append(Component.literal("  \u00B7  ")).append(kind);
            lines.add(new Line(cx + 14, null, Component.literal(font.substrByWidth(sub, contentW() - 30).getString()).getVisualOrderText(),
                    StoryUi.MUTED, 11, false, null, false, false));
            lines.add(Line.gap(3, false));
            docRows.add(new DocRow(y0, heightSoFar(), d));
        }
    }

    private void layoutLog(StoryHistory h) {
        int cx = contentX() + 4;
        if (h.log().isEmpty()) {
            wrap(Component.translatable(laidOutVersion <= 0 ? "story.lotmcraft.journal.loading" : "story.lotmcraft.log.empty"),
                    cx, StoryUi.MUTED, 11, false);
            return;
        }
        String me = Minecraft.getInstance().player == null ? "" : Minecraft.getInstance().player.getGameProfile().getName();
        for (StoryHistory.Entry e : h.log()) {
            switch (e.kind()) {
                case 2 -> { // chapter
                    lines.add(Line.gap(5, false));
                    lines.add(new Line(0, null, null, 0, 6, false, null, false, true));
                    wrapCentered(e.speaker(), StoryUi.GOLD, 11);
                    for (Component l : e.lines()) wrapCentered(l, StoryUi.MUTED, 10);
                    lines.add(Line.gap(7, false));
                }
                case 0 -> { // dialogue
                    wrap(e.speaker(), cx, StoryUi.GOLD, 11, false);
                    for (Component l : e.lines()) wrap(l, cx + 8, StoryUi.PARCHMENT, 10, false);
                    lines.add(Line.gap(6, false));
                }
                case 1 -> { // decision
                    wrap(e.speaker(), cx, StoryUi.GOLD_DIM, 11, false);
                    for (Component l : e.lines()) wrap(l, cx + 8, StoryUi.MUTED, 10, false);
                    Component answer = Component.literal("\u201C").append(e.extra()).append("\u201D");
                    if (!e.who().isEmpty() && !e.who().equals(me)) {
                        answer = answer.copy().append(Component.literal("  ")).append(
                                Component.translatable("story.lotmcraft.log.chosen_by", e.who()).withColor(StoryUi.MUTED & 0xFFFFFF));
                    }
                    List<FormattedCharSequence> al = font.split(answer, contentX() + contentW() - cx - 22);
                    for (int k = 0; k < al.size(); k++) lines.add(new Line(cx + 20, k == 0 ? StoryUi.ICON_DECISION : null, al.get(k),
                            StoryUi.DECISION, 11, false, null, false, false));
                    lines.add(Line.gap(6, false));
                }
                case 3, 4, 5 -> { // quest started / completed / failed
                    String key = e.kind() == 3 ? "story.lotmcraft.log.quest_started" : e.kind() == 4 ? "story.lotmcraft.log.quest_completed"
                            : "story.lotmcraft.log.quest_failed";
                    ResourceLocation icon = e.kind() == 3 ? StoryUi.ICON_QUEST : e.kind() == 4 ? StoryUi.ICON_CHECK : StoryUi.ICON_FAILED;
                    int color = e.kind() == 3 ? StoryUi.MUTED : e.kind() == 4 ? StoryUi.DONE : StoryUi.FAILED;
                    List<FormattedCharSequence> ql = font.split(Component.translatable(key, e.speaker()), contentX() + contentW() - cx - 14);
                    for (int k = 0; k < ql.size(); k++) lines.add(new Line(cx + 12, k == 0 ? icon : null, ql.get(k), color, 11, false, null, false, false));
                    lines.add(Line.gap(4, false));
                }
                case 6 -> { // ending
                    lines.add(Line.gap(5, false));
                    lines.add(new Line(0, null, null, 0, 6, false, null, false, true));
                    wrapCentered(Component.translatable("story.lotmcraft.log.ending", e.speaker()), StoryUi.DECISION, 11);
                    lines.add(Line.gap(7, false));
                }
                default -> {}
            }
        }
    }

    private void renderLines(GuiGraphics g, int mx, int my) {
        int x0 = contentX(), y0 = listY(), w = contentW(), h = contentH();
        int railX = x0 + 7;
        g.enableScissor(x0 - 2, y0 - 2, x0 + w + 4, y0 + h + 1);
        for (DocRow r : docRows) {
            int ry0 = y0 - scrollPx + r.y0(), ry1 = y0 - scrollPx + r.y1();
            boolean hover = mx >= x0 && mx <= x0 + w && my >= Math.max(ry0, y0) && my < Math.min(ry1, y0 + h);
            g.fill(x0 + 2, ry0 + 1, x0 + w - 2, ry1 - 1, hover ? 0x30E3C58B : 0x12E3C58B);
        }
        int y = y0 - scrollPx;
        for (Line l : lines) {
            if (y + l.h() >= y0 - 12 && y <= y0 + h) {
                if (l.rail()) g.fill(railX, y, railX + 1, y + l.h(), 0x70B08D57);
                if (l.node() != null) {
                    g.fill(railX - 6, y - 1, railX + 7, y + 11, 0xFF15121A);
                    StoryUi.icon(g, l.node(), railX - 4, y);
                }
                if (l.divider()) StoryUi.divider(g, x0 + w / 4, y + 1, w / 2);
                if (l.icon() != null) StoryUi.icon(g, l.icon(), l.x() - 12, y);
                if (l.text() != null) {
                    int tx = l.center() ? x0 + (w - font.width(l.text())) / 2 : l.x();
                    StoryUi.text(g, font, l.text(), tx, y + 1, l.color());
                }
            }
            y += l.h();
        }
        g.disableScissor();
        int max = maxScrollPx();
        if (max > 0) {
            int thumb = Math.max(14, h * h / Math.max(1, linesHeight));
            int ty = y0 + (h - thumb) * scrollPx / max;
            g.fill(x0 + w + 2, y0, x0 + w + 3, y0 + h, 0x30B08D57);
            g.fill(x0 + w + 1, ty, x0 + w + 4, ty + thumb, 0xC0B08D57);
        }
    }

    private void renderList(GuiGraphics g, int mx, int my) {
        int lx = listX(), ly = listY(), lw = listW(), lh = listH();
        g.enableScissor(lx - 2, ly - 2, lx + lw + 2, ly + lh + 1);
        for (int i = scroll; i < entries.size(); i++) {
            int ry = ly + (i - scroll) * ROW;
            if (ry > ly + lh) break;
            Entry e = entries.get(i);
            if (e.header()) {
                Component label = e.label().copy().append(Component.literal("  " + e.count()));
                StoryUi.text(g, font, label, lx + 2, ry + 3, StoryUi.GOLD_DIM);
                g.fill(lx + 4 + font.width(label) + 2, ry + 7, lx + lw - 2, ry + 8, 0x40B08D57);
                continue;
            }
            boolean hover = mx >= lx && mx < lx + lw && my >= ry && my < ry + ROW;
            if (e.complete()) {
                int bx0 = lx + 16, bx1 = lx + lw - 4;
                boolean over = mx >= bx0 && mx < bx1 && my >= ry + 1 && my < ry + ROW - 1;
                g.fill(bx0, ry + 1, bx1, ry + ROW - 1, over ? 0x5530502C : 0x30372B1C);
                g.renderOutline(bx0, ry + 1, bx1 - bx0, ROW - 2, over ? 0xC09DB596 : 0x60B08D57);
                Component label = Component.literal(font.substrByWidth(e.label(), bx1 - bx0 - 8).getString());
                StoryUi.text(g, font, label, (bx0 + bx1 - font.width(label)) / 2, ry + 3, over ? StoryUi.DONE : StoryUi.GOLD_DIM);
                continue;
            }
            if (i == selected) g.blitSprite(StoryUi.SELECT, lx, ry, lw, ROW);
            else if (hover) g.fill(lx, ry, lx + lw, ry + ROW, 0x18E3C58B);
            ResourceLocation icon;
            int color;
            if (e.choice() != null) { icon = StoryUi.ICON_DECISION; color = StoryUi.DECISION; }
            else if (e.quest().status() == StoryView.COMPLETED) { icon = StoryUi.ICON_CHECK; color = 0xFF9DB596; }
            else if (e.quest().status() == StoryView.FAILED) { icon = StoryUi.ICON_FAILED; color = 0xFFB48A86; }
            else { icon = StoryUi.ICON_QUEST; color = i == selected ? StoryUi.PARCHMENT : StoryUi.TEXT; }
            StoryUi.icon(g, icon, lx + 4, ry + 2);
            StoryUi.text(g, font, Component.literal(font.substrByWidth(e.label(), lw - 20).getString()), lx + 16, ry + 3, color);
        }
        g.disableScissor();
        int max = maxScroll();
        if (max > 0) {
            int track = lh;
            int thumb = Math.max(14, track * (lh / ROW) / entries.size());
            int ty = ly + (track - thumb) * scroll / max;
            g.fill(lx + lw + 1, ly, lx + lw + 2, ly + lh, 0x30B08D57);
            g.fill(lx + lw, ty, lx + lw + 3, ty + thumb, 0xC0B08D57);
        }
    }

    private void renderDetails(GuiGraphics g) {
        int x = detailX(), w = detailW();
        int y = listY();
        int bottom = listY() + listH();
        Entry e = selectedEntry();
        if (e == null) {
            StoryUi.text(g, font, Component.translatable("story.lotmcraft.journal.empty"), x, y + 2, StoryUi.MUTED);
            return;
        }
        if (e.choice() != null) {
            StoryView.ChoiceView c = e.choice();
            StoryUi.icon(g, StoryUi.ICON_DECISION, x, y);
            StoryUi.text(g, font, c.speaker(), x + 13, y + 1, StoryUi.GOLD);
            y += 14;
            StoryUi.divider(g, x - 2, y, w + 2);
            y += 9;
            for (Component line : c.lines()) {
                for (FormattedCharSequence seq : font.split(line, w)) {
                    if (y > bottom - 22) return;
                    StoryUi.text(g, font, seq, x, y, StoryUi.PARCHMENT);
                    y += 11;
                }
            }
            y += 6;
            for (FormattedCharSequence seq : font.split(Component.translatable("story.lotmcraft.journal.choice_hint"), w)) {
                StoryUi.text(g, font, seq, x, y, StoryUi.DECISION);
                y += 10;
            }
            return;
        }

        StoryView.QuestView q = e.quest();
        for (FormattedCharSequence seq : font.split(q.title(), w)) {
            StoryUi.text(g, font, seq, x, y, StoryUi.PARCHMENT);
            y += 11;
        }
        int tagX = x;
        if (!q.chapter().getString().isEmpty()) {
            Component tag = Component.literal(font.substrByWidth(q.chapter(), w - 60).getString());
            g.fill(tagX, y, tagX + font.width(tag) + 8, y + 11, 0x55372B1C);
            StoryUi.text(g, font, tag, tagX + 4, y + 2, StoryUi.GOLD_DIM);
            tagX += font.width(tag) + 12;
        }
        if (q.status() != StoryView.ACTIVE) {
            boolean ok = q.status() == StoryView.COMPLETED;
            Component status = Component.translatable(ok ? "story.lotmcraft.journal.status.completed" : "story.lotmcraft.journal.status.failed");
            g.fill(tagX, y, tagX + font.width(status) + 8, y + 11, ok ? 0x5530502C : 0x55502C2C);
            StoryUi.text(g, font, status, tagX + 4, y + 2, ok ? StoryUi.DONE : StoryUi.FAILED);
        }
        y += 15;
        int left = StoryClient.secondsLeft(q);
        if (left >= 0) {
            StoryUi.icon(g, StoryUi.ICON_TIMER, x, y);
            StoryUi.text(g, font, Component.translatable("story.lotmcraft.journal.time_left", StoryUi.time(left)), x + 13, y + 1,
                    left < 30 ? StoryUi.FAILED : StoryUi.TEXT);
            y += 13;
        }
        StoryUi.divider(g, x - 2, y, w + 2);
        y += 9;
        for (FormattedCharSequence seq : font.split(q.description(), w)) {
            if (y > bottom - 10) return;
            StoryUi.text(g, font, seq, x, y, StoryUi.TEXT);
            y += 10;
        }
        if (q.objectives().isEmpty()) return;
        y += 7;
        StoryUi.text(g, font, Component.translatable("story.lotmcraft.journal.objectives"), x, y, StoryUi.GOLD_DIM);
        y += 13;
        for (StoryView.ObjectiveView o : q.objectives()) {
            if (y > bottom - 10) return;
            if (o.locked()) {
                StoryUi.icon(g, StoryUi.ICON_BOX, x, y - 1);
                StoryUi.text(g, font, Component.literal("? ? ?"), x + 13, y, 0xFF5D5666);
                y += 12;
                continue;
            }
            boolean done = o.done();
            boolean counted = o.target() > 1;
            String count = counted ? Math.min(o.progress(), o.target()) + "/" + o.target() : "";
            List<FormattedCharSequence> lines = font.split(o.text(), w - 13 - (counted ? font.width(count) + 6 : 0));
            StoryUi.icon(g, done ? StoryUi.ICON_CHECK : StoryUi.ICON_BOX, x, y - 1);
            for (int i = 0; i < lines.size(); i++) StoryUi.text(g, font, lines.get(i), x + 13, y + i * 10, done ? StoryUi.DONE : StoryUi.TEXT);
            if (counted) {
                StoryUi.text(g, font, Component.literal(count), x + w - font.width(count), y, done ? StoryUi.DONE : StoryUi.GOLD_DIM);
                if (!done) StoryUi.bar(g, x + 13, y + lines.size() * 10, w - 13, o.progress(), o.target());
            }
            y += lines.size() * 10 + (counted && !done ? 7 : 3);
        }
    }
}
