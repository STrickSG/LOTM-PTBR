package de.jakob.lotm.entity.custom.animated;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class BbAnimationInfo {

    public record Sound(int tick, SoundEvent sound) {}

    public record Animation(String name, int lengthTicks, boolean looping, List<Sound> sounds) {}

    private static final Map<String, BbAnimationInfo> CACHE = new ConcurrentHashMap<>();

    private final Map<String, Animation> animations = new HashMap<>();

    private BbAnimationInfo(JsonObject json) {
        JsonObject anims = json.getAsJsonObject("animations");
        for (Map.Entry<String, JsonElement> e : anims.entrySet()) {
            JsonObject a = e.getValue().getAsJsonObject();
            List<Sound> sounds = new ArrayList<>();
            for (JsonElement s : a.getAsJsonArray("sounds")) {
                float time = s.getAsJsonArray().get(0).getAsFloat();
                ResourceLocation id = ResourceLocation.tryParse(s.getAsJsonArray().get(1).getAsString());
                SoundEvent sound = id == null ? null : BuiltInRegistries.SOUND_EVENT.get(id);
                if (sound != null) sounds.add(new Sound(Math.round(time * 20), sound));
            }
            String loop = a.get("loop").getAsString();
            animations.put(e.getKey().toLowerCase(Locale.ROOT), new Animation(e.getKey(),
                    Math.max(1, Math.round(a.get("length").getAsFloat() * 20)), loop.equals("loop"), sounds));
        }
    }

    public static JsonObject readJson(String modelId) {
        String path = "/assets/" + LOTMCraft.MOD_ID + "/entity_models/" + modelId + ".json";
        try (InputStream in = BbAnimationInfo.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing Blockbench model export " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Could not read " + path, e);
        }
    }

    public static BbAnimationInfo get(String modelId) {
        return CACHE.computeIfAbsent(modelId, id -> new BbAnimationInfo(readJson(id)));
    }

    public Animation animation(String name) {
        return animations.get(name.toLowerCase(Locale.ROOT));
    }
}
