package de.jakob.lotm.story.action;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.jakob.lotm.story.condition.StoryCondition;
import de.jakob.lotm.story.condition.StoryConditions;
import de.jakob.lotm.story.data.StoryJson;
import de.jakob.lotm.story.data.StoryParseContext;
import de.jakob.lotm.story.data.StoryText;
import de.jakob.lotm.story.engine.StoryContext;
import de.jakob.lotm.story.engine.StoryManager;

import java.util.ArrayList;
import java.util.List;

public final class ChoiceAction implements StoryAction {

    private final String id;
    private final StoryText speaker;
    private final List<StoryText> lines;
    private final List<Option> options;
    private final boolean onlyTriggeringPlayer;

    public record Option(String id, StoryText text, StoryCondition condition, StoryCondition visible, List<StoryAction> actions) {}

    public ChoiceAction(JsonObject json) {
        this.id = StoryJson.requireString(json, "id");
        this.speaker = StoryText.parse(json.get("speaker"));
        this.lines = parseLines(json);
        this.onlyTriggeringPlayer = "self".equalsIgnoreCase(StoryJson.getString(json, "decided_by", "first"));
        this.options = new ArrayList<>();
        int i = 0;
        for (JsonObject o : StoryJson.objectList(json.get("options"))) {
            String optionId = StoryJson.getString(o, "id", String.valueOf(i));
            options.add(new Option(optionId, StoryText.parse(o.get("text")),
                    StoryConditions.parseField(o, "if"), StoryConditions.parseField(o, "visible_if"),
                    StoryActions.parseList(o.get("actions"))));
            i++;
        }
        if (options.isEmpty()) throw new JsonParseException("Choice '" + id + "' has no options");
        StoryParseContext.registerChoice(this);
    }

    static List<StoryText> parseLines(JsonObject json) {
        List<StoryText> out = new ArrayList<>();
        var el = json.has("lines") ? json.get("lines") : json.get("text");
        if (el == null) return out;
        if (el.isJsonArray()) el.getAsJsonArray().forEach(e -> out.add(StoryText.parse(e)));
        else out.add(StoryText.parse(el));
        return out;
    }

    public String id() { return id; }
    public StoryText speaker() { return speaker; }
    public List<StoryText> lines() { return lines; }
    public List<Option> options() { return options; }
    public boolean onlyTriggeringPlayer() { return onlyTriggeringPlayer; }

    @Override
    public void run(StoryContext ctx) {
        StoryManager.presentChoice(ctx, this);
    }
}
