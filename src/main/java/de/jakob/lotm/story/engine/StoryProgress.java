package de.jakob.lotm.story.engine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class StoryProgress {

    public record PendingChoice(int token, String choiceId, @Nullable UUID onlyPlayer, @Nullable String quest) {}

    public record LogEntry(int kind, String chapter, long time, String speaker, List<String> lines, String extra, String who) {
        public static final int DIALOGUE = 0, CHOICE = 1, CHAPTER = 2, QUEST_STARTED = 3, QUEST_COMPLETED = 4,
                QUEST_FAILED = 5, ENDING = 6;

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putInt("Kind", kind);
            t.putString("Chapter", chapter);
            t.putLong("Time", time);
            t.putString("Speaker", speaker);
            t.put("Lines", stringList(lines));
            if (!extra.isEmpty()) t.putString("Extra", extra);
            if (!who.isEmpty()) t.putString("Who", who);
            return t;
        }

        static LogEntry load(CompoundTag t) {
            List<String> lines = new ArrayList<>();
            readStrings(t.getList("Lines", Tag.TAG_STRING), lines);
            return new LogEntry(t.getInt("Kind"), t.getString("Chapter"), t.getLong("Time"), t.getString("Speaker"), lines,
                    t.getString("Extra"), t.getString("Who"));
        }
    }

    public static final int LOG_LIMIT = 600;

    private final String storyId;
    private final String groupKey;
    private boolean started;
    private boolean finished;
    private @Nullable String ending;
    private @Nullable String chapter;
    private final LinkedHashMap<String, QuestState> active = new LinkedHashMap<>();
    private final LinkedHashSet<String> completed = new LinkedHashSet<>();
    private final LinkedHashSet<String> failed = new LinkedHashSet<>();
    private final Map<String, Integer> vars = new HashMap<>();
    private final Map<String, String> texts = new HashMap<>();
    private final Map<String, String> choiceResults = new HashMap<>();
    private final LinkedHashMap<Integer, PendingChoice> pendingChoices = new LinkedHashMap<>();
    private int nextToken = 1;
    private final Set<String> usedInteractions = new HashSet<>();
    // id -> [location, name as JSON ("" = none)]
    private final java.util.LinkedHashMap<String, String[]> waypoints = new java.util.LinkedHashMap<>();
    private final Set<UUID> members = new LinkedHashSet<>();
    private final Map<UUID, List<String>> pendingRewards = new HashMap<>();
    private final List<LogEntry> log = new ArrayList<>();
    private final LinkedHashSet<String> documents = new LinkedHashSet<>();
    private final Set<String> seenKnowledge = new HashSet<>();

    public record PendingDelay(long id, String key, long due, @Nullable UUID player, @Nullable String quest, boolean personal) {}

    private final Map<Long, PendingDelay> delays = new LinkedHashMap<>();
    private long nextDelayId = 1;

    public PendingDelay addDelay(String key, long due, @Nullable UUID player, @Nullable String quest, boolean personal) {
        PendingDelay d = new PendingDelay(nextDelayId++, key, due, player, quest, personal);
        delays.put(d.id(), d);
        return d;
    }

    public boolean takeDelay(long id) {
        return delays.remove(id) != null;
    }

    public List<PendingDelay> delays() {
        return new ArrayList<>(delays.values());
    }

    public StoryProgress(String storyId, String groupKey) {
        this.storyId = storyId;
        this.groupKey = groupKey;
    }

    public String storyId() { return storyId; }
    public String groupKey() { return groupKey; }
    public boolean started() { return started; }
    public void setStarted(boolean started) { this.started = started; }
    public boolean finished() { return finished; }
    public @Nullable String ending() { return ending; }
    public void finish(String ending) { this.finished = true; this.ending = ending; }
    public @Nullable String chapter() { return chapter; }
    public void setChapter(@Nullable String chapter) { this.chapter = chapter; }

    public Map<String, QuestState> active() { return active; }
    public Set<String> completed() { return completed; }
    public Set<String> failed() { return failed; }
    public boolean isActive(String quest) { return active.containsKey(quest); }
    public boolean isCompleted(String quest) { return completed.contains(quest); }
    public boolean isFailed(String quest) { return failed.contains(quest); }

    public int getVar(String name) { return vars.getOrDefault(name, 0); }
    public void setVar(String name, int value) { vars.put(name, value); }
    public Map<String, Integer> vars() { return vars; }

    public @Nullable String getText(String name) { return texts.get(name); }
    public void setText(String name, String value) { texts.put(name, value); }
    public Map<String, String> texts() { return texts; }

    public String display(String name) {
        String t = texts.get(name);
        return t != null ? t : String.valueOf(getVar(name));
    }

    public @Nullable String choiceResult(String choiceId) { return choiceResults.get(choiceId); }
    public void setChoiceResult(String choiceId, String option) { choiceResults.put(choiceId, option); }

    public Map<Integer, PendingChoice> pendingChoices() { return pendingChoices; }

    public PendingChoice addPendingChoice(String choiceId, @Nullable UUID onlyPlayer, @Nullable String quest) {
        pendingChoices.values().removeIf(p -> p.choiceId().equals(choiceId));
        PendingChoice pending = new PendingChoice(nextToken++, choiceId, onlyPlayer, quest);
        pendingChoices.put(pending.token(), pending);
        return pending;
    }

    public Set<String> usedInteractions() { return usedInteractions; }
    public java.util.LinkedHashMap<String, String[]> waypoints() { return waypoints; }
    public LinkedHashSet<String> documents() { return documents; }
    public Set<String> seenKnowledge() { return seenKnowledge; }
    public Set<UUID> members() { return members; }
    public Map<UUID, List<String>> pendingRewards() { return pendingRewards; }

    public List<LogEntry> log() { return log; }

    public void addLog(LogEntry entry) {
        log.add(entry);
        if (log.size() > LOG_LIMIT) log.subList(0, log.size() - LOG_LIMIT).clear();
    }

    // Bumped by every reset so delayed actions scheduled before it are dropped; not saved, like the delays
    private int epoch;

    public int epoch() {
        return epoch;
    }

    public void reset() {
        epoch++;
        started = false;
        finished = false;
        ending = null;
        chapter = null;
        active.clear();
        completed.clear();
        failed.clear();
        vars.clear();
        texts.clear();
        choiceResults.clear();
        pendingChoices.clear();
        usedInteractions.clear();
        waypoints.clear();
        pendingRewards.clear();
        log.clear();
        delays.clear();
        documents.clear();
        seenKnowledge.clear();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Story", storyId);
        tag.putString("Group", groupKey);
        tag.putBoolean("Started", started);
        tag.putBoolean("Finished", finished);
        if (ending != null) tag.putString("Ending", ending);
        if (chapter != null) tag.putString("Chapter", chapter);

        CompoundTag activeTag = new CompoundTag();
        active.forEach((k, v) -> activeTag.put(k, v.save()));
        tag.put("Active", activeTag);
        tag.put("Completed", stringList(completed));
        tag.put("Failed", stringList(failed));

        CompoundTag varsTag = new CompoundTag();
        vars.forEach(varsTag::putInt);
        tag.put("Vars", varsTag);
        CompoundTag textsTag = new CompoundTag();
        texts.forEach(textsTag::putString);
        tag.put("Texts", textsTag);

        CompoundTag choicesTag = new CompoundTag();
        choiceResults.forEach(choicesTag::putString);
        tag.put("Choices", choicesTag);

        ListTag pendingTag = new ListTag();
        for (PendingChoice p : pendingChoices.values()) {
            CompoundTag c = new CompoundTag();
            c.putInt("Token", p.token());
            c.putString("Choice", p.choiceId());
            if (p.onlyPlayer() != null) c.putUUID("Player", p.onlyPlayer());
            if (p.quest() != null) c.putString("Quest", p.quest());
            pendingTag.add(c);
        }
        tag.put("Pending", pendingTag);
        tag.putInt("NextToken", nextToken);

        tag.put("Interactions", stringList(usedInteractions));
        CompoundTag waypointsTag = new CompoundTag();
        waypoints.forEach((id, w) -> {
            CompoundTag c = new CompoundTag();
            c.putString("Location", w[0]);
            c.putString("Name", w[1]);
            waypointsTag.put(id, c);
        });
        tag.put("Waypoints", waypointsTag);

        ListTag membersTag = new ListTag();
        members.forEach(uuid -> membersTag.add(NbtUtils.createUUID(uuid)));
        tag.put("Members", membersTag);

        CompoundTag rewardsTag = new CompoundTag();
        pendingRewards.forEach((uuid, quests) -> rewardsTag.put(uuid.toString(), stringList(quests)));
        tag.put("PendingRewards", rewardsTag);

        ListTag logTag = new ListTag();
        for (LogEntry e : log) logTag.add(e.save());
        tag.put("Log", logTag);
        tag.put("Documents", stringList(documents));
        tag.put("SeenKnowledge", stringList(seenKnowledge));

        ListTag delaysTag = new ListTag();
        for (PendingDelay d : delays.values()) {
            CompoundTag c = new CompoundTag();
            c.putLong("Id", d.id());
            c.putString("Key", d.key());
            c.putLong("Due", d.due());
            if (d.player() != null) c.putUUID("Player", d.player());
            if (d.quest() != null) c.putString("Quest", d.quest());
            if (d.personal()) c.putBoolean("Personal", true);
            delaysTag.add(c);
        }
        tag.put("Delays", delaysTag);
        tag.putLong("NextDelay", nextDelayId);
        return tag;
    }

    public static StoryProgress load(CompoundTag tag) {
        StoryProgress p = new StoryProgress(tag.getString("Story"), tag.getString("Group"));
        p.started = tag.getBoolean("Started");
        p.finished = tag.getBoolean("Finished");
        p.ending = tag.contains("Ending") ? tag.getString("Ending") : null;
        p.chapter = tag.contains("Chapter") ? tag.getString("Chapter") : null;

        CompoundTag activeTag = tag.getCompound("Active");
        for (String key : activeTag.getAllKeys()) p.active.put(key, QuestState.load(activeTag.getCompound(key)));
        readStrings(tag.getList("Completed", Tag.TAG_STRING), p.completed);
        readStrings(tag.getList("Failed", Tag.TAG_STRING), p.failed);

        CompoundTag varsTag = tag.getCompound("Vars");
        for (String key : varsTag.getAllKeys()) p.vars.put(key, varsTag.getInt(key));
        CompoundTag textsTag = tag.getCompound("Texts");
        for (String key : textsTag.getAllKeys()) p.texts.put(key, textsTag.getString(key));
        CompoundTag choicesTag = tag.getCompound("Choices");
        for (String key : choicesTag.getAllKeys()) p.choiceResults.put(key, choicesTag.getString(key));

        for (Tag t : tag.getList("Pending", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            PendingChoice pc = new PendingChoice(c.getInt("Token"), c.getString("Choice"),
                    c.hasUUID("Player") ? c.getUUID("Player") : null, c.contains("Quest") ? c.getString("Quest") : null);
            p.pendingChoices.put(pc.token(), pc);
        }
        p.nextToken = Math.max(1, tag.getInt("NextToken"));

        readStrings(tag.getList("Interactions", Tag.TAG_STRING), p.usedInteractions);
        CompoundTag waypointsTag = tag.getCompound("Waypoints");
        for (String key : waypointsTag.getAllKeys()) {
            CompoundTag c = waypointsTag.getCompound(key);
            p.waypoints.put(key, new String[]{c.getString("Location"), c.getString("Name")});
        }
        for (Tag t : tag.getList("Members", Tag.TAG_INT_ARRAY)) p.members.add(NbtUtils.loadUUID(t));

        CompoundTag rewardsTag = tag.getCompound("PendingRewards");
        for (String key : rewardsTag.getAllKeys()) {
            List<String> quests = new ArrayList<>();
            readStrings(rewardsTag.getList(key, Tag.TAG_STRING), quests);
            try {
                p.pendingRewards.put(UUID.fromString(key), quests);
            } catch (IllegalArgumentException ignored) {
            }
        }
        for (Tag t : tag.getList("Log", Tag.TAG_COMPOUND)) p.log.add(LogEntry.load((CompoundTag) t));
        readStrings(tag.getList("Documents", Tag.TAG_STRING), p.documents);
        readStrings(tag.getList("SeenKnowledge", Tag.TAG_STRING), p.seenKnowledge);
        for (Tag t : tag.getList("Delays", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            PendingDelay d = new PendingDelay(c.getLong("Id"), c.getString("Key"), c.getLong("Due"),
                    c.hasUUID("Player") ? c.getUUID("Player") : null, c.contains("Quest") ? c.getString("Quest") : null,
                    c.getBoolean("Personal"));
            p.delays.put(d.id(), d);
        }
        long maxId = 0;
        for (Long id : p.delays.keySet()) maxId = Math.max(maxId, id);
        p.nextDelayId = Math.max(Math.max(1, tag.getLong("NextDelay")), maxId + 1);
        return p;
    }

    private static ListTag stringList(Iterable<String> values) {
        ListTag list = new ListTag();
        values.forEach(v -> list.add(StringTag.valueOf(v)));
        return list;
    }

    private static void readStrings(ListTag list, java.util.Collection<String> out) {
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
    }
}
