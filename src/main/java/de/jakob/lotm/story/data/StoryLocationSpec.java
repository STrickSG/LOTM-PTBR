package de.jakob.lotm.story.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class StoryLocationSpec {

    public enum Mode { SPAWN, ABSOLUTE, RELATIVE, LOCATE, ANCHOR }

    public record EntitySpec(ResourceLocation entity, String at, double dx, double dy, double dz, String nbt,
                             @Nullable String tag, StoryText name, boolean invulnerable, boolean noAi, float yaw,
                             @Nullable StorySnap snap) {}

    public static final ResourceLocation NPC_TYPE = ResourceLocation.fromNamespaceAndPath("lotmcraft", "story_npc");

    public final String id;
    public final Mode mode;
    public final double x, y, z;
    public final boolean hasY;
    public final @Nullable String relativeTo;
    public final double dx, dy, dz;
    public final @Nullable String toward;
    public final double towardDistance;
    public final double towardFraction;
    public final double side;
    public final @Nullable String locate;
    public final @Nullable String anchor;
    public final @Nullable String near;
    public final int searchRadius;
    public final int maxDistance;
    public final boolean buildIfMissing;
    public final @Nullable StoryLocationSpec fallback;
    public final @Nullable ResourceLocation structure;
    public final @Nullable Rotation rotation;
    public final boolean flatten;
    public final boolean blend;
    public final int blendMargin;
    public final ResourceLocation foundation;
    public final int groundLevel;
    public final int yOffset;
    public final boolean avoidWater;
    public final boolean lazy;
    public final int priority;
    public final java.util.Set<String> excludeEntities = new java.util.HashSet<>();
    public final ResourceLocation dimension;
    public final List<EntitySpec> entities;

    private static JsonObject inherit(JsonObject parent, JsonObject fallback) {
        JsonObject out = fallback.deepCopy();
        for (String key : new String[]{"blend", "blend_margin", "flatten", "avoid_water"}) {
            if (!out.has(key) && parent.has(key)) out.add(key, parent.get(key).deepCopy());
        }
        return out;
    }

    public StoryLocationSpec(String id, JsonObject json) {
        this.id = id;
        if (json.has("locate")) mode = Mode.LOCATE;
        else if (json.has("relative_to")) mode = Mode.RELATIVE;
        else if (json.has("x") && json.has("z")) mode = Mode.ABSOLUTE;
        else if ("spawn".equals(StoryJson.getString(json, "at", "spawn"))) mode = Mode.SPAWN;
        else if (de.jakob.lotm.story.engine.StoryAnchors.isAnchor(StoryJson.getString(json, "at", ""))) mode = Mode.ANCHOR;
        else throw new JsonParseException("Location '" + id + "' needs \"at\" (spawn, " + de.jakob.lotm.story.engine.StoryAnchors.NAMES
                    + "), x/z, \"relative_to\" or \"locate\"");

        x = StoryJson.getDouble(json, "x", 0);
        hasY = json.has("y");
        y = StoryJson.getDouble(json, "y", 64);
        z = StoryJson.getDouble(json, "z", 0);
        relativeTo = StoryJson.getString(json, "relative_to", null);
        if (relativeTo != null) StoryParseContext.refLocation(relativeTo);
        dx = StoryJson.getDouble(json, "dx", 0);
        dy = StoryJson.getDouble(json, "dy", 0);
        dz = StoryJson.getDouble(json, "dz", 0);
        toward = StoryJson.getString(json, "toward", null);
        if (toward != null) StoryParseContext.refLocation(toward);
        towardDistance = StoryJson.getDouble(json, "distance", -1);
        towardFraction = StoryJson.getDouble(json, "fraction", 0.5);
        side = StoryJson.getDouble(json, "side", 0);
        locate = StoryJson.getString(json, "locate", null);
        anchor = mode == Mode.ANCHOR ? StoryJson.getString(json, "at", null) : null;
        near = StoryJson.getString(json, "near", null);
        if (near != null) StoryParseContext.refLocation(near);
        searchRadius = StoryJson.getInt(json, "search_radius", 16);
        maxDistance = StoryJson.getInt(json, "max_distance", 1000);
        buildIfMissing = StoryJson.getBool(json, "build_if_missing", false);
        fallback = json.has("fallback") ? new StoryLocationSpec(id, inherit(json, json.getAsJsonObject("fallback"))) : null;
        structure = json.has("structure") ? StoryJson.requireId(json, "structure") : null;
        String rot = StoryJson.getString(json, "rotation", "none").toLowerCase(Locale.ROOT);
        rotation = switch (rot) {
            case "none", "0" -> Rotation.NONE;
            case "90", "clockwise_90" -> Rotation.CLOCKWISE_90;
            case "180", "clockwise_180" -> Rotation.CLOCKWISE_180;
            case "270", "counterclockwise_90" -> Rotation.COUNTERCLOCKWISE_90;
            case "random" -> null;
            default -> throw new JsonParseException("Unknown rotation '" + rot + "'");
        };
        flatten = StoryJson.getBool(json, "flatten", true);
        blend = StoryJson.getBool(json, "blend", false);
        blendMargin = Math.max(2, Math.min(24, StoryJson.getInt(json, "blend_margin", 10)));
        foundation = ResourceLocation.parse(StoryJson.getString(json, "foundation", "minecraft:dirt"));
        groundLevel = Math.max(0, Math.min(64, StoryJson.getInt(json, "ground_level", 0)));
        yOffset = StoryJson.getInt(json, "y_offset", 0);
        avoidWater = StoryJson.getBool(json, "avoid_water", true);
        lazy = StoryJson.getBool(json, "lazy", false);
        priority = StoryJson.getInt(json, "priority", 0);
        for (String e : StoryJson.stringList(json, "exclude_entities")) excludeEntities.add(e.contains(":") ? e : "minecraft:" + e);
        dimension = ResourceLocation.parse(StoryJson.getString(json, "dimension",
                anchor != null ? de.jakob.lotm.story.engine.StoryAnchors.dimension(anchor) : "minecraft:overworld"));

        entities = new ArrayList<>();
        for (JsonObject e : StoryJson.objectList(json.get("entities"))) {
            boolean npc = e.has("npc");
            ResourceLocation type = e.has("entity") ? StoryJson.requireId(e, "entity") : NPC_TYPE;
            String nbt = StoryJson.getString(e, "nbt", "{}");
            if (npc) nbt = de.jakob.lotm.story.npc.StoryNpcEntity.npcNbt(e.getAsJsonObject("npc"), nbt);
            entities.add(new EntitySpec(type, StoryJson.getString(e, "at", "center"),
                    StoryJson.getDouble(e, "dx", 0), StoryJson.getDouble(e, "dy", 0), StoryJson.getDouble(e, "dz", 0),
                    nbt, StoryJson.getString(e, "tag", null), StoryText.parse(e.get("name")),
                    StoryJson.getBool(e, "invulnerable", true), StoryJson.getBool(e, "no_ai", !type.equals(NPC_TYPE)),
                    StoryJson.getFloat(e, "yaw", 0), StorySnap.parse(e.get("snap"))));
        }
    }
}