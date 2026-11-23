package de.jakob.lotm.story.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public final class StoryJson {

    private StoryJson() {}

    public static String getString(JsonObject obj, String key, String fallback) {
        JsonElement el = obj.get(key);
        return el != null && el.isJsonPrimitive() ? el.getAsString() : fallback;
    }

    public static String requireString(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        if (el == null || !el.isJsonPrimitive()) {
            throw new JsonParseException("Missing required string field '" + key + "' in " + abbreviate(obj));
        }
        return el.getAsString();
    }

    public static int getInt(JsonObject obj, String key, int fallback) {
        JsonElement el = obj.get(key);
        return el != null && el.isJsonPrimitive() ? el.getAsInt() : fallback;
    }

    public static double getDouble(JsonObject obj, String key, double fallback) {
        JsonElement el = obj.get(key);
        return el != null && el.isJsonPrimitive() ? el.getAsDouble() : fallback;
    }

    public static float getFloat(JsonObject obj, String key, float fallback) {
        JsonElement el = obj.get(key);
        return el != null && el.isJsonPrimitive() ? el.getAsFloat() : fallback;
    }

    public static boolean getBool(JsonObject obj, String key, boolean fallback) {
        JsonElement el = obj.get(key);
        return el != null && el.isJsonPrimitive() ? el.getAsBoolean() : fallback;
    }

    public static ResourceLocation requireId(JsonObject obj, String key) {
        String raw = requireString(obj, key);
        ResourceLocation rl = ResourceLocation.tryParse(raw.startsWith("#") ? raw.substring(1) : raw);
        if (rl == null) throw new JsonParseException("Invalid id '" + raw + "' for field '" + key + "'");
        return rl;
    }

    public static List<String> stringList(JsonObject obj, String key) {
        List<String> out = new ArrayList<>();
        JsonElement el = obj.get(key);
        if (el == null || el.isJsonNull()) return out;
        if (el.isJsonArray()) {
            for (JsonElement e : el.getAsJsonArray()) out.add(e.getAsString());
        } else {
            out.add(el.getAsString());
        }
        return out;
    }

    public static List<JsonObject> objectList(JsonElement el) {
        List<JsonObject> out = new ArrayList<>();
        if (el == null || el.isJsonNull()) return out;
        if (el.isJsonArray()) {
            JsonArray arr = el.getAsJsonArray();
            for (JsonElement e : arr) {
                if (!e.isJsonObject()) throw new JsonParseException("Expected an object but got " + e);
                out.add(e.getAsJsonObject());
            }
        } else if (el.isJsonObject()) {
            out.add(el.getAsJsonObject());
        } else {
            throw new JsonParseException("Expected an object or array but got " + el);
        }
        return out;
    }

    public static String abbreviate(JsonElement el) {
        String s = String.valueOf(el);
        return s.length() > 120 ? s.substring(0, 117) + "..." : s;
    }
}
