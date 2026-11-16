package de.jakob.lotm.story.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class StoryPathSpec {

    public final String id;
    public final String from;
    public final String to;
    public final double trimFrom;
    public final double trimTo;
    public final @Nullable String styleRef;
    public final @Nullable Style inlineStyle;
    public final long seed;
    public final int priority;

    public StoryPathSpec(String id, JsonObject json) {
        this.id = id;
        this.from = StoryJson.requireString(json, "from");
        this.to = StoryJson.requireString(json, "to");
        StoryParseContext.refLocation(from);
        StoryParseContext.refLocation(to);
        this.trimFrom = StoryJson.getDouble(json, "trim_from", 0);
        this.trimTo = StoryJson.getDouble(json, "trim_to", 0);
        JsonElement style = json.get("style");
        if (style != null && style.isJsonObject()) {
            this.styleRef = null;
            this.inlineStyle = new Style(style.getAsJsonObject());
        } else {
            this.styleRef = style == null ? null : style.getAsString();
            this.inlineStyle = null;
        }
        this.seed = json.has("seed") ? json.get("seed").getAsLong() : id.hashCode();
        this.priority = StoryJson.getInt(json, "priority", Integer.MIN_VALUE); // unset: never holds back a location build
    }

    public static final class Palette {
        private final List<BlockState> states = new ArrayList<>();

        public List<BlockState> states() {
            return states;
        }
        private final List<Integer> weights = new ArrayList<>();
        private int total;

        public static @Nullable Palette parse(@Nullable JsonElement el) {
            if (el == null || el.isJsonNull()) return null;
            Palette p = new Palette();
            if (el.isJsonPrimitive()) {
                p.add(parseState(el.getAsString()), 1);
            } else {
                for (var e : el.getAsJsonObject().entrySet()) p.add(parseState(e.getKey()), Math.max(1, e.getValue().getAsInt()));
            }
            return p;
        }

        private void add(BlockState state, int weight) {
            states.add(state);
            weights.add(weight);
            total += weight;
        }

        public BlockState pick(RandomSource random) {
            int roll = random.nextInt(total);
            for (int i = 0; i < states.size(); i++) {
                roll -= weights.get(i);
                if (roll < 0) return states.get(i);
            }
            return states.get(0);
        }
    }

    public static BlockState parseState(String raw) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), raw, false).blockState();
        } catch (Exception e) {
            StoryParseContext ctx = StoryParseContext.get();
            ctx.warnings.add("Unknown block state '" + raw + "' at " + ctx.location());
            return Blocks.AIR.defaultBlockState();
        }
    }

    public record Lamps(BlockState post, BlockState top, int height, int spacing) {}

    public record Feature(ResourceLocation structure, int spacing, double offset, double chance,
                          boolean blend, int blendMargin, int groundLevel) {}

    public static final class Style {
        public final int width;
        public final Palette blocks;
        public final @Nullable Palette edge;
        public final BlockState foundation;
        public final @Nullable Palette deck;
        public final @Nullable BlockState rail;
        public final @Nullable BlockState support;
        public final @Nullable Lamps lamps;
        public final List<Feature> features = new ArrayList<>();
        public final double wiggle;
        public final double wavelength;
        public final int clearHeight;
        public final int maxCut;

        public Style(JsonObject json) {
            width = Math.max(1, StoryJson.getInt(json, "width", 3));
            Palette b = Palette.parse(json.get("blocks"));
            if (b == null) throw new JsonParseException("A path style needs \"blocks\"");
            blocks = b;
            edge = Palette.parse(json.get("edge"));
            foundation = parseState(StoryJson.getString(json, "foundation", "minecraft:dirt"));
            JsonObject bridge = json.has("bridge") ? json.getAsJsonObject("bridge") : new JsonObject();
            deck = bridge.has("deck") ? Palette.parse(bridge.get("deck")) : Palette.parse(new com.google.gson.JsonPrimitive("minecraft:spruce_planks"));
            rail = parseState(StoryJson.getString(bridge, "rail", "minecraft:spruce_fence"));
            support = parseState(StoryJson.getString(bridge, "support", "minecraft:stripped_spruce_log"));
            if (json.has("lamps")) {
                JsonObject l = json.getAsJsonObject("lamps");
                lamps = new Lamps(parseState(StoryJson.getString(l, "post", "minecraft:dark_oak_fence")),
                        parseState(StoryJson.getString(l, "top", "minecraft:lantern")),
                        StoryJson.getInt(l, "height", 3), Math.max(4, StoryJson.getInt(l, "spacing", 24)));
            } else {
                lamps = null;
            }
            for (JsonObject f : StoryJson.objectList(json.get("features"))) {
                features.add(new Feature(StoryJson.requireId(f, "structure"), Math.max(16, StoryJson.getInt(f, "spacing", 150)),
                        StoryJson.getDouble(f, "offset", 6), StoryJson.getDouble(f, "chance", 1.0),
                        StoryJson.getBool(f, "blend", false), Math.max(0, Math.min(8, StoryJson.getInt(f, "blend_margin", 3))),
                        Math.max(0, Math.min(16, StoryJson.getInt(f, "ground_level", 1)))));
            }
            wiggle = StoryJson.getDouble(json, "wiggle", 6);
            wavelength = Math.max(10, StoryJson.getDouble(json, "wavelength", 90));
            clearHeight = StoryJson.getInt(json, "clear_height", 4);
            maxCut = StoryJson.getInt(json, "max_cut", 4);
        }
    }
}
