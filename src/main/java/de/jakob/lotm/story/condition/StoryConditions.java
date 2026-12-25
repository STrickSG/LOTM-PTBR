package de.jakob.lotm.story.condition;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.jakob.lotm.story.data.StoryJson;
import de.jakob.lotm.story.data.StoryMatchers;
import de.jakob.lotm.story.data.StoryParseContext;
import de.jakob.lotm.story.data.StoryQuest;
import de.jakob.lotm.story.engine.QuestState;
import de.jakob.lotm.story.objective.StoryObjective;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class StoryConditions {

    private static final Map<String, Function<JsonObject, StoryCondition>> TYPES = new LinkedHashMap<>();

    private StoryConditions() {}

    public static void register(String type, Function<JsonObject, StoryCondition> parser) {
        TYPES.put(type, parser);
    }

    public static Iterable<String> types() {
        return TYPES.keySet();
    }

    public static StoryCondition parseField(JsonObject parent, String key) {
        return parse(parent.get(key));
    }

    public static StoryCondition parse(JsonElement el) {
        if (el == null || el.isJsonNull()) return StoryCondition.ALWAYS;
        List<JsonObject> objects = StoryJson.objectList(el);
        if (objects.size() == 1) return parseSingle(objects.get(0));
        List<StoryCondition> all = new ArrayList<>();
        for (JsonObject o : objects) all.add(parseSingle(o));
        return ctx -> {
            for (StoryCondition c : all) if (!c.test(ctx)) return false;
            return true;
        };
    }

    public static StoryCondition parseSingle(JsonObject json) {
        String type = StoryJson.requireString(json, "type");
        Function<JsonObject, StoryCondition> parser = TYPES.get(type);
        if (parser == null) throw new JsonParseException("Unknown condition type '" + type + "'. Known: " + TYPES.keySet());
        StoryCondition condition = parser.apply(json);
        if (StoryJson.getBool(json, "invert", false)) {
            StoryCondition inner = condition;
            return ctx -> !inner.test(ctx);
        }
        return condition;
    }

    private static boolean compare(int a, String op, int b) {
        return switch (op) {
            case "=", "==" -> a == b;
            case "!=" -> a != b;
            case ">" -> a > b;
            case ">=" -> a >= b;
            case "<" -> a < b;
            case "<=" -> a <= b;
            default -> throw new JsonParseException("Unknown comparison operator '" + op + "'");
        };
    }

    static {
        register("all", json -> parse(json.get("conditions")));
        register("any", json -> {
            List<StoryCondition> list = new ArrayList<>();
            for (JsonObject o : StoryJson.objectList(json.get("conditions"))) list.add(parseSingle(o));
            return ctx -> {
                for (StoryCondition c : list) if (c.test(ctx)) return true;
                return false;
            };
        });
        register("not", json -> {
            StoryCondition inner = parse(json.has("condition") ? json.get("condition") : json.get("conditions"));
            return ctx -> !inner.test(ctx);
        });
        register("random", json -> {
            double chance = StoryJson.getDouble(json, "chance", 0.5);
            return ctx -> ctx.server().overworld().getRandom().nextDouble() < chance;
        });

        register("var", json -> {
            String name = StoryJson.requireString(json, "name");
            if (!json.has("value") && !json.has("op")) {
                return ctx -> ctx.progress().getVar(name) != 0 || ctx.progress().getText(name) != null;
            }
            String op = StoryJson.getString(json, "op", "==");
            var raw = json.get("value");
            if (raw != null && raw.isJsonPrimitive() && raw.getAsJsonPrimitive().isString()) {
                String text = raw.getAsString();
                boolean negate = op.equals("!=");
                if (!negate && !op.equals("==") && !op.equals("=")) throw new JsonParseException("Text variables only support == and !=");
                return ctx -> text.equals(ctx.progress().getText(name)) != negate;
            }
            int value = StoryJson.getInt(json, "value", 1);
            compare(0, op, 0); // validate operator at load time
            return ctx -> compare(ctx.progress().getVar(name), op, value);
        });
        register("flag", json -> {
            String name = StoryJson.requireString(json, "name");
            return ctx -> ctx.progress().getVar(name) != 0;
        });
        register("quest_completed", json -> {
            String quest = StoryJson.requireString(json, "quest");
            StoryParseContext.refQuest(quest);
            return ctx -> ctx.progress().isCompleted(quest);
        });
        register("has_document", json -> {
            String id = StoryJson.requireString(json, "id");
            de.jakob.lotm.story.data.StoryParseContext.refDocument(id);
            return ctx -> ctx.progress().documents().contains(id);
        });
        register("quest_active", json -> {
            String quest = StoryJson.requireString(json, "quest");
            StoryParseContext.refQuest(quest);
            return ctx -> ctx.progress().isActive(quest);
        });
        register("objective_done", json -> {
            String quest = StoryJson.requireString(json, "quest");
            StoryParseContext.refQuest(quest);
            int objective = StoryJson.getInt(json, "objective", 0);
            return ctx -> {
                QuestState state = ctx.progress().active().get(quest);
                if (state == null) return false;
                if (state.hasFired(objective)) return true;
                StoryQuest def = ctx.story().quest(quest);
                if (def == null || objective >= def.objectives().size()) return false;
                StoryObjective target = def.objectives().get(objective);
                return target.onComplete.isEmpty() && state.get(objective) >= target.count();
            };
        });
        register("quest_failed", json -> {
            String quest = StoryJson.requireString(json, "quest");
            StoryParseContext.refQuest(quest);
            return ctx -> ctx.progress().isFailed(quest);
        });
        register("chapter", json -> {
            String chapter = StoryJson.requireString(json, "chapter");
            StoryParseContext.refChapter(chapter);
            return ctx -> chapter.equals(ctx.progress().chapter());
        });
        register("choice", json -> {
            String choice = StoryJson.requireString(json, "choice");
            StoryParseContext.refChoice(choice);
            String option = StoryJson.getString(json, "option", null);
            return ctx -> {
                String picked = ctx.progress().choiceResult(choice);
                if (picked == null) return false;
                return option == null || option.equals(picked);
            };
        });
        register("members_online", json -> {
            int min = StoryJson.getInt(json, "min", 1);
            int max = StoryJson.getInt(json, "max", Integer.MAX_VALUE);
            return ctx -> {
                int n = ctx.members().size();
                return n >= min && n <= max;
            };
        });

        register("beyonder", json -> ctx -> ctx.testPlayers(BeyonderData::isBeyonder));
        register("pathway", json -> {
            List<String> pathways = json.has("pathways") ? StoryJson.stringList(json, "pathways") : StoryJson.stringList(json, "pathway");
            if (pathways.isEmpty()) throw new JsonParseException("'pathway' condition needs 'pathway' or 'pathways'");
            return ctx -> ctx.testPlayers(p -> pathways.contains(BeyonderData.getPathway(p)));
        });
        register("sequence", json -> {
            // Lower sequence = stronger. {"max": 7} means "Sequence 7 or stronger".
            int min = StoryJson.getInt(json, "min", 0);
            int max = StoryJson.getInt(json, "max", 9);
            String pathway = StoryJson.getString(json, "pathway", null);
            return ctx -> ctx.testPlayers(p -> {
                if (!BeyonderData.isBeyonder(p)) return false;
                if (pathway != null && !pathway.equals(BeyonderData.getPathway(p))) return false;
                int seq = BeyonderData.getSequence(p);
                return seq >= min && seq <= max;
            });
        });

        register("has_item", json -> {
            StoryMatchers.ItemMatcher item = StoryMatchers.ItemMatcher.parse(json, "item");
            int count = StoryJson.getInt(json, "count", 1);
            return ctx -> ctx.testPlayers(p -> p.getInventory().clearOrCountMatchingItems(item, 0, p.inventoryMenu.getCraftSlots()) >= count);
        });
        register("dimension", json -> {
            ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, StoryJson.requireId(json, "dimension"));
            return ctx -> ctx.testPlayers(p -> p.level().dimension().equals(dim));
        });
        register("near", json -> {
            String location = StoryJson.getString(json, "location", null);
            if (location != null) {
                StoryParseContext.refLocation(location);
                double lr = StoryJson.getDouble(json, "radius", 8);
                double height = StoryJson.getDouble(json, "height", -1);
                return ctx -> {
                    var g = de.jakob.lotm.story.engine.StoryLocations.get(ctx, location);
                    if (g == null) return false;
                    return ctx.testPlayers(p -> p.level().dimension().equals(g.dimension())
                            && Math.pow(p.getX() - g.pos().getX() - 0.5, 2) + Math.pow(p.getZ() - g.pos().getZ() - 0.5, 2) <= lr * lr
                            && (height < 0 || Math.abs(p.getY() - g.pos().getY()) <= height));
                };
            }
            double x = StoryJson.getDouble(json, "x", 0), y = StoryJson.getDouble(json, "y", 0), z = StoryJson.getDouble(json, "z", 0);
            double r = StoryJson.getDouble(json, "radius", 8);
            ResourceLocation dimId = json.has("dimension") ? StoryJson.requireId(json, "dimension") : null;
            return ctx -> ctx.testPlayers(p -> (dimId == null || p.level().dimension().location().equals(dimId))
                    && p.distanceToSqr(x, y, z) <= r * r);
        });
        register("day_time", json -> {
            int min = StoryJson.getInt(json, "min", 0);
            int max = StoryJson.getInt(json, "max", 24000);
            return ctx -> {
                long t = ctx.server().overworld().getDayTime() % 24000L;
                return t >= min && t <= max;
            };
        });
        register("advancement", json -> {
            ResourceLocation id = StoryJson.requireId(json, "advancement");
            return ctx -> {
                var holder = ctx.server().getAdvancements().get(id);
                return holder != null && ctx.testPlayers(p -> p.getAdvancements().getOrStartProgress(holder).isDone());
            };
        });
            de.jakob.lotm.story.action.StoryExtras.registerConditions();
            de.jakob.lotm.story.action.StoryForsaken.registerConditions();
    }
}
