package de.jakob.lotm.story.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public final class StoryMatchers {

    private StoryMatchers() {}

    public record EntityMatcher(@Nullable ResourceLocation id, @Nullable TagKey<EntityType<?>> typeTag,
                                @Nullable String scoreboardTag, @Nullable String name) implements Predicate<Entity> {

        public static EntityMatcher parse(JsonObject json) {
            String raw = StoryJson.getString(json, "entity", null);
            ResourceLocation id = null;
            TagKey<EntityType<?>> tag = null;
            if (raw != null) {
                if (raw.startsWith("#")) tag = TagKey.create(Registries.ENTITY_TYPE, parseId(raw.substring(1)));
                else {
                    id = parseId(raw);
                    if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                        StoryParseContext.get().warnings.add("Unknown entity type '" + raw + "' at " + StoryParseContext.get().location());
                    }
                }
            }
            return new EntityMatcher(id, tag, StoryJson.getString(json, "tag", null), StoryJson.getString(json, "name", null));
        }

        @Override
        public boolean test(Entity entity) {
            return test(entity, null);
        }

        public boolean test(Entity entity, @Nullable de.jakob.lotm.story.engine.StoryContext ctx) {
            if (id != null && !BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(id)) return false;
            if (typeTag != null && !entity.getType().is(typeTag)) return false;
            if (scoreboardTag != null && !entity.getTags().contains(vars(scoreboardTag, ctx))) return false;
            if (name != null && (entity.getCustomName() == null || !entity.getCustomName().getString().equals(vars(name, ctx)))) return false;
            return true;
        }

        private static String vars(String s, @Nullable de.jakob.lotm.story.engine.StoryContext ctx) {
            if (ctx == null || !s.contains("{var:")) return s;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\{var:([A-Za-z0-9_.\\-]+)}").matcher(s);
            StringBuilder sb = new StringBuilder();
            while (m.find()) m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(ctx.progress().display(m.group(1))));
            m.appendTail(sb);
            return sb.toString();
        }

        public Component describe() {
            if (name != null) return Component.literal(name);
            if (id != null) {
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
                return type.getDescription();
            }
            if (typeTag != null) return Component.literal("#" + typeTag.location());
            if (scoreboardTag != null) return Component.literal(scoreboardTag);
            return Component.literal("any creature");
        }
    }

    public record ItemMatcher(@Nullable ResourceLocation id, @Nullable TagKey<Item> tag) implements Predicate<ItemStack> {

        public static ItemMatcher parse(JsonObject json, String key) {
            String raw = StoryJson.requireString(json, key);
            if (raw.startsWith("#")) return new ItemMatcher(null, TagKey.create(Registries.ITEM, parseId(raw.substring(1))));
            ResourceLocation id = parseId(raw);
            if (!BuiltInRegistries.ITEM.containsKey(id)) {
                StoryParseContext.get().warnings.add("Unknown item '" + raw + "' at " + StoryParseContext.get().location());
            }
            return new ItemMatcher(id, null);
        }

        @Override
        public boolean test(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (id != null) return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id);
            return tag != null && stack.is(tag);
        }

        public Component describe() {
            if (id != null) return BuiltInRegistries.ITEM.get(id).getDescription();
            return Component.literal("#" + (tag == null ? "?" : tag.location()));
        }
    }

    public record BlockMatcher(@Nullable ResourceLocation id, @Nullable TagKey<Block> tag) implements Predicate<BlockState> {

        public static BlockMatcher parse(JsonObject json, String key) {
            String raw = StoryJson.requireString(json, key);
            if (raw.startsWith("#")) return new BlockMatcher(null, TagKey.create(Registries.BLOCK, parseId(raw.substring(1))));
            ResourceLocation id = parseId(raw);
            if (!BuiltInRegistries.BLOCK.containsKey(id)) {
                StoryParseContext.get().warnings.add("Unknown block '" + raw + "' at " + StoryParseContext.get().location());
            }
            return new BlockMatcher(id, null);
        }

        @Override
        public boolean test(BlockState state) {
            if (id != null) return BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id);
            return tag != null && state.is(tag);
        }

        public Component describe() {
            if (id != null) return BuiltInRegistries.BLOCK.get(id).getName();
            return Component.literal("#" + (tag == null ? "?" : tag.location()));
        }
    }

    public static ResourceLocation parseId(String raw) {
        ResourceLocation rl = ResourceLocation.tryParse(raw);
        if (rl == null) throw new JsonParseException("Invalid resource id '" + raw + "'");
        return rl;
    }
}
