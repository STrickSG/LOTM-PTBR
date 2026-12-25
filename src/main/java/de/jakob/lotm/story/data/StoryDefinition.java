package de.jakob.lotm.story.data;

import com.google.gson.JsonObject;
import de.jakob.lotm.story.action.ChoiceAction;
import de.jakob.lotm.story.action.StoryAction;
import de.jakob.lotm.story.action.StoryActions;
import de.jakob.lotm.story.condition.StoryCondition;
import de.jakob.lotm.story.condition.StoryConditions;
import de.jakob.lotm.story.data.StoryMatchers.EntityMatcher;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class StoryDefinition {

    public enum Scope {
        PLAYER,
        TEAM,
        WORLD
    }

    public record Chapter(String id, StoryText title, StoryText description, List<StoryAction> onEnter) {}

    public record Interaction(String id, @Nullable EntityMatcher entity, @Nullable BlockTarget block, StoryCondition condition,
                              List<StoryAction> actions, boolean once, boolean cancel, int priority) {}

    public record BlockTarget(@Nullable String location, double radius, @Nullable StoryMatchers.BlockMatcher block) {}

    public record Barrier(String id, String location, double radius, StoryCondition activeWhen, List<StoryAction> onHit,
                          @Nullable ResourceLocation sound, int cooldownTicks, boolean keepOut, @Nullable String exit,
                          double floorDy) {}

    public record Area(String id, String location, double radius, StoryCondition activeWhen, List<Particles> particles,
                       float fogStart, float fogEnd, int fogColor, @Nullable ResourceLocation sound, int soundInterval,
                       float soundVolume, float soundPitch, List<Exclude> exclude, boolean noMobSpawns,
                       float darkness, int tint, float tintStrength, float vignette, float fogColorStrength) {}

    public record Particles(ResourceLocation type, int density, double spread, double fall) {}

    public record Document(String id, StoryText title, StoryText author, String style, List<StoryText> pages,
                           @Nullable StoryCondition until) {}

    public record KnowledgeTopic(String id, StoryText title, int order) {}

    public record KnowledgeEntry(String id, String topic, StoryText title, StoryText text, StoryCondition when,
                                 @Nullable StoryCondition until, int order) {}

    public record Exclude(String location, double radius) {}

    private final ResourceLocation id;
    private StoryText title = StoryText.EMPTY;
    private StoryText description = StoryText.EMPTY;
    private Scope scope = Scope.TEAM;
    private int sortOrder = 0;
    private final List<String> start = new ArrayList<>();
    private final Map<String, Chapter> chapters = new LinkedHashMap<>();
    private final Map<String, StoryQuest> quests = new LinkedHashMap<>();
    private final List<Interaction> interactions = new ArrayList<>();
    private final List<StoryAction> onStart = new ArrayList<>();
    private final List<StoryAction> onEnd = new ArrayList<>();
    private final List<StoryAction> worldSetup = new ArrayList<>();
    private final Map<String, Integer> initialVars = new LinkedHashMap<>();
    private final Map<String, ChoiceAction> choices = new LinkedHashMap<>();
    private final List<String> warnings = new ArrayList<>();
    private final Map<String, StoryLocationSpec> locations = new LinkedHashMap<>();
    private final Map<String, Barrier> barriers = new LinkedHashMap<>();
    private final Map<String, Area> areas = new LinkedHashMap<>();
    private final List<Area> atmosphere = new ArrayList<>();
    private final Map<String, Document> documents = new LinkedHashMap<>();
    private final Map<String, KnowledgeTopic> knowledgeTopics = new LinkedHashMap<>();
    private final Map<String, KnowledgeEntry> knowledge = new LinkedHashMap<>();

    /** One thing to build before the story starts, with the line the loading screen shows while it is built. */
    public record PrepareItem(String id, StoryText text) {}

    /** "prepare": what must exist before anyone plays (built behind a loading screen), plus the screen's text. */
    public record Prepare(StoryText title, List<PrepareItem> locations, List<PrepareItem> paths, List<StoryText> tips) {
        public boolean isEmpty() { return locations.isEmpty() && paths.isEmpty(); }
    }

    private Prepare prepare = new Prepare(StoryText.EMPTY, List.of(), List.of(), List.of());
    private final Map<String, StoryPathSpec> paths = new LinkedHashMap<>();
    private final JsonObject locationDefaults = new JsonObject();
    private final Map<String, StoryPathSpec.Style> pathStyles = new LinkedHashMap<>();

    StoryDefinition(ResourceLocation id) {
        this.id = id;
    }

    void readHeader(JsonObject json) {
        title = json.has("title") ? StoryText.parse(json.get("title")) : StoryText.of(id.toString());
        description = StoryText.parse(json.get("description"));
        scope = Scope.valueOf(StoryJson.getString(json, "scope", "team").toUpperCase(Locale.ROOT));
        sortOrder = StoryJson.getInt(json, "sort_order", 0);
        for (String s : StoryJson.stringList(json, "start")) {
            StoryParseContext.refQuest(s);
            start.add(s);
        }
        onStart.addAll(StoryActions.parseList(json.get("on_start")));
        onEnd.addAll(StoryActions.parseList(json.get("on_end")));
        if (json.has("world")) worldSetup.addAll(StoryActions.parseWorldBlock(json.getAsJsonObject("world")));
        if (json.has("variables")) {
            json.getAsJsonObject("variables").entrySet().forEach(e -> initialVars.put(e.getKey(), e.getValue().getAsInt()));
        }
    }

    void readContent(JsonObject json, StoryParseContext parse, String file) {
        if (json.has("chapters")) {
            for (JsonObject c : StoryJson.objectList(json.get("chapters"))) {
                String cid = StoryJson.requireString(c, "id");
                parse.setLocation(file + " > chapter '" + cid + "'");
                List<StoryAction> onEnter = new ArrayList<>();
                if (c.has("world")) onEnter.addAll(StoryActions.parseWorldBlock(c.getAsJsonObject("world")));
                onEnter.addAll(StoryActions.parseList(c.get("on_enter")));
                chapters.put(cid, new Chapter(cid, c.has("title") ? StoryText.parse(c.get("title")) : StoryText.of(cid),
                        StoryText.parse(c.get("description")), onEnter));
            }
        }
        if (json.has("choices")) {
            for (JsonObject c : StoryJson.objectList(json.get("choices"))) {
                String cid = StoryJson.getString(c, "id", "?");
                parse.setLocation(file + " > choice '" + cid + "'");
                try {
                    new ChoiceAction(c); // registers itself
                } catch (Exception e) {
                    warnings.add("Skipped choice '" + cid + "' in " + file + ": " + e.getMessage());
                }
            }
        }
        if (json.has("location_defaults")) {
            for (var e : json.getAsJsonObject("location_defaults").entrySet()) {
                if (!e.getKey().startsWith("_")) locationDefaults.add(e.getKey(), e.getValue().deepCopy());
            }
        }
        if (json.has("locations")) {
            for (var entry : json.getAsJsonObject("locations").entrySet()) {
                if (entry.getKey().startsWith("_")) continue;
                parse.setLocation(file + " > location '" + entry.getKey() + "'");
                try {
                    JsonObject spec = entry.getValue().getAsJsonObject().deepCopy();
                    for (var d : locationDefaults.entrySet()) if (!spec.has(d.getKey())) spec.add(d.getKey(), d.getValue().deepCopy());
                    locations.put(entry.getKey(), new StoryLocationSpec(entry.getKey(), spec));
                } catch (Exception e) {
                    warnings.add("Skipped location '" + entry.getKey() + "' in " + file + ": " + e.getMessage());
                }
            }
        }
        if (json.has("barriers")) {
            for (var entry : json.getAsJsonObject("barriers").entrySet()) {
                if (entry.getKey().startsWith("_")) continue;
                String bid = entry.getKey();
                parse.setLocation(file + " > barrier '" + bid + "'");
                try {
                    JsonObject b = entry.getValue().getAsJsonObject();
                    String loc = StoryJson.requireString(b, "location");
                    StoryParseContext.refLocation(loc);
                    barriers.put(bid, new Barrier(bid, loc, StoryJson.getDouble(b, "radius", 32),
                            StoryConditions.parseField(b, "active_when"), StoryActions.parseList(b.get("on_hit")),
                            b.has("sound") ? StoryJson.requireId(b, "sound") : ResourceLocation.withDefaultNamespace("ambient.soul_sand_valley.mood"),
                            StoryJson.getInt(b, "cooldown", 60), StoryJson.getBool(b, "keep_out", false),
                            refExit(StoryJson.getString(b, "exit", null)),
                            StoryJson.getDouble(b, "floor_dy", Double.NaN)));
                } catch (Exception e) {
                    warnings.add("Skipped barrier '" + bid + "' in " + file + ": " + e.getMessage());
                }
            }
        }
        if (json.has("prepare")) {
            parse.setLocation(file + " > prepare");
            JsonObject p = json.getAsJsonObject("prepare");
            List<PrepareItem> locs = new ArrayList<>(prepare.locations());
            List<PrepareItem> roads = new ArrayList<>(prepare.paths());
            List<StoryText> tips = new ArrayList<>(prepare.tips());
            for (var el : p.has("locations") ? p.getAsJsonArray("locations") : new com.google.gson.JsonArray()) {
                PrepareItem item = prepareItem(el);
                StoryParseContext.refLocation(item.id());
                locs.add(item);
            }
            for (var el : p.has("paths") ? p.getAsJsonArray("paths") : new com.google.gson.JsonArray()) roads.add(prepareItem(el));
            for (var el : p.has("tips") ? p.getAsJsonArray("tips") : new com.google.gson.JsonArray()) tips.add(StoryText.parse(el));
            prepare = new Prepare(p.has("title") ? StoryText.parse(p.get("title")) : prepare.title(), locs, roads, tips);
        }
        if (json.has("atmosphere")) {
            parse.setLocation(file + " > atmosphere");
            try {
                int n = 0;
                for (JsonObject a : StoryJson.objectList(json.get("atmosphere"))) atmosphere.add(parseArea("atmosphere#" + n++, a, true));
            } catch (Exception e) {
                warnings.add("Skipped atmosphere in " + file + ": " + e.getMessage());
            }
        }
        if (json.has("areas")) {
            for (var entry : json.getAsJsonObject("areas").entrySet()) {
                if (entry.getKey().startsWith("_")) continue;
                String aid = entry.getKey();
                parse.setLocation(file + " > area '" + aid + "'");
                try {
                    areas.put(aid, parseArea(aid, entry.getValue().getAsJsonObject(), false));
                } catch (Exception e) {
                    warnings.add("Skipped area '" + aid + "' in " + file + ": " + e.getMessage());
                }
            }
        }
        if (json.has("path_styles")) {
            for (var entry : json.getAsJsonObject("path_styles").entrySet()) {
                if (entry.getKey().startsWith("_")) continue;
                parse.setLocation(file + " > path style '" + entry.getKey() + "'");
                try {
                    pathStyles.put(entry.getKey(), new StoryPathSpec.Style(entry.getValue().getAsJsonObject()));
                } catch (Exception e) {
                    warnings.add("Skipped path style '" + entry.getKey() + "' in " + file + ": " + e.getMessage());
                }
            }
        }
        if (json.has("paths")) {
            for (var entry : json.getAsJsonObject("paths").entrySet()) {
                if (entry.getKey().startsWith("_")) continue;
                parse.setLocation(file + " > path '" + entry.getKey() + "'");
                try {
                    paths.put(entry.getKey(), new StoryPathSpec(entry.getKey(), entry.getValue().getAsJsonObject()));
                } catch (Exception e) {
                    warnings.add("Skipped path '" + entry.getKey() + "' in " + file + ": " + e.getMessage());
                }
            }
        }
        if (json.has("documents")) {
            for (var entry : json.getAsJsonObject("documents").entrySet()) {
                if (entry.getKey().startsWith("_")) continue;
                String did = entry.getKey();
                parse.setLocation(file + " > document '" + did + "'");
                try {
                    JsonObject d = entry.getValue().getAsJsonObject();
                    List<StoryText> pages = new ArrayList<>();
                    var pagesEl = d.get("pages");
                    if (pagesEl != null) {
                        if (pagesEl.isJsonArray()) pagesEl.getAsJsonArray().forEach(e -> pages.add(StoryText.parse(e)));
                        else pages.add(StoryText.parse(pagesEl));
                    }
                    documents.put(did, new Document(did, StoryText.parse(d.get("title")), StoryText.parse(d.get("author")),
                            StoryJson.getString(d, "style", "letter"), pages, d.has("until") ? StoryConditions.parseField(d, "until") : null));
                } catch (Exception e) {
                    warnings.add("Skipped document '" + did + "' in " + file + ": " + e.getMessage());
                }
            }
        }
        if (json.has("knowledge")) {
            JsonObject k = json.getAsJsonObject("knowledge");
            if (k.has("topics")) {
                for (var entry : k.getAsJsonObject("topics").entrySet()) {
                    if (entry.getKey().startsWith("_")) continue;
                    JsonObject t = entry.getValue().getAsJsonObject();
                    knowledgeTopics.put(entry.getKey(), new KnowledgeTopic(entry.getKey(), StoryText.parse(t.get("title")),
                            StoryJson.getInt(t, "order", knowledgeTopics.size())));
                }
            }
            if (k.has("entries")) {
                for (var entry : k.getAsJsonObject("entries").entrySet()) {
                    if (entry.getKey().startsWith("_")) continue;
                    String kid = entry.getKey();
                    parse.setLocation(file + " > knowledge '" + kid + "'");
                    try {
                        JsonObject e = entry.getValue().getAsJsonObject();
                        StoryCondition when = e.has("when") ? StoryConditions.parseField(e, "when")
                                : StoryConditions.parse(flagCondition("know." + kid));
                        knowledge.put(kid, new KnowledgeEntry(kid, StoryJson.requireString(e, "topic"), StoryText.parse(e.get("title")),
                                StoryText.parse(e.get("text")), when, e.has("until") ? StoryConditions.parseField(e, "until") : null,
                                StoryJson.getInt(e, "order", knowledge.size())));
                    } catch (Exception ex) {
                        warnings.add("Skipped knowledge entry '" + kid + "' in " + file + ": " + ex.getMessage());
                    }
                }
            }
        }
        if (json.has("quests")) {
            for (var entry : json.getAsJsonObject("quests").entrySet()) {
                if (entry.getKey().startsWith("_")) continue;
                String qid = entry.getKey();
                parse.setLocation(file + " > quest '" + qid + "'");
                try {
                    if (quests.containsKey(qid)) warnings.add("Quest '" + qid + "' is defined twice (" + file + ") - the later one wins");
                    quests.put(qid, new StoryQuest(qid, entry.getValue().getAsJsonObject()));
                } catch (Exception e) {
                    warnings.add("Skipped quest '" + qid + "' in " + file + ": " + e.getMessage());
                }
            }
        }
        if (json.has("interactions")) {
            int i = interactions.size();
            for (JsonObject o : StoryJson.objectList(json.get("interactions"))) {
                String iid = StoryJson.getString(o, "id", "interaction_" + i++);
                parse.setLocation(file + " > interaction '" + iid + "'");
                try {
                    EntityMatcher entity = null;
                    BlockTarget block = null;
                    if (o.has("block")) {
                        JsonObject b = o.get("block").isJsonObject() ? o.getAsJsonObject("block") : new JsonObject();
                        if (!o.get("block").isJsonObject()) b.add("block", o.get("block"));
                        String loc = StoryJson.getString(b, "location", null);
                        if (loc != null) StoryParseContext.refLocation(loc);
                        block = new BlockTarget(loc, StoryJson.getDouble(b, "radius", 1.5),
                                b.has("block") ? StoryMatchers.BlockMatcher.parse(b, "block") : null);
                    } else {
                        entity = EntityMatcher.parse(o.has("entity") && o.get("entity").isJsonObject() ? o.getAsJsonObject("entity") : o);
                    }
                    interactions.add(new Interaction(iid, entity, block, StoryConditions.parseField(o, "if"),
                            StoryActions.parseList(o.get("actions")), StoryJson.getBool(o, "once", false),
                            StoryJson.getBool(o, "cancel", true),
                            // "priority": higher first; idle lines ("..._idle") default to -5 so story beats always win
                            StoryJson.getInt(o, "priority", iid.endsWith("_idle") ? -5 : 0)));
                } catch (Exception e) {
                    warnings.add("Skipped interaction '" + iid + "' in " + file + ": " + e.getMessage());
                }
            }
        }
    }

    private static Area parseArea(String id, JsonObject a, boolean global) {
        String loc = global ? "" : StoryJson.requireString(a, "location");
        if (!global) StoryParseContext.refLocation(loc);
        List<Particles> particles = new ArrayList<>();
        for (JsonObject p : StoryJson.objectList(a.get("particles"))) {
            particles.add(new Particles(StoryJson.requireId(p, "type"), StoryJson.getInt(p, "density", 10),
                    StoryJson.getDouble(p, "spread", 16), StoryJson.getDouble(p, "fall", 0.03)));
        }
        float fogStart = -1, fogEnd = -1, fogColorStrength = 1;
        int fogColor = -1;
        if (a.has("fog")) {
            JsonObject fog = a.getAsJsonObject("fog");
            fogStart = StoryJson.getFloat(fog, "start", 4);
            fogEnd = StoryJson.getFloat(fog, "end", 40);
            fogColor = color(StoryJson.getString(fog, "color", null));
            fogColorStrength = StoryJson.getFloat(fog, "color_strength", 1f);
        }
        // Screen effects. -1 = not set (keep whatever applies around it).
        float darkness = StoryJson.getFloat(a, "darkness", -1);
        float vignette = StoryJson.getFloat(a, "vignette", -1);
        int tint = -1;
        float tintStrength = -1;
        if (a.has("tint")) {
            if (a.get("tint").isJsonObject()) {
                JsonObject t = a.getAsJsonObject("tint");
                tint = color(StoryJson.getString(t, "color", "#000000"));
                tintStrength = StoryJson.getFloat(t, "strength", 0.15f);
            } else {
                tint = color(a.get("tint").getAsString());
                tintStrength = 0.15f;
            }
        }
        ResourceLocation sound = null;
        int interval = 200;
        float volume = 0.6f, pitch = 1f;
        if (a.has("sound")) {
            JsonObject so = a.get("sound").isJsonObject() ? a.getAsJsonObject("sound") : null;
            sound = so != null ? StoryJson.requireId(so, "sound") : ResourceLocation.parse(a.get("sound").getAsString());
            if (so != null) {
                interval = StoryJson.getInt(so, "interval", 200);
                volume = StoryJson.getFloat(so, "volume", 0.6f);
                pitch = StoryJson.getFloat(so, "pitch", 1f);
            }
        }
        List<Exclude> exclude = new ArrayList<>();
        for (JsonObject e : StoryJson.objectList(a.get("exclude"))) {
            String el = StoryJson.requireString(e, "location");
            StoryParseContext.refLocation(el);
            exclude.add(new Exclude(el, StoryJson.getDouble(e, "radius", 2)));
        }
        return new Area(id, loc, StoryJson.getDouble(a, "radius", 48), StoryConditions.parseField(a, "active_when"), particles,
                fogStart, fogEnd, fogColor, sound, interval, volume, pitch, exclude, StoryJson.getBool(a, "no_mob_spawns", false),
                darkness, tint, tintStrength, vignette, fogColorStrength);
    }

    private static int color(@Nullable String hex) {
        if (hex == null) return -1;
        return Integer.parseInt(hex.replace("#", ""), 16) & 0xFFFFFF;
    }

    void finish(StoryParseContext parse) {
        // Files merge in no fixed order: unconditional fallbacks go after every conditional interaction
        // (stable sort, so the order inside the conditional and the fallback groups is kept).
        interactions.sort(java.util.Comparator.<Interaction>comparingInt(i -> i.condition() == StoryCondition.ALWAYS ? 1 : 0)
                .thenComparingInt(i -> -i.priority()));
        choices.putAll(parse.choices);
        warnings.addAll(parse.warnings);
        for (PrepareItem item : prepare.paths()) {
            if (!paths.containsKey(item.id())) warnings.add("\"prepare\" lists unknown path '" + item.id() + "'");
        }
        for (StoryParseContext.Reference ref : parse.references) {
            boolean ok = switch (ref.kind()) {
                case QUEST -> quests.containsKey(ref.id());
                case CHAPTER -> chapters.containsKey(ref.id());
                case CHOICE -> choices.containsKey(ref.id());
                case LOCATION -> locations.containsKey(ref.id());
            };
            if (!ok) warnings.add("Unknown " + ref.kind().name().toLowerCase(Locale.ROOT) + " '" + ref.id() + "' referenced at " + ref.location());
        }
        for (StoryPathSpec p : paths.values()) {
            if (p.styleRef != null && !pathStyles.containsKey(p.styleRef)) warnings.add("Path '" + p.id + "' uses unknown style '" + p.styleRef + "'");
            if (p.styleRef == null && p.inlineStyle == null) warnings.add("Path '" + p.id + "' has no style");
        }
        if (start.isEmpty()) warnings.add("Story has no 'start' quests - nothing will happen when it begins");
        for (KnowledgeEntry e : knowledge.values()) {
            if (!knowledgeTopics.containsKey(e.topic())) warnings.add("Knowledge entry '" + e.id() + "' uses unknown topic '" + e.topic() + "'");
        }
        for (String ref : parse.documentRefs) {
            if (!documents.containsKey(ref)) warnings.add("Unknown document '" + ref + "'");
        }
    }

    private static JsonObject flagCondition(String name) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "flag");
        o.addProperty("name", name);
        return o;
    }

    public ResourceLocation id() { return id; }
    public StoryText title() { return title; }
    public StoryText description() { return description; }
    public Scope scope() { return scope; }
    public int sortOrder() { return sortOrder; }
    public List<String> start() { return Collections.unmodifiableList(start); }
    public Map<String, Chapter> chapters() { return Collections.unmodifiableMap(chapters); }
    public @Nullable Chapter chapter(@Nullable String id) { return id == null ? null : chapters.get(id); }
    public Map<String, StoryQuest> quests() { return Collections.unmodifiableMap(quests); }
    public @Nullable StoryQuest quest(String id) { return quests.get(id); }
    public List<Interaction> interactions() { return Collections.unmodifiableList(interactions); }
    public List<StoryAction> onStart() { return onStart; }
    public List<StoryAction> onEnd() { return onEnd; }
    public List<StoryAction> worldSetup() { return worldSetup; }
    public Map<String, Integer> initialVars() { return initialVars; }
    public @Nullable ChoiceAction choice(String id) { return choices.get(id); }
    public Map<String, StoryLocationSpec> locations() { return Collections.unmodifiableMap(locations); }
    public @Nullable StoryLocationSpec location(String id) { return locations.get(id); }
    public Map<String, Barrier> barriers() { return Collections.unmodifiableMap(barriers); }
    public Map<String, Area> areas() { return Collections.unmodifiableMap(areas); }
    public List<Area> atmosphere() { return Collections.unmodifiableList(atmosphere); }
    public Prepare prepare() { return prepare; }
    public Map<String, Document> documents() { return Collections.unmodifiableMap(documents); }
    public @Nullable Document document(String id) { return documents.get(id); }
    public Map<String, KnowledgeTopic> knowledgeTopics() { return Collections.unmodifiableMap(knowledgeTopics); }
    public Map<String, KnowledgeEntry> knowledge() { return Collections.unmodifiableMap(knowledge); }

    private static PrepareItem prepareItem(com.google.gson.JsonElement el) {
        if (el.isJsonObject()) {
            JsonObject o = el.getAsJsonObject();
            return new PrepareItem(StoryJson.requireString(o, "id"), StoryText.parse(o.get("text")));
        }
        return new PrepareItem(el.getAsString(), StoryText.EMPTY);
    }
    public Map<String, StoryPathSpec> paths() { return Collections.unmodifiableMap(paths); }
    public @Nullable StoryPathSpec.Style pathStyle(StoryPathSpec path) {
        return path.inlineStyle != null ? path.inlineStyle : path.styleRef == null ? null : pathStyles.get(path.styleRef);
    }

    public Map<String, StoryPathSpec.Style> pathStyles() {
        return Collections.unmodifiableMap(pathStyles);
    }
    public List<String> warnings() { return Collections.unmodifiableList(warnings); }

    private static @Nullable String refExit(@Nullable String location) {
        if (location != null) StoryParseContext.refLocation(location);
        return location;
    }
}
