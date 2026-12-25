package de.jakob.lotm.story.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.jakob.lotm.story.action.StoryAction;
import de.jakob.lotm.story.action.StoryActions;
import de.jakob.lotm.story.condition.StoryCondition;
import de.jakob.lotm.story.condition.StoryConditions;
import de.jakob.lotm.story.objective.StoryObjective;
import de.jakob.lotm.story.objective.StoryObjectives;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class StoryQuest {

    public enum Mode {
        ALL,
        ANY,
        SEQUENTIAL
    }

    public enum NextMode {
        ALL,
        FIRST
    }

    public record Next(String quest, StoryCondition condition) {}

    private final String id;
    private final @Nullable String chapter;
    private final StoryText title;
    private final StoryText description;
    private final boolean hidden;
    private final boolean silent;
    private final boolean repeatable;
    private final int requiresSequence;
    private final Mode mode;
    private final List<StoryObjective> objectives;
    private final List<StoryAction> onStart;
    private final List<StoryAction> onComplete;
    private final List<Waypoint> waypoints;
    private final List<String> leash;
    private final int everySeconds;
    private final List<StoryAction> everyActions;
    public int everySeconds() { return everySeconds; }
    public List<StoryAction> everyActions() { return everyActions; }

    public record Waypoint(String location, @Nullable StoryText name) {}
    private final List<StoryAction> onFail;
    private final List<StoryAction> rewards;
    private final @Nullable StoryCondition startWhen;
    private final @Nullable StoryCondition failWhen;
    private final int timeLimitSeconds;
    private final List<Next> next;
    private final NextMode nextMode;
    private final List<Next> nextOnFail;

    public StoryQuest(String id, JsonObject json) {
        this.id = id;
        this.chapter = StoryJson.getString(json, "chapter", null);
        if (chapter != null) StoryParseContext.refChapter(chapter);
        this.title = json.has("title") ? StoryText.parse(json.get("title")) : StoryText.of(id);
        this.description = StoryText.parse(json.get("description"));
        this.hidden = StoryJson.getBool(json, "hidden", false);
        this.silent = StoryJson.getBool(json, "silent", hidden);
        this.repeatable = StoryJson.getBool(json, "repeatable", false);
        this.requiresSequence = StoryJson.getInt(json, "requires_sequence", -1);
        if (requiresSequence >= 0) StoryParseContext.refQuest(gateQuest(requiresSequence));
        this.mode = Mode.valueOf(StoryJson.getString(json, "mode", "all").toUpperCase(Locale.ROOT));
        this.objectives = new ArrayList<>();
        for (JsonObject o : StoryJson.objectList(json.get("objectives"))) objectives.add(StoryObjectives.parse(o));
        this.onStart = new ArrayList<>();
        if (json.has("world")) onStart.addAll(StoryActions.parseWorldBlock(json.getAsJsonObject("world")));
        onStart.addAll(StoryActions.parseList(json.get("on_start")));
        this.onComplete = StoryActions.parseList(json.get("on_complete"));
        if (json.has("every")) {
            JsonObject every = json.getAsJsonObject("every");
            this.everySeconds = Math.max(1, StoryJson.getInt(every, "seconds", 5));
            this.everyActions = StoryActions.parseList(every.get("actions"));
        } else {
            this.everySeconds = 0;
            this.everyActions = List.of();
        }
        this.leash = StoryJson.stringList(json, "leash");
        this.waypoints = new ArrayList<>();
        for (com.google.gson.JsonElement w : json.has("waypoints") ? json.getAsJsonArray("waypoints") : new com.google.gson.JsonArray()) {
            if (w.isJsonPrimitive()) {
                waypoints.add(new Waypoint(w.getAsString(), null));
            } else if (w.isJsonObject()) {
                JsonObject o = w.getAsJsonObject();
                waypoints.add(new Waypoint(StoryJson.requireString(o, "location"), o.has("name") ? StoryText.parse(o.get("name")) : null));
            }
        }
        for (Waypoint w : waypoints) StoryParseContext.refLocation(w.location());
        this.onFail = StoryActions.parseList(json.get("on_fail"));
        this.rewards = StoryActions.parseList(json.get("rewards"));
        this.startWhen = json.has("start_when") ? StoryConditions.parseField(json, "start_when") : null;
        this.failWhen = json.has("fail_when") ? StoryConditions.parseField(json, "fail_when") : null;
        this.timeLimitSeconds = StoryJson.getInt(json, "time_limit", 0);
        this.next = parseNext(json.get("next"));
        this.nextMode = NextMode.valueOf(StoryJson.getString(json, "next_mode", "all").toUpperCase(Locale.ROOT));
        this.nextOnFail = parseNext(json.get("next_on_fail"));
    }

    private static List<Next> parseNext(@Nullable JsonElement el) {
        List<Next> out = new ArrayList<>();
        if (el == null || el.isJsonNull()) return out;
        List<JsonElement> entries = new ArrayList<>();
        if (el.isJsonArray()) el.getAsJsonArray().forEach(entries::add);
        else entries.add(el);
        for (JsonElement e : entries) {
            if (e.isJsonPrimitive()) {
                StoryParseContext.refQuest(e.getAsString());
                out.add(new Next(e.getAsString(), StoryCondition.ALWAYS));
            } else {
                JsonObject o = e.getAsJsonObject();
                String quest = StoryJson.requireString(o, "quest");
                StoryParseContext.refQuest(quest);
                out.add(new Next(quest, StoryConditions.parseField(o, "if")));
            }
        }
        return out;
    }

    public String id() { return id; }
    public @Nullable String chapter() { return chapter; }
    public StoryText title() { return title; }
    public StoryText description() { return description; }
    public boolean hidden() { return hidden; }
    public boolean silent() { return silent; }
    public boolean repeatable() { return repeatable; }
    public int requiresSequence() { return requiresSequence; }
    public static String gateQuest(int sequence) { return "seq_gate_" + sequence; }
    public Mode mode() { return mode; }
    public List<StoryObjective> objectives() { return objectives; }
    public List<StoryAction> onStart() { return onStart; }
    public List<StoryAction> onComplete() { return onComplete; }
    public List<Waypoint> waypoints() { return waypoints; }
    /** Tags of enemies kept close to the players while this quest is active. */
    public List<String> leash() { return leash; }
    public List<StoryAction> onFail() { return onFail; }
    public List<StoryAction> rewards() { return rewards; }
    public @Nullable StoryCondition startWhen() { return startWhen; }
    public @Nullable StoryCondition failWhen() { return failWhen; }
    public int timeLimitSeconds() { return timeLimitSeconds; }
    public List<Next> next() { return next; }
    public NextMode nextMode() { return nextMode; }
    public List<Next> nextOnFail() { return nextOnFail; }
}
