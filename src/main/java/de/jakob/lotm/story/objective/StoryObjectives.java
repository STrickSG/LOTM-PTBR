package de.jakob.lotm.story.objective;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import de.jakob.lotm.story.condition.StoryCondition;
import de.jakob.lotm.story.condition.StoryConditions;
import de.jakob.lotm.story.data.StoryJson;
import de.jakob.lotm.story.data.StoryMatchers.BlockMatcher;
import de.jakob.lotm.story.data.StoryMatchers.EntityMatcher;
import de.jakob.lotm.story.data.StoryMatchers.ItemMatcher;
import de.jakob.lotm.story.engine.QuestState;
import de.jakob.lotm.story.engine.StoryContext;
import de.jakob.lotm.story.engine.StoryLocations;
import de.jakob.lotm.story.engine.StoryManager;
import de.jakob.lotm.story.data.StoryParseContext;
import net.minecraft.core.GlobalPos;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public final class StoryObjectives {

    private static final Map<String, Function<JsonObject, StoryObjective>> TYPES = new LinkedHashMap<>();

    private StoryObjectives() {}

    public static void register(String type, Function<JsonObject, StoryObjective> parser) {
        TYPES.put(type, parser);
    }

    public static Iterable<String> types() {
        return TYPES.keySet();
    }

    public static StoryObjective parse(JsonObject json) {
        String type = StoryJson.requireString(json, "type");
        Function<JsonObject, StoryObjective> parser = TYPES.get(type);
        if (parser == null) throw new JsonParseException("Unknown objective type '" + type + "'. Known: " + TYPES.keySet());
        return parser.apply(json);
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("story.lotmcraft.objective." + key, args);
    }

    static {
        register("kill", Kill::new);
        register("interact", Interact::new);
        register("talk", Interact::new);
        register("craft", Craft::new);
        register("mine", Mine::new);
        register("use_item", UseItem::new);
        register("collect", Collect::new);
        register("reach", Reach::new);
        register("dimension", Dimension::new);
        register("structure", InStructure::new);
        register("biome", InBiome::new);
        register("sequence", Sequence::new);
        register("condition", Condition::new);
        register("trigger", Trigger::new);
        register("advancement", Advancement::new);
        register("use_ability", UseAbility::new);
        register("wait", Wait::new);
        register("inspect", Inspect::new);
    }

    static final class Kill extends StoryObjective {
        private final EntityMatcher matcher;
        Kill(JsonObject json) { super(json); matcher = EntityMatcher.parse(json); }
        @Override public @org.jetbrains.annotations.Nullable String killTag() {
            String t = matcher.scoreboardTag();
            return t == null || t.contains("{") ? null : t;
        }
        @Override public int onEvent(StoryEvent e, StoryContext ctx) { return e instanceof StoryEvent.Kill k && matcher.test(k.victim(), ctx) ? 1 : 0; }
        @Override protected Component defaultDescription() { return tr("kill", matcher.describe()); }
    }

    static final class Interact extends StoryObjective {
        private final EntityMatcher matcher;
        Interact(JsonObject json) { super(json); matcher = EntityMatcher.parse(json); }
        @Override public int onEvent(StoryEvent e, StoryContext ctx) { return e instanceof StoryEvent.Interact i && matcher.test(i.target(), ctx) ? 1 : 0; }
        @Override protected Component defaultDescription() { return tr("interact", matcher.describe()); }
    }

    static final class Craft extends StoryObjective {
        private final ItemMatcher item;
        Craft(JsonObject json) { super(json); item = ItemMatcher.parse(json, "item"); }
        @Override public int onEvent(StoryEvent e) { return e instanceof StoryEvent.Craft c && item.test(c.result()) ? c.result().getCount() : 0; }
        @Override protected Component defaultDescription() { return tr("craft", item.describe()); }
    }

    static final class Mine extends StoryObjective {
        private final BlockMatcher block;
        Mine(JsonObject json) { super(json); block = BlockMatcher.parse(json, "block"); }
        @Override public int onEvent(StoryEvent e) { return e instanceof StoryEvent.Mine m && block.test(m.state()) ? 1 : 0; }
        @Override protected Component defaultDescription() { return tr("mine", block.describe()); }
    }

    static final class UseItem extends StoryObjective {
        private final ItemMatcher item;
        UseItem(JsonObject json) { super(json); item = ItemMatcher.parse(json, "item"); }
        @Override public int onEvent(StoryEvent e) { return e instanceof StoryEvent.UseItem u && item.test(u.stack()) ? 1 : 0; }
        @Override protected Component defaultDescription() { return tr("use_item", item.describe()); }
    }

    static final class Trigger extends StoryObjective {
        private final String id;
        Trigger(JsonObject json) { super(json); id = StoryJson.requireString(json, "id"); }
        @Override public int onEvent(StoryEvent e) { return e instanceof StoryEvent.Trigger t && t.id().equals(id) ? t.amount() : 0; }
        @Override protected Component defaultDescription() { return tr("trigger", id); }
    }

    static final class UseAbility extends StoryObjective {
        private final String ability;
        UseAbility(JsonObject json) { super(json); ability = StoryJson.getString(json, "ability", null); }
        @Override public int onEvent(StoryEvent e) {
            return e instanceof StoryEvent.UseAbility u && (ability == null || ability.equals(u.abilityId())) ? 1 : 0;
        }
        @Override protected Component defaultDescription() {
            return ability == null ? tr("use_any_ability") : tr("use_ability", Component.translatable("lotmcraft." + ability));
        }
    }

    static final class Advancement extends StoryObjective {
        private final ResourceLocation id;
        Advancement(JsonObject json) { super(json); id = StoryJson.requireId(json, "advancement"); }
        @Override public int onEvent(StoryEvent e) { return e instanceof StoryEvent.Advancement a && a.id().equals(id) ? 1 : 0; }
        @Override public boolean isPolled() { return true; }
        @Override public int poll(ServerPlayer p, StoryContext ctx, QuestState s) {
            var holder = ctx.server().getAdvancements().get(id);
            return holder != null && p.getAdvancements().getOrStartProgress(holder).isDone() ? 1 : 0;
        }
        @Override protected Component defaultDescription() { return tr("advancement", id.toString()); }
    }

    static final class Collect extends StoryObjective {
        private final ItemMatcher item;
        private final boolean consume;
        Collect(JsonObject json) {
            super(json);
            item = ItemMatcher.parse(json, "item");
            consume = StoryJson.getBool(json, "consume", false);
        }
        @Override public boolean isPolled() { return true; }
        @Override public boolean isMonotonic() { return false; }
        @Override public int poll(ServerPlayer p, StoryContext ctx, QuestState s) {
            return p.getInventory().clearOrCountMatchingItems(item, 0, p.inventoryMenu.getCraftSlots());
        }
        @Override public void onQuestComplete(StoryContext ctx) {
            if (!consume) return;
            int remaining = count;
            java.util.List<ServerPlayer> order = new java.util.ArrayList<>(ctx.members());
            if (ctx.player() != null) { order.remove(ctx.player()); order.add(0, ctx.player()); }
            for (ServerPlayer p : order) {
                if (remaining <= 0) break;
                int taken = p.getInventory().clearOrCountMatchingItems(item, remaining, p.inventoryMenu.getCraftSlots());
                de.jakob.lotm.story.engine.StoryItems.forget(p, item, taken);
                remaining -= taken;
            }
        }
        @Override protected Component defaultDescription() {
            return tr(consume ? "deliver" : "collect", item.describe());
        }
    }

    static final class Reach extends StoryObjective {
        private final double x, y, z, radius;
        private final boolean ignoreY;
        private final ResourceLocation dimension;
        private final String name;
        private final String location;
        Reach(JsonObject json) {
            super(json);
            location = StoryJson.getString(json, "location", null);
            if (location != null) StoryParseContext.refLocation(location);
            x = StoryJson.getDouble(json, "x", 0);
            y = StoryJson.getDouble(json, "y", 0);
            z = StoryJson.getDouble(json, "z", 0);
            radius = StoryJson.getDouble(json, "radius", 5);
            ignoreY = !json.has("y");
            dimension = json.has("dimension") ? StoryJson.requireId(json, "dimension") : null;
            name = StoryJson.getString(json, "name", null);
        }
        @Override public boolean isPolled() { return true; }
        @Override public int poll(ServerPlayer p, StoryContext ctx, QuestState s) {
            if (location != null) {
                // Locations are always compared horizontally - their y is the ground level.
                GlobalPos g = StoryLocations.get(ctx, location);
                if (g == null || !p.level().dimension().equals(g.dimension())) return 0;
                double dx = p.getX() - (g.pos().getX() + 0.5), dz = p.getZ() - (g.pos().getZ() + 0.5);
                return dx * dx + dz * dz <= radius * radius ? 1 : 0;
            }
            if (dimension != null && !p.level().dimension().location().equals(dimension)) return 0;
            double dx = p.getX() - x, dy = ignoreY ? 0 : p.getY() - y, dz = p.getZ() - z;
            return dx * dx + dy * dy + dz * dz <= radius * radius ? 1 : 0;
        }
        @Override protected Component defaultDescription() {
            if (name != null) return tr("reach_named", name);
            if (location != null) return tr("reach_named", location.replace('_', ' '));
            return tr("reach", (int) x, (int) y, (int) z);
        }
    }

    static final class Inspect extends StoryObjective {
        private final String location;
        private final double radius;
        private final BlockMatcher block;
        private final String name;
        Inspect(JsonObject json) {
            super(json);
            location = StoryJson.getString(json, "location", null);
            if (location != null) StoryParseContext.refLocation(location);
            radius = StoryJson.getDouble(json, "radius", 1.5);
            block = json.has("block") ? BlockMatcher.parse(json, "block") : null;
            name = StoryJson.getString(json, "name", null);
        }
        @Override public @org.jetbrains.annotations.Nullable String clickLocation() { return location; }
        @Override public int onEvent(StoryEvent e) {
            if (!(e instanceof StoryEvent.InspectBlock b)) return 0;
            if (block != null && !block.test(b.state())) return 0;
            if (location != null) {
                var story = StoryManager.activeStory(b.player().server);
                if (story == null) return 0;
                GlobalPos g = StoryLocations.peek(b.player().server, story, location);
                if (g == null || !b.player().level().dimension().equals(g.dimension())) return 0;
                if (g.pos().getCenter().distanceTo(b.pos().getCenter()) > radius) return 0;
            }
            return 1;
        }
        @Override protected Component defaultDescription() {
            if (name != null) return tr("inspect", name);
            return tr("inspect", block != null ? block.describe() : Component.literal(location == null ? "?" : location.replace('_', ' ')));
        }
    }

    static final class Dimension extends StoryObjective {
        private final ResourceLocation dimension;
        Dimension(JsonObject json) { super(json); dimension = StoryJson.requireId(json, "dimension"); }
        @Override public boolean isPolled() { return true; }
        @Override public int poll(ServerPlayer p, StoryContext ctx, QuestState s) {
            return p.level().dimension().location().equals(dimension) ? 1 : 0;
        }
        @Override protected Component defaultDescription() {
            return tr("dimension", Component.translatable("dimension." + dimension.getNamespace() + "." + dimension.getPath()));
        }
    }

    static final class InStructure extends StoryObjective {
        private final ResourceLocation id;
        private final TagKey<Structure> tag;
        InStructure(JsonObject json) {
            super(json);
            String raw = StoryJson.requireString(json, "structure");
            if (raw.startsWith("#")) { tag = TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(raw.substring(1))); id = null; }
            else { id = ResourceLocation.parse(raw); tag = null; }
        }
        @Override public boolean isPolled() { return true; }
        @Override public int poll(ServerPlayer p, StoryContext ctx, QuestState s) {
            BlockPos pos = p.blockPosition();
            var start = p.serverLevel().structureManager().getStructureWithPieceAt(pos,
                    holder -> id != null ? holder.is(id) : holder.is(tag));
            return start.isValid() ? 1 : 0;
        }
        @Override protected Component defaultDescription() {
            return tr("structure", id != null ? id.getPath().replace('_', ' ') : "#" + tag.location());
        }
    }

    static final class InBiome extends StoryObjective {
        private final ResourceLocation id;
        private final TagKey<Biome> tag;
        InBiome(JsonObject json) {
            super(json);
            String raw = StoryJson.requireString(json, "biome");
            if (raw.startsWith("#")) { tag = TagKey.create(Registries.BIOME, ResourceLocation.parse(raw.substring(1))); id = null; }
            else { id = ResourceLocation.parse(raw); tag = null; }
        }
        @Override public boolean isPolled() { return true; }
        @Override public int poll(ServerPlayer p, StoryContext ctx, QuestState s) {
            var biome = p.level().getBiome(p.blockPosition());
            return (id != null ? biome.is(ResourceKey.create(Registries.BIOME, id)) : biome.is(tag)) ? 1 : 0;
        }
        @Override protected Component defaultDescription() {
            return tr("biome", id != null ? Component.translatable("biome." + id.getNamespace() + "." + id.getPath()) : Component.literal("#" + tag.location()));
        }
    }

    static final class Sequence extends StoryObjective {
        private final int max;
        private final String pathway;
        Sequence(JsonObject json) {
            super(json);
            max = StoryJson.getInt(json, "max", 9);
            pathway = StoryJson.getString(json, "pathway", null);
        }
        @Override public boolean isSequenceGoal() { return true; }
        @Override public boolean isPolled() { return true; }
        @Override public int poll(ServerPlayer p, StoryContext ctx, QuestState s) {
            if (!BeyonderData.isBeyonder(p)) return 0;
            if (pathway != null && !pathway.equals(BeyonderData.getPathway(p))) return 0;
            return BeyonderData.getSequence(p) <= max ? 1 : 0;
        }
        @Override protected Component defaultDescription() {
            return pathway == null ? tr("sequence", max) : tr("sequence_pathway", max, Component.translatable("lotmcraft." + pathway));
        }
    }

    static final class Condition extends StoryObjective {
        private final StoryCondition condition;
        Condition(JsonObject json) {
            super(json);
            condition = StoryConditions.parse(json.has("condition") ? json.get("condition") : json.get("conditions"));
        }
        @Override public boolean isPotionPrep() { return true; }
        @Override public boolean isPolled() { return true; }
        @Override public int poll(ServerPlayer p, StoryContext ctx, QuestState s) {
            return condition.test(ctx.withPlayer(p)) ? 1 : 0;
        }
        @Override protected Component defaultDescription() { return tr("condition"); }
    }

    static final class Wait extends StoryObjective {
        Wait(JsonObject json) { super(withCount(json), 1); }
        private static JsonObject withCount(JsonObject json) {
            if (json.has("seconds") && !json.has("count")) {
                JsonObject copy = json.deepCopy();
                copy.add("count", json.get("seconds"));
                return copy;
            }
            return json;
        }
        @Override public boolean isPolled() { return true; }
        @Override public int poll(ServerPlayer p, StoryContext ctx, QuestState s) {
            return (int) ((ctx.server().overworld().getGameTime() - s.startTick()) / 20L);
        }
        @Override protected Component defaultDescription() { return tr("wait"); }
    }
}
