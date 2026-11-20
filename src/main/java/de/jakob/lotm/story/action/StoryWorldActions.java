package de.jakob.lotm.story.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.data.StoryJson;
import de.jakob.lotm.story.data.StoryParseContext;
import de.jakob.lotm.story.engine.StoryContext.Target;
import de.jakob.lotm.story.engine.StoryLocations;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class StoryWorldActions {

    private StoryWorldActions() {}

    static void register() {
        StoryActions.register("time", StoryWorldActions::time);
        StoryActions.register("weather", StoryWorldActions::weather);
        StoryActions.register("gamerule", StoryWorldActions::gamerule);
        StoryActions.register("gamerules", StoryWorldActions::gamerules);
        StoryActions.register("difficulty", StoryWorldActions::difficulty);
        StoryActions.register("world_spawn", StoryWorldActions::worldSpawn);
        StoryActions.register("spawnpoint", StoryWorldActions::spawnpoint);
        StoryActions.register("world_border", StoryWorldActions::worldBorder);
        StoryActions.register("gamemode", StoryWorldActions::gamemode);
        StoryActions.register("heal", StoryWorldActions::heal);
        StoryActions.register("remove_entities", StoryWorldActions::removeEntities);
    }

    private static StoryAction time(JsonObject json) {
        if (json.has("add")) {
            long add = json.get("add").getAsLong();
            return ctx -> {
                for (ServerLevel level : ctx.server().getAllLevels()) level.setDayTime(level.getDayTime() + add);
            };
        }
        long target = parseTime(json.get("set"));
        boolean keepDay = StoryJson.getBool(json, "keep_day", true);
        return ctx -> {
            for (ServerLevel level : ctx.server().getAllLevels()) {
                long time = target;
                if (keepDay) {
                    long day = level.getDayTime() / 24000L;
                    time = day * 24000L + target;
                    if (time < level.getDayTime()) time += 24000L;
                }
                level.setDayTime(time);
            }
        };
    }

    static long parseTime(JsonElement el) {
        if (el == null) throw new JsonParseException("'time' needs 'set' or 'add'");
        if (el.getAsJsonPrimitive().isNumber()) return el.getAsLong();
        return switch (el.getAsString().toLowerCase(Locale.ROOT)) {
            case "sunrise", "dawn" -> 23000;
            case "day", "morning" -> 1000;
            case "noon" -> 6000;
            case "sunset", "dusk" -> 12000;
            case "night" -> 13000;
            case "midnight" -> 18000;
            default -> throw new JsonParseException("Unknown time '" + el.getAsString() + "' (use a number or sunrise/day/noon/sunset/night/midnight)");
        };
    }

    private static StoryAction weather(JsonObject json) {
        String weather = StoryJson.getString(json, "weather", "clear").toLowerCase(Locale.ROOT);
        int ticks = StoryJson.getInt(json, "duration", 600) * 20;
        if (!List.of("clear", "rain", "thunder").contains(weather)) {
            throw new JsonParseException("Unknown weather '" + weather + "' (clear, rain or thunder)");
        }
        return ctx -> {
            ServerLevel overworld = ctx.server().overworld();
            switch (weather) {
                case "clear" -> overworld.setWeatherParameters(ticks, 0, false, false);
                case "rain" -> overworld.setWeatherParameters(0, ticks, true, false);
                default -> overworld.setWeatherParameters(0, ticks, true, true);
            }
        };
    }

    private static Map<String, GameRules.Key<?>> ruleKeys;

    private static Map<String, GameRules.Key<?>> ruleKeys() {
        if (ruleKeys == null) {
            Map<String, GameRules.Key<?>> keys = new HashMap<>();
            GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
                @Override
                public <T extends GameRules.Value<T>> void visit(GameRules.Key<T> key, GameRules.Type<T> type) {
                    keys.put(key.getId(), key);
                }
            });
            ruleKeys = keys;
        }
        return ruleKeys;
    }

    private static StoryAction gamerule(JsonObject json) {
        String rule = StoryJson.requireString(json, "rule");
        JsonElement value = json.get("value");
        if (value == null) throw new JsonParseException("'gamerule' needs a 'value'");
        return gameruleSetter(rule, value);
    }

    private static StoryAction gamerules(JsonObject json) {
        List<StoryAction> setters = new ArrayList<>();
        JsonObject rules = json.has("rules") ? json.getAsJsonObject("rules") : new JsonObject();
        for (var entry : rules.entrySet()) setters.add(gameruleSetter(entry.getKey(), entry.getValue()));
        return ctx -> StoryAction.runAll(setters, ctx);
    }

    static StoryAction gameruleSetter(String rule, JsonElement value) {
        GameRules.Key<?> key = ruleKeys().get(rule);
        if (key == null) {
            StoryParseContext ctx = StoryParseContext.get();
            ctx.warnings.add("Unknown game rule '" + rule + "' at " + ctx.location());
            return c -> {};
        }
        String raw = value.getAsString();
        return ctx -> applyRule(ctx.server(), key, raw);
    }

    private static void applyRule(MinecraftServer server, GameRules.Key<?> key, String raw) {
        GameRules.Value<?> rule = server.getGameRules().getRule(key);
        if (rule instanceof GameRules.BooleanValue b) {
            b.set(Boolean.parseBoolean(raw), server);
        } else if (rule instanceof GameRules.IntegerValue i) {
            try {
                i.set(Integer.parseInt(raw), server);
            } catch (NumberFormatException e) {
                LOTMCraft.LOGGER.warn("[Story] Game rule {} needs a number, got '{}'", key.getId(), raw);
            }
        }
    }

    private static StoryAction difficulty(JsonObject json) {
        Difficulty difficulty = Difficulty.byName(StoryJson.requireString(json, "difficulty").toLowerCase(Locale.ROOT));
        if (difficulty == null) throw new JsonParseException("Unknown difficulty (peaceful, easy, normal, hard)");
        boolean locked = StoryJson.getBool(json, "locked", false);
        return ctx -> {
            ctx.server().setDifficulty(difficulty, true);
            ctx.server().setDifficultyLocked(locked);
        };
    }

    private static StoryAction worldSpawn(JsonObject json) {
        String location = StoryJson.getString(json, "location", null);
        if (location != null) StoryParseContext.refLocation(location);
        BlockPos pos = BlockPos.containing(StoryJson.getDouble(json, "x", 0), StoryJson.getDouble(json, "y", 64), StoryJson.getDouble(json, "z", 0));
        float angle = StoryJson.getFloat(json, "angle", 0);
        return ctx -> {
            BlockPos target = pos;
            if (location != null) {
                GlobalPos g = StoryLocations.get(ctx, location);
                if (g == null) return;
                target = g.pos();
            }
            ctx.server().overworld().setDefaultSpawnPos(target, angle);
        };
    }

    private static StoryAction spawnpoint(JsonObject json) {
        String location = StoryJson.getString(json, "location", null);
        if (location != null) {
            StoryParseContext.refLocation(location);
            float locAngle = StoryJson.getFloat(json, "angle", 0);
            Target lt = Target.parse(StoryJson.getString(json, "target", null), Target.ALL);
            return ctx -> {
                GlobalPos g = StoryLocations.get(ctx, location);
                if (g == null) return;
                ctx.targets(lt).forEach(p -> p.setRespawnPosition(g.dimension(), g.pos(), locAngle, true, false));
            };
        }
        boolean here = !json.has("x");
        double x = StoryJson.getDouble(json, "x", 0), y = StoryJson.getDouble(json, "y", 64), z = StoryJson.getDouble(json, "z", 0);
        ResourceLocation dim = json.has("dimension") ? StoryJson.requireId(json, "dimension") : null;
        float angle = StoryJson.getFloat(json, "angle", 0);
        Target t = Target.parse(StoryJson.getString(json, "target", null), Target.ALL);
        return ctx -> ctx.targets(t).forEach(p -> {
            ResourceKey<Level> level = here ? p.level().dimension()
                    : dim != null ? ResourceKey.create(Registries.DIMENSION, dim) : Level.OVERWORLD;
            BlockPos pos = here ? p.blockPosition() : BlockPos.containing(x, y, z);
            p.setRespawnPosition(level, pos, angle, true, false);
        });
    }

    private static StoryAction worldBorder(JsonObject json) {
        Double size = json.has("size") ? json.get("size").getAsDouble() : null;
        Double cx = json.has("center_x") ? json.get("center_x").getAsDouble() : null;
        Double cz = json.has("center_z") ? json.get("center_z").getAsDouble() : null;
        long ms = StoryJson.getInt(json, "seconds", 0) * 1000L;
        return ctx -> {
            WorldBorder border = ctx.server().overworld().getWorldBorder();
            if (cx != null || cz != null) border.setCenter(cx != null ? cx : border.getCenterX(), cz != null ? cz : border.getCenterZ());
            if (size != null) {
                if (ms > 0) border.lerpSizeBetween(border.getSize(), size, ms);
                else border.setSize(size);
            }
        };
    }

    private static StoryAction gamemode(JsonObject json) {
        GameType mode = GameType.byName(StoryJson.requireString(json, "mode").toLowerCase(Locale.ROOT), null);
        if (mode == null) throw new JsonParseException("Unknown game mode (survival, creative, adventure, spectator)");
        Target t = Target.parse(StoryJson.getString(json, "target", null), Target.ALL);
        return ctx -> ctx.targets(t).forEach(p -> p.setGameMode(mode));
    }

    private static StoryAction heal(JsonObject json) {
        Target t = Target.parse(StoryJson.getString(json, "target", null), Target.ALL);
        return ctx -> ctx.targets(t).forEach(p -> {
            p.setHealth(p.getMaxHealth());
            p.getFoodData().eat(20, 20f);
            p.clearFire();
        });
    }

    private static StoryAction removeEntities(JsonObject json) {
        String tag = StoryJson.requireString(json, "tag");
        return ctx -> {
            for (ServerLevel level : ctx.server().getAllLevels()) {
                List<Entity> found = new ArrayList<>();
                for (Entity e : level.getAllEntities()) {
                    if (e.getTags().contains(tag) && !(e instanceof ServerPlayer)) found.add(e);
                }
                found.forEach(Entity::discard);
            }
        };
    }

    static List<StoryAction> parseWorldBlock(JsonObject world) {
        List<StoryAction> out = new ArrayList<>();
        if (world.has("difficulty")) out.add(difficulty(single("difficulty", world.get("difficulty"))));
        if (world.has("gamerules")) {
            JsonObject o = new JsonObject();
            o.add("rules", world.get("gamerules"));
            out.add(gamerules(o));
        }
        if (world.has("time")) out.add(time(single("set", world.get("time"))));
        if (world.has("weather")) {
            JsonElement w = world.get("weather");
            out.add(weather(w.isJsonObject() ? w.getAsJsonObject() : single("weather", w)));
        }
        if (world.has("spawn")) {
            JsonElement sp = world.get("spawn");
            out.add(worldSpawn(sp.isJsonObject() ? sp.getAsJsonObject() : single("location", sp)));
        }
        if (world.has("border")) out.add(worldBorder(world.getAsJsonObject("border")));
        if (world.has("actions")) out.addAll(StoryActions.parseList(world.get("actions")));
        return out;
    }

    private static JsonObject single(String key, JsonElement value) {
        JsonObject o = new JsonObject();
        o.add(key, value);
        return o;
    }
}
