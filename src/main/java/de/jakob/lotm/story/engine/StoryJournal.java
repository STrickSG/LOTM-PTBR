package de.jakob.lotm.story.engine;

import de.jakob.lotm.beyonders.acting.method.ActingDetectors;
import de.jakob.lotm.beyonders.acting.method.DayLog;
import de.jakob.lotm.beyonders.acting.method.trouble.TroubleInteractions;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.data.StoryText;
import de.jakob.lotm.story.network.StoryHistory;
import de.jakob.lotm.story.network.StoryNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StoryJournal {

    private StoryJournal() {}

    public static StoryHistory.Document resolve(StoryContext ctx, @Nullable ServerPlayer player, StoryDefinition.Document d) {
        List<Component> pages = new ArrayList<>(d.pages().size());
        for (StoryText page : d.pages()) pages.add(page.resolve(ctx, player));
        return new StoryHistory.Document(d.id(), d.title().resolve(ctx, player), d.author().resolve(ctx, player), d.style(), pages);
    }

    public static boolean relevant(StoryContext ctx, StoryDefinition.Document d) {
        return d.until() == null || !d.until().test(ctx);
    }

    public static List<StoryHistory.Document> documents(StoryContext ctx, ServerPlayer player) {
        List<StoryHistory.Document> out = new ArrayList<>();
        StoryContext pctx = ctx.withPlayer(player);
        for (String id : ctx.progress().documents()) {
            StoryDefinition.Document d = ctx.story().document(id);
            if (d != null && relevant(pctx, d)) out.add(resolve(pctx, player, d));
        }
        return out;
    }

    private static List<StoryDefinition.KnowledgeEntry> visibleEntries(StoryContext ctx) {
        List<StoryDefinition.KnowledgeEntry> out = new ArrayList<>();
        for (StoryDefinition.KnowledgeEntry e : ctx.story().knowledge().values()) {
            if (e.when().test(ctx) && (e.until() == null || !e.until().test(ctx))) out.add(e);
        }
        return out;
    }

    public static List<StoryHistory.Topic> topics(StoryContext ctx, ServerPlayer player) {
        StoryContext pctx = ctx.withPlayer(player);
        Map<String, List<StoryDefinition.KnowledgeEntry>> byTopic = new LinkedHashMap<>();
        for (StoryDefinition.KnowledgeEntry e : visibleEntries(pctx)) byTopic.computeIfAbsent(e.topic(), k -> new ArrayList<>()).add(e);
        List<StoryDefinition.KnowledgeTopic> order = new ArrayList<>(ctx.story().knowledgeTopics().values());
        order.sort(Comparator.comparingInt(StoryDefinition.KnowledgeTopic::order));
        List<StoryHistory.Topic> out = new ArrayList<>();
        for (StoryDefinition.KnowledgeTopic t : order) {
            List<StoryDefinition.KnowledgeEntry> entries = byTopic.get(t.id());
            if (entries == null || entries.isEmpty()) continue;
            entries.sort(Comparator.comparingInt(StoryDefinition.KnowledgeEntry::order));
            List<StoryHistory.Knowledge> resolved = new ArrayList<>();
            for (StoryDefinition.KnowledgeEntry e : entries) {
                resolved.add(new StoryHistory.Knowledge(e.title().resolve(pctx, player), e.text().resolve(pctx, player)));
            }
            out.add(new StoryHistory.Topic(t.title().resolve(pctx, player), resolved));
        }
        return out;
    }

    public static void give(StoryContext ctx, List<ServerPlayer> players, String id, boolean show) {
        StoryDefinition.Document d = ctx.story().document(id);
        if (d == null) return;
        boolean added = ctx.progress().documents().add(id);
        if (added) StoryManager.markDirty(ctx.progress());
        for (ServerPlayer p : players) {
            StoryContext pctx = ctx.withPlayer(p);
            StoryHistory.Document doc = resolve(pctx, p, d);
            if (added || show) {
                DayLog.add(p, "documents_read", 1f);
                ActingDetectors.event(p, "read_document", null);
                TroubleInteractions.readNearby(p);
            }
            if (show) {
                p.connection.send(new StoryNetwork.ShowDocument(doc));
                StoryDialogueGrace.dialogueSent(p);
            } else if (added) {
                p.connection.send(new StoryNetwork.Toast(StoryNetwork.Toast.DOCUMENT, doc.title(), Component.empty()));
            }
        }
    }

    static void announceKnowledge(MinecraftServer server, StoryDefinition story, StoryProgress progress, List<ServerPlayer> members) {
        if (story.knowledge().isEmpty()) return;
        StoryContext ctx = new StoryContext(server, story, progress, null, null);
        StoryDefinition.KnowledgeEntry first = null;
        for (StoryDefinition.KnowledgeEntry e : visibleEntries(ctx)) {
            if (progress.seenKnowledge().add(e.id()) && first == null) first = e;
        }
        if (first == null) return;
        StorySavedData.get(server).setDirty();
        StoryDefinition.KnowledgeTopic topic = story.knowledgeTopics().get(first.topic());
        for (ServerPlayer m : members) {
            Component title = topic != null ? topic.title().resolve(ctx, m) : first.title().resolve(ctx, m);
            m.connection.send(new StoryNetwork.Toast(StoryNetwork.Toast.KNOWLEDGE, title, Component.empty()));
        }
    }
}
