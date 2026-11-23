package de.jakob.lotm.story.data;

import de.jakob.lotm.story.action.ChoiceAction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StoryParseContext {

    // Parsing runs on a single thread during data-pack reload, so a static holder is enough
    private static StoryParseContext current;

    public final Map<String, ChoiceAction> choices = new LinkedHashMap<>();
    public final List<Reference> references = new ArrayList<>();
    public final List<String> warnings = new ArrayList<>();
    public final List<String> documentRefs = new ArrayList<>();
    private String location = "?";

    public record Reference(Kind kind, String id, String location) {}

    public enum Kind { QUEST, CHAPTER, CHOICE, LOCATION }

    public static StoryParseContext begin() {
        current = new StoryParseContext();
        return current;
    }

    public static void end() {
        current = null;
    }

    public static StoryParseContext get() {
        if (current == null) current = new StoryParseContext(); // parsing outside of a reload (e.g. tests)
        return current;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String location() {
        return location;
    }

    public static void refQuest(String id) {
        StoryParseContext ctx = get();
        ctx.references.add(new Reference(Kind.QUEST, id, ctx.location));
    }

    public static void refChapter(String id) {
        StoryParseContext ctx = get();
        ctx.references.add(new Reference(Kind.CHAPTER, id, ctx.location));
    }

    public static void refChoice(String id) {
        StoryParseContext ctx = get();
        ctx.references.add(new Reference(Kind.CHOICE, id, ctx.location));
    }

    public static void refLocation(String id) {
        StoryParseContext ctx = get();
        int dot = id.indexOf('.');
        ctx.references.add(new Reference(Kind.LOCATION, dot < 0 ? id : id.substring(0, dot), ctx.location));
    }

    public static void refDocument(String id) {
        get().documentRefs.add(id);
    }

    public static void registerChoice(ChoiceAction choice) {
        StoryParseContext ctx = get();
        if (ctx.choices.containsKey(choice.id())) {
            ctx.warnings.add("Duplicate choice id '" + choice.id() + "' at " + ctx.location);
        }
        ctx.choices.put(choice.id(), choice);
    }
}
