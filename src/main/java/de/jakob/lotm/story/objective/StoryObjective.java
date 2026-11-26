package de.jakob.lotm.story.objective;

import com.google.gson.JsonObject;
import de.jakob.lotm.story.data.StoryJson;
import de.jakob.lotm.story.data.StoryText;
import de.jakob.lotm.story.engine.QuestState;
import de.jakob.lotm.story.engine.StoryContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public abstract class StoryObjective {

    protected final StoryText description;
    protected final int count;
    protected final boolean hidden;

    protected StoryObjective(JsonObject json) {
        this(json, 1);
    }

    protected StoryObjective(JsonObject json, int defaultCount) {
        this.description = StoryText.parse(json.get("description"));
        this.count = Math.max(1, StoryJson.getInt(json, "count", defaultCount));
        this.hidden = StoryJson.getBool(json, "hidden", false);
        if (json.has("waypoint") && json.get("waypoint").isJsonPrimitive() && json.getAsJsonPrimitive("waypoint").isBoolean()) {
            this.waypoint = null;
        } else {
            this.waypoint = StoryJson.getString(json, "waypoint", StoryJson.getString(json, "location", null));
        }
        if (this.waypoint != null) de.jakob.lotm.story.data.StoryParseContext.refLocation(this.waypoint);
        this.onComplete = de.jakob.lotm.story.action.StoryActions.parseList(json.get("on_complete"));
    }

    public final java.util.List<de.jakob.lotm.story.action.StoryAction> onComplete;
    public final @Nullable String waypoint;

    public @Nullable String clickLocation() { return null; }

    /** The scoreboard tag of what this objective wants killed (kept close to the players while it is open). */
    public @Nullable String killTag() { return null; }

    public int count() {
        return count;
    }

    public boolean hidden() {
        return hidden;
    }

    public int onEvent(StoryEvent event) {
        return 0;
    }

    public int onEvent(StoryEvent event, StoryContext ctx) {
        return onEvent(event);
    }

    public boolean isPolled() {
        return false;
    }

    public int poll(ServerPlayer player, StoryContext ctx, QuestState state) {
        return 0;
    }

    public boolean isSequenceGoal() {
        return false;
    }

    public boolean isPotionPrep() {
        return false;
    }

    public boolean isMonotonic() {
        return true;
    }

    public void onQuestComplete(StoryContext ctx) {}

    public Component describe(StoryContext ctx, @Nullable ServerPlayer viewer) {
        return description.isEmpty() ? defaultDescription() : description.resolve(ctx, viewer);
    }

    protected abstract Component defaultDescription();
}
