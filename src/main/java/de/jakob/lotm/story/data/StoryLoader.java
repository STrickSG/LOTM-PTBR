package de.jakob.lotm.story.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StoryLoader extends SimpleJsonResourceReloadListener {

    private static final Gson GSON = new GsonBuilder().setLenient().create();
    private static Map<ResourceLocation, StoryDefinition> stories = Map.of();

    public StoryLoader() {
        super(GSON, "lotm_stories");
    }

    public static Collection<StoryDefinition> all() {
        return stories.values();
    }

    public static @Nullable StoryDefinition get(@Nullable ResourceLocation id) {
        return id == null ? null : stories.get(id);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonObject> headers = new LinkedHashMap<>();
        Map<ResourceLocation, List<Map.Entry<ResourceLocation, JsonObject>>> extensions = new LinkedHashMap<>();

        for (var entry : files.entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                LOTMCraft.LOGGER.error("[Story] {} is not a JSON object - skipped", entry.getKey());
                continue;
            }
            JsonObject json = entry.getValue().getAsJsonObject();
            if (json.has("story")) {
                ResourceLocation target = ResourceLocation.tryParse(json.get("story").getAsString());
                if (target == null) {
                    LOTMCraft.LOGGER.error("[Story] {} has an invalid 'story' id", entry.getKey());
                    continue;
                }
                extensions.computeIfAbsent(target, k -> new ArrayList<>()).add(Map.entry(entry.getKey(), json));
            } else {
                headers.put(entry.getKey(), json);
            }
        }

        for (ResourceLocation target : extensions.keySet()) {
            if (!headers.containsKey(target)) {
                LOTMCraft.LOGGER.error("[Story] Quest files point at unknown story '{}'", target);
            }
        }

        Map<ResourceLocation, StoryDefinition> loaded = new LinkedHashMap<>();
        for (var entry : headers.entrySet()) {
            ResourceLocation id = entry.getKey();
            StoryParseContext parse = StoryParseContext.begin();
            try {
                StoryDefinition story = new StoryDefinition(id);
                parse.setLocation(id + " (header)");
                story.readHeader(entry.getValue());
                story.readContent(entry.getValue(), parse, id.toString());
                for (var ext : extensions.getOrDefault(id, List.of())) {
                    parse.setLocation(ext.getKey().toString());
                    story.readContent(ext.getValue(), parse, ext.getKey().toString());
                }
                story.finish(parse);
                loaded.put(id, story);
                LOTMCraft.LOGGER.info("[Story] Loaded story '{}' with {} chapters and {} quests", id,
                        story.chapters().size(), story.quests().size());
                for (String w : story.warnings()) LOTMCraft.LOGGER.warn("[Story] {}: {}", id, w);
            } catch (Exception e) {
                LOTMCraft.LOGGER.error("[Story] Failed to load story '{}': {}", id, e.getMessage());
            } finally {
                StoryParseContext.end();
            }
        }

        Map<ResourceLocation, StoryDefinition> sorted = new LinkedHashMap<>();
        loaded.values().stream()
                .sorted(Comparator.comparingInt(StoryDefinition::sortOrder).thenComparing(s -> s.id().toString()))
                .forEach(s -> sorted.put(s.id(), s));
        stories = sorted;
    }
}
