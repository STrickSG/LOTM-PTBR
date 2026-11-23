package de.jakob.lotm.story.engine;

import de.jakob.lotm.story.action.ChoiceAction;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.data.StoryQuest;
import de.jakob.lotm.story.data.StoryText;
import de.jakob.lotm.story.engine.StoryProgress.LogEntry;
import de.jakob.lotm.story.network.StoryHistory;
import de.jakob.lotm.story.objective.StoryObjective;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class StoryLog {

    private StoryLog() {}

    public static void dialogue(StoryContext ctx, Component speaker, List<Component> lines) {
        add(ctx, LogEntry.DIALOGUE, speaker, lines, Component.empty(), "");
    }

    public static void choice(StoryContext ctx, ChoiceAction choice, ChoiceAction.Option option, ServerPlayer who) {
        List<Component> lines = new ArrayList<>();
        for (StoryText line : choice.lines()) lines.add(line.resolve(ctx, who));
        add(ctx, LogEntry.CHOICE, choice.speaker().resolve(ctx, who), lines, option.text().resolve(ctx, who),
                who.getGameProfile().getName());
    }

    public static void chapter(StoryContext ctx, StoryDefinition.Chapter chapter) {
        ServerPlayer viewer = viewer(ctx);
        Component description = chapter.description().resolve(ctx, viewer);
        add(ctx, LogEntry.CHAPTER, chapter.title().resolve(ctx, viewer),
                description.getString().isEmpty() ? List.of() : List.of(description), Component.empty(), "");
    }

    public static void quest(StoryContext ctx, int kind, StoryQuest quest) {
        if (quest.hidden() || quest.silent()) return;
        add(ctx, kind, quest.title().resolve(ctx, viewer(ctx)), List.of(), Component.empty(), "");
    }

    public static void ending(StoryContext ctx, String ending) {
        add(ctx, LogEntry.ENDING, ctx.story().title().resolve(ctx, viewer(ctx)), List.of(), Component.literal(ending), "");
    }

    private static @Nullable ServerPlayer viewer(StoryContext ctx) {
        if (ctx.player() != null) return ctx.player();
        List<ServerPlayer> members = ctx.members();
        return members.isEmpty() ? null : members.get(0);
    }

    private static void add(StoryContext ctx, int kind, Component speaker, List<Component> lines, Component extra, String who) {
        StoryProgress p = ctx.progress();
        if (p.groupKey().startsWith("#")) return; // world settings run with a throw-away progress
        MinecraftServer server = ctx.server();
        String sp = json(server, speaker);
        List<String> ls = new ArrayList<>(lines.size());
        for (Component c : lines) ls.add(json(server, c));
        String ex = extra.getString().isEmpty() ? "" : json(server, extra);
        if (!p.log().isEmpty()) {
            LogEntry last = p.log().get(p.log().size() - 1);
            if (last.kind() == kind && last.speaker().equals(sp) && last.lines().equals(ls) && last.extra().equals(ex)) return;
        }
        p.addLog(new LogEntry(kind, p.chapter() == null ? "" : p.chapter(), server.overworld().getGameTime(), sp, ls, ex, who));
        StoryManager.markDirty(p);
    }

    private static String json(MinecraftServer server, Component c) {
        return Component.Serializer.toJson(c, server.registryAccess());
    }

    private static Component parse(MinecraftServer server, String s) {
        if (s == null || s.isEmpty()) return Component.empty();
        try {
            Component c = Component.Serializer.fromJson(s, server.registryAccess());
            return c == null ? Component.empty() : c;
        } catch (Exception e) {
            return Component.literal(s);
        }
    }

    private static final class Visit {
        final String chapterId;
        final Component title;
        final Component description;
        final List<StoryHistory.Item> items = new ArrayList<>();
        final Set<String> seen = new HashSet<>();

        Visit(String chapterId, Component title, Component description) {
            this.chapterId = chapterId;
            this.title = title;
            this.description = description;
        }

        void add(StoryHistory.Item item) {
            if (item.kind() != StoryHistory.Item.DECISION && !seen.add(item.kind() + "|" + item.text().getString())) return;
            items.add(item);
        }
    }

    public static StoryHistory build(ServerPlayer player) {
        StoryContext ctx = StoryManager.contextFor(player);
        if (ctx == null) return StoryHistory.EMPTY;
        MinecraftServer server = ctx.server();
        StoryProgress p = ctx.progress();
        StoryDefinition story = ctx.story();

        List<StoryHistory.Entry> log = new ArrayList<>(p.log().size());
        List<Visit> visits = new ArrayList<>();
        Visit visit = null;
        for (LogEntry e : p.log()) {
            Component speaker = parse(server, e.speaker());
            List<Component> lines = new ArrayList<>(e.lines().size());
            for (String l : e.lines()) lines.add(parse(server, l));
            Component extra = parse(server, e.extra());
            log.add(new StoryHistory.Entry(e.kind(), speaker, lines, extra, e.who()));

            if (e.kind() == LogEntry.CHAPTER) {
                visit = new Visit(e.chapter(), speaker, lines.isEmpty() ? Component.empty() : lines.get(0));
                visits.add(visit);
                continue;
            }
            int itemKind = switch (e.kind()) {
                case LogEntry.QUEST_COMPLETED -> StoryHistory.Item.COMPLETED;
                case LogEntry.QUEST_FAILED -> StoryHistory.Item.FAILED;
                case LogEntry.CHOICE -> StoryHistory.Item.DECISION;
                default -> -1;
            };
            if (itemKind < 0) continue;
            if (visit == null) {
                visit = chapterVisit(ctx, player, e.chapter());
                visits.add(visit);
            }
            if (itemKind == StoryHistory.Item.DECISION) visit.add(new StoryHistory.Item(itemKind, extra, speaker));
            else visit.add(new StoryHistory.Item(itemKind, speaker, Component.empty()));
        }

        String current = p.chapter() == null ? "" : p.chapter();
        if (visit == null || !visit.chapterId.equals(current) && !current.isEmpty()) {
            visit = chapterVisit(ctx, player, current);
            visits.add(visit);
        }
        for (Map.Entry<String, QuestState> entry : p.active().entrySet()) {
            StoryQuest quest = story.quest(entry.getKey());
            if (quest == null || quest.hidden()) continue;
            StoryContext qctx = ctx.withQuest(quest.id());
            Component next = Component.empty();
            for (int i = 0; i < quest.objectives().size(); i++) {
                StoryObjective o = quest.objectives().get(i);
                if (o.hidden() || entry.getValue().get(i) >= o.count()) continue;
                next = o.describe(qctx, player);
                break;
            }
            visit.add(new StoryHistory.Item(StoryHistory.Item.ACTIVE, quest.title().resolve(qctx, player), next));
        }

        List<StoryHistory.Chapter> chapters = new ArrayList<>(visits.size());
        for (int i = 0; i < visits.size(); i++) {
            Visit v = visits.get(i);
            chapters.add(new StoryHistory.Chapter(v.title, v.description, i == visits.size() - 1 && !p.finished(), v.items));
        }
        return new StoryHistory(log, chapters, p.finished(), StoryJournal.documents(ctx, player), StoryJournal.topics(ctx, player));
    }

    private static Visit chapterVisit(StoryContext ctx, ServerPlayer player, String chapterId) {
        StoryDefinition.Chapter chapter = ctx.story().chapter(chapterId.isEmpty() ? null : chapterId);
        if (chapter == null) return new Visit(chapterId, Component.translatable("story.lotmcraft.journal.prologue"), Component.empty());
        return new Visit(chapterId, chapter.title().resolve(ctx, player), chapter.description().resolve(ctx, player));
    }
}
