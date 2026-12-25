package de.jakob.lotm.story.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.condition.StoryCondition;
import de.jakob.lotm.story.condition.StoryConditions;
import de.jakob.lotm.story.data.StoryJson;
import de.jakob.lotm.story.data.StoryMatchers;
import de.jakob.lotm.story.data.StoryParseContext;
import de.jakob.lotm.story.data.StoryText;
import de.jakob.lotm.story.engine.StoryContext;
import de.jakob.lotm.story.engine.StoryContext.Target;
import de.jakob.lotm.story.engine.StoryManager;
import de.jakob.lotm.story.engine.StoryLocations;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.item.component.WrittenBookContent;
import java.util.Optional;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class StoryActions {

    private static final Map<String, Function<JsonObject, StoryAction>> TYPES = new LinkedHashMap<>();

    private StoryActions() {}

    public static void register(String type, Function<JsonObject, StoryAction> parser) {
        TYPES.put(type, parser);
    }

    public static Iterable<String> types() {
        return TYPES.keySet();
    }

    public static List<StoryAction> parseList(JsonElement el) {
        List<StoryAction> out = new ArrayList<>();
        for (JsonObject o : StoryJson.objectList(el)) out.add(parse(o));
        return out;
    }

    public static StoryAction parse(JsonObject json) {
        String type = StoryJson.requireString(json, "type");
        Function<JsonObject, StoryAction> parser = TYPES.get(type);
        if (parser == null) throw new JsonParseException("Unknown action type '" + type + "'. Known: " + TYPES.keySet());
        StoryAction action = parser.apply(json);
        if (json.has("if")) {
            StoryCondition guard = StoryConditions.parseField(json, "if");
            StoryAction inner = action;
            return ctx -> { if (guard.test(ctx)) inner.run(ctx); };
        }
        return action;
    }

    public static Target target(JsonObject json) {
        return Target.parse(StoryJson.getString(json, "target", null), Target.ALL);
    }

    static {
        register("message", json -> {
            StoryText text = StoryText.parse(json.get("text"));
            Target t = target(json);
            return ctx -> ctx.targets(t).forEach(p -> AbilityUtil.sendActionBar(p, text.resolve(ctx, p)));
        });
        register("actionbar", json -> {
            StoryText text = StoryText.parse(json.get("text"));
            Target t = target(json);
            return ctx -> ctx.targets(t).forEach(p -> p.connection.send(new ClientboundSetActionBarTextPacket(text.resolve(ctx, p))));
        });
        register("title", json -> {
            StoryText title = StoryText.parse(json.get("title"));
            StoryText subtitle = StoryText.parse(json.get("subtitle"));
            int in = StoryJson.getInt(json, "fade_in", 10), stay = StoryJson.getInt(json, "stay", 70), out = StoryJson.getInt(json, "fade_out", 20);
            Target t = target(json);
            return ctx -> ctx.targets(t).forEach(p -> {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
                if (!subtitle.isEmpty()) p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle.resolve(ctx, p)));
                p.connection.send(new ClientboundSetTitleTextPacket(title.resolve(ctx, p)));
            });
        });
        register("sound", json -> {
            ResourceLocation id = StoryJson.requireId(json, "sound");
            float volume = StoryJson.getFloat(json, "volume", 1f), pitch = StoryJson.getFloat(json, "pitch", 1f);
            Target t = target(json);
            return ctx -> {
                SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(id).orElseGet(() -> SoundEvent.createVariableRangeEvent(id));
                ctx.targets(t).forEach(p -> p.playNotifySound(sound, SoundSource.MASTER, volume, pitch));
            };
        });
        register("dialogue", json -> {
            StoryText speaker = StoryText.parse(json.get("speaker"));
            List<StoryText> lines = ChoiceAction.parseLines(json);
            Target t = target(json);
            return ctx -> StoryManager.sendDialogue(ctx, ctx.targets(t), speaker, lines);
        });
        register("choice", ChoiceAction::new);

        register("start_quest", json -> {
            String quest = StoryJson.requireString(json, "quest");
            StoryParseContext.refQuest(quest);
            return ctx -> StoryManager.startQuest(ctx, quest);
        });
        register("complete_quest", json -> {
            String quest = StoryJson.requireString(json, "quest");
            StoryParseContext.refQuest(quest);
            return ctx -> StoryManager.completeQuest(ctx, quest);
        });
        register("fail_quest", json -> {
            String quest = StoryJson.requireString(json, "quest");
            StoryParseContext.refQuest(quest);
            return ctx -> StoryManager.failQuest(ctx, quest);
        });
        register("set_chapter", json -> {
            String chapter = StoryJson.requireString(json, "chapter");
            StoryParseContext.refChapter(chapter);
            boolean announce = StoryJson.getBool(json, "announce", true);
            return ctx -> StoryManager.setChapter(ctx, chapter, announce);
        });
        register("end_story", json -> {
            String ending = StoryJson.getString(json, "ending", "default");
            return ctx -> StoryManager.endStory(ctx, ending);
        });
        register("set_var", json -> {
            String name = StoryJson.requireString(json, "name");
            var raw = json.get("value");
            if (raw != null && raw.isJsonPrimitive() && raw.getAsJsonPrimitive().isString()) {
                String text = raw.getAsString();
                return ctx -> {
                    ctx.progress().setText(name, text);
                    StoryManager.markDirty(ctx.progress());
                };
            }
            int value = StoryJson.getInt(json, "value", 1);
            return ctx -> StoryManager.setVar(ctx, name, value);
        });
        register("add_var", json -> {
            String name = StoryJson.requireString(json, "name");
            int amount = StoryJson.getInt(json, "amount", 1);
            return ctx -> StoryManager.setVar(ctx, name, ctx.progress().getVar(name) + amount);
        });
        register("trigger", json -> {
            String id = StoryJson.requireString(json, "id");
            int amount = StoryJson.getInt(json, "amount", 1);
            return ctx -> StoryManager.trigger(ctx, id, amount);
        });

        register("if", json -> {
            StoryCondition condition = StoryConditions.parse(json.has("condition") ? json.get("condition") : json.get("conditions"));
            List<StoryAction> then = parseList(json.get("then"));
            List<StoryAction> otherwise = parseList(json.get("else"));
            return ctx -> StoryAction.runAll(condition.test(ctx) ? then : otherwise, ctx);
        });
        register("random", json -> {
            List<Integer> weights = new ArrayList<>();
            List<List<StoryAction>> branches = new ArrayList<>();
            for (JsonObject o : StoryJson.objectList(json.get("options"))) {
                weights.add(Math.max(0, StoryJson.getInt(o, "weight", 1)));
                branches.add(parseList(o.get("actions")));
            }
            int total = weights.stream().mapToInt(Integer::intValue).sum();
            return ctx -> {
                if (total <= 0) return;
                int roll = ctx.server().overworld().getRandom().nextInt(total);
                for (int i = 0; i < branches.size(); i++) {
                    roll -= weights.get(i);
                    if (roll < 0) { StoryAction.runAll(branches.get(i), ctx); return; }
                }
            };
        });
        register("delay", json -> {
            int ticks = Math.max(1, StoryJson.getInt(json, "ticks", 20));
            List<StoryAction> actions = parseList(json.get("actions"));
            // the same JSON always gets the same key, so a delay saved before a restart finds its actions again
            String body = json.toString();
            String key = Integer.toHexString(body.hashCode()) + ":" + body.length();
            de.jakob.lotm.story.engine.StoryDelays.register(key, actions);
            return ctx -> de.jakob.lotm.story.engine.StoryDelays.schedule(ctx, key, ticks);
        });

        register("give", json -> {
            JsonObject stackJson;
            if (json.has("stack")) {
                stackJson = json.getAsJsonObject("stack");
            } else {
                stackJson = new JsonObject();
                stackJson.addProperty("id", StoryJson.requireString(json, "item"));
                stackJson.addProperty("count", StoryJson.getInt(json, "count", 1));
                if (json.has("components")) stackJson.add("components", json.get("components"));
            }
            boolean keep = StoryJson.getBool(json, "keep", true);
            Target t = target(json);
            return ctx -> {
                RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, ctx.server().registryAccess());
                ItemStack template = ItemStack.CODEC.parse(ops, stackJson)
                        .resultOrPartial(err -> LOTMCraft.LOGGER.warn("[Story] Invalid item in give action: {}", err))
                        .orElse(ItemStack.EMPTY);
                if (template.isEmpty()) return;
                for (ServerPlayer p : ctx.targets(t)) {
                    ItemStack stack = template.copy();
                    if (keep) de.jakob.lotm.story.engine.StoryItems.give(p, stack);
                    else if (!p.getInventory().add(stack)) p.drop(stack, false);
                }
            };
        });
        register("take", json -> {
            StoryMatchers.ItemMatcher item = StoryMatchers.ItemMatcher.parse(json, "item");
            int count = StoryJson.getInt(json, "count", 1);
            Target t = target(json);
            return ctx -> ctx.targets(t).forEach(p -> {
                int taken = p.getInventory().clearOrCountMatchingItems(item, count, p.inventoryMenu.getCraftSlots());
                de.jakob.lotm.story.engine.StoryItems.forget(p, item, taken);
            });
        });
        register("xp", json -> {
            int amount = StoryJson.getInt(json, "amount", 10);
            boolean levels = StoryJson.getBool(json, "levels", false);
            Target t = target(json);
            return ctx -> ctx.targets(t).forEach(p -> {
                if (levels) p.giveExperienceLevels(amount); else p.giveExperiencePoints(amount);
            });
        });
        register("effect", json -> {
            ResourceLocation id = StoryJson.requireId(json, "effect");
            int duration = StoryJson.getInt(json, "duration", 200), amplifier = StoryJson.getInt(json, "amplifier", 0);
            Target t = target(json);
            return ctx -> BuiltInRegistries.MOB_EFFECT.getHolder(id).ifPresent(effect ->
                    ctx.targets(t).forEach(p -> p.addEffect(new MobEffectInstance(effect, duration, amplifier))));
        });
        register("teleport", json -> {
            String location = StoryJson.getString(json, "location", null);
            if (location != null) StoryParseContext.refLocation(location);
            double x = StoryJson.getDouble(json, location != null ? "dx" : "x", 0);
            double y = StoryJson.getDouble(json, location != null ? "dy" : "y", location != null ? 0 : 64);
            double z = StoryJson.getDouble(json, location != null ? "dz" : "z", 0);
            float yaw = StoryJson.getFloat(json, "yaw", 0), pitch = StoryJson.getFloat(json, "pitch", 0);
            ResourceLocation dim = json.has("dimension") ? StoryJson.requireId(json, "dimension") : null;
            boolean surface = StoryJson.getBool(json, "surface", false);
            Target t = target(json);
            return ctx -> {
                ServerLevel fixedLevel = null;
                double bx = x, by = y, bz = z;
                if (location != null) {
                    GlobalPos pos = StoryLocations.get(ctx, location);
                    if (pos == null) return;
                    fixedLevel = ctx.server().getLevel(pos.dimension());
                    bx += pos.pos().getX() + 0.5;
                    by += pos.pos().getY();
                    bz += pos.pos().getZ() + 0.5;
                } else if (dim != null) {
                    fixedLevel = ctx.server().getLevel(ResourceKey.create(Registries.DIMENSION, dim));
                }
                for (ServerPlayer p : ctx.targets(t)) {
                    ServerLevel level = fixedLevel != null ? fixedLevel : p.serverLevel();
                    double ty = by;
                    if (surface) {
                        ty = level.getChunk((int) Math.floor(bx) >> 4, (int) Math.floor(bz) >> 4)
                                .getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                        (int) Math.floor(bx) & 15, (int) Math.floor(bz) & 15) + 1;
                    }
                    List<net.minecraft.world.entity.LivingEntity> followers = p.serverLevel().getEntitiesOfClass(
                            net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(32),
                            e -> de.jakob.lotm.util.helper.subordinates.SubordinateUtils.isSubordinateOf(e, p.getUUID()));
                    p.fallDistance = 0;
                    p.teleportTo(level, bx, ty, bz, yaw, pitch);
                    int n = 0;
                    for (net.minecraft.world.entity.LivingEntity f : followers) {
                        double a2 = n++ * 2.1;
                        f.teleportTo(level, bx + Math.cos(a2) * 1.5, ty, bz + Math.sin(a2) * 1.5, java.util.Set.of(), f.getYRot(), f.getXRot());
                        f.fallDistance = 0;
                    }
                }
            };
        });
        register("command", json -> {
            String command = StoryJson.requireString(json, "command");
            boolean asServer = "server".equalsIgnoreCase(StoryJson.getString(json, "as", "player"));
            Target t = target(json);
            return ctx -> {
                if (asServer) {
                    CommandSourceStack source = ctx.server().createCommandSourceStack().withPermission(4).withSuppressedOutput();
                    if (ctx.player() != null) source = source.withLevel(ctx.player().serverLevel()).withPosition(ctx.player().position());
                    String cmd = ctx.player() == null ? command : command.replace("{player}", ctx.player().getGameProfile().getName());
                    ctx.server().getCommands().performPrefixedCommand(source, cmd);
                    return;
                }
                for (ServerPlayer p : ctx.targets(t)) {
                    CommandSourceStack source = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
                    ctx.server().getCommands().performPrefixedCommand(source, command.replace("{player}", p.getGameProfile().getName()));
                }
            };
        });
        register("spawn", json -> {
            boolean npc = json.has("npc");
            ResourceLocation id = json.has("entity") ? StoryJson.requireId(json, "entity") : de.jakob.lotm.story.data.StoryLocationSpec.NPC_TYPE;
            String snbt = npc ? de.jakob.lotm.story.npc.StoryNpcEntity.npcNbt(json.getAsJsonObject("npc"), StoryJson.getString(json, "nbt", "{}"))
                    : StoryJson.getString(json, "nbt", "{}");
            String location = StoryJson.getString(json, "location", null);
            if (location != null) StoryParseContext.refLocation(location);
            boolean relative = location == null && !json.has("x");
            boolean offsets = location != null || relative;
            double x = StoryJson.getDouble(json, offsets ? "dx" : "x", 0);
            double y = StoryJson.getDouble(json, offsets ? "dy" : "y", 0);
            double z = StoryJson.getDouble(json, offsets ? "dz" : "z", 0);
            ResourceLocation dim = json.has("dimension") ? StoryJson.requireId(json, "dimension") : null;
            String tag = StoryJson.getString(json, "tag", null);
            StoryText name = StoryText.parse(json.get("name"));
            boolean persistent = StoryJson.getBool(json, "persistent", true);
            boolean invulnerable = StoryJson.getBool(json, "invulnerable", false);
            boolean noAi = StoryJson.getBool(json, "no_ai", false);
            boolean unique = StoryJson.getBool(json, "unique", false);
            boolean unkillable = StoryJson.getBool(json, "unkillable", false);
            boolean bossBar = StoryJson.getBool(json, "boss_bar", false);
            double health = StoryJson.getDouble(json, "health", 0);
            float yaw = StoryJson.getFloat(json, "yaw", 0);
            de.jakob.lotm.story.data.StorySnap snap = de.jakob.lotm.story.data.StorySnap.parse(json.get("snap"));
            net.minecraft.nbt.CompoundTag replace = !json.has("replace") || (json.get("replace").isJsonPrimitive()
                    && json.getAsJsonPrimitive("replace").isBoolean() && !json.get("replace").getAsBoolean()) ? null
                    : de.jakob.lotm.story.npc.StoryNpcVanish.parse(json.get("replace").isJsonPrimitive()
                    && json.getAsJsonPrimitive("replace").isBoolean() ? new com.google.gson.JsonPrimitive("away") : json.get("replace"));
            if (replace != null && tag == null) throw new IllegalArgumentException("\"replace\" needs a \"tag\"");
            return ctx -> {
                if (replace != null) de.jakob.lotm.story.npc.StoryNpcVanish.issue(ctx.server(), tag, replace);
                else if (unique && tag != null && StoryLocations.exists(ctx.server(), tag)) return;
                ServerLevel level;
                Vec3 pos;
                if (location != null) {
                    GlobalPos g = StoryLocations.get(ctx, location);
                    if (g == null) return;
                    level = ctx.server().getLevel(g.dimension());
                    pos = new Vec3(g.pos().getX() + 0.5 + x, g.pos().getY() + y, g.pos().getZ() + 0.5 + z);
                } else if (relative) {
                    ServerPlayer anchor = ctx.player() != null ? ctx.player() : ctx.members().stream().findFirst().orElse(null);
                    if (anchor == null) return;
                    level = anchor.serverLevel();
                    pos = anchor.position().add(x, y, z);
                } else {
                    level = dim == null ? ctx.server().overworld() : ctx.server().getLevel(ResourceKey.create(Registries.DIMENSION, dim));
                    pos = new Vec3(x, y, z);
                }
                if (level == null) return;
                net.minecraft.world.entity.Entity spawned = StoryLocations.spawn(level, id, snbt, pos.x, pos.y, pos.z, yaw, tag,
                        name.isEmpty() ? null : name.resolve(ctx, ctx.player()), invulnerable, noAi, persistent, snap);
                if (spawned instanceof net.minecraft.world.entity.LivingEntity living) {
                    if (unkillable) living.addTag(de.jakob.lotm.story.engine.StoryCombat.UNKILLABLE_TAG);
                    if (health > 0) de.jakob.lotm.story.engine.StoryCombat.setMaxHealth(living, health);
                    if (bossBar) de.jakob.lotm.story.engine.StoryCombat.trackBoss(living);
                }
            };
        });
        register("resolve_location", json -> {
            List<String> ids = StoryJson.stringList(json, json.has("locations") ? "locations" : "location");
            ids.forEach(StoryParseContext::refLocation);
            return ctx -> ids.forEach(id -> StoryLocations.get(ctx, id));
        });
        register("give_compass", json -> {
            String location = StoryJson.requireString(json, "location");
            StoryParseContext.refLocation(location);
            StoryText name = StoryText.parse(json.get("name"));
            List<StoryText> lore = loreLines(json);
            Target t = target(json);
            return ctx -> {
                GlobalPos pos = StoryLocations.get(ctx, location);
                if (pos == null) return;
                for (ServerPlayer p : ctx.targets(t)) {
                    ItemStack stack = new ItemStack(Items.COMPASS);
                    stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(pos), false));
                    decorate(stack, name, lore, ctx, p);
                    de.jakob.lotm.story.engine.StoryItems.give(p, stack);
                }
            };
        });
        register("waypoint", json -> {
            String location = StoryJson.requireString(json, "location");
            StoryParseContext.refLocation(location);
            String id = StoryJson.getString(json, "id", location);
            String name = json.has("name") ? json.get("name").toString() : "";
            StoryText shown = json.has("name") ? StoryText.parse(json.get("name")) : StoryText.of(location.replace('_', ' '));
            boolean announce = StoryJson.getBool(json, "announce", true);
            return ctx -> {
                StoryLocations.get(ctx, location); // places it (or its provisional spot) now, so the map can show it
                boolean isNew = ctx.progress().waypoints().put(id, new String[]{location, name}) == null;
                StoryManager.markDirty(ctx.progress());
                if (announce && isNew) {
                    for (ServerPlayer p : ctx.members()) {
                        AbilityUtil.sendActionBar(p, net.minecraft.network.chat.Component.translatable("story.lotmcraft.map.marked",
                                        shown.resolve(ctx, p), net.minecraft.network.chat.Component.keybind("key.lotmcraft.story_map"))
                                .withStyle(net.minecraft.ChatFormatting.GOLD));
                    }
                }
            };
        });
        register("remove_waypoint", json -> {
            String id = StoryJson.requireString(json, "id");
            return ctx -> {
                if ("all".equals(id)) ctx.progress().waypoints().clear(); else ctx.progress().waypoints().remove(id);
                StoryManager.markDirty(ctx.progress());
            };
        });
        register("give_book", json -> {
            StoryText title = StoryText.parse(json.get("title"));
            String author = StoryJson.getString(json, "author", "");
            List<StoryText> pages = new ArrayList<>();
            var pagesEl = json.get("pages");
            if (pagesEl != null) {
                if (pagesEl.isJsonArray()) pagesEl.getAsJsonArray().forEach(e -> pages.add(StoryText.parse(e)));
                else pages.add(StoryText.parse(pagesEl));
            }
            List<StoryText> lore = loreLines(json);
            Target t = target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    List<Filterable<Component>> content = new ArrayList<>();
                    for (StoryText page : pages) content.add(Filterable.passThrough(page.resolve(ctx, p)));
                    ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
                    String titleText = title.resolve(ctx, p).getString();
                    if (titleText.length() > 32) titleText = titleText.substring(0, 32);
                    stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                            Filterable.passThrough(titleText), author, 0, content, true));
                    decorate(stack, StoryText.EMPTY, lore, ctx, p);
                    de.jakob.lotm.story.engine.StoryItems.give(p, stack);
                }
            };
        });
        register("give_item", json -> {
            ResourceLocation id = StoryJson.requireId(json, "item");
            int count = StoryJson.getInt(json, "count", 1);
            StoryText name = StoryText.parse(json.get("name"));
            List<StoryText> lore = loreLines(json);
            // the story's own textures: overrides on the vanilla item's model (assets/minecraft/models/item)
            int model = StoryJson.getInt(json, "custom_model_data", 0);
            Target t = target(json);
            return ctx -> {
                var item = BuiltInRegistries.ITEM.getOptional(id);
                if (item.isEmpty()) return;
                for (ServerPlayer p : ctx.targets(t)) {
                    ItemStack stack = new ItemStack(item.get(), count);
                    decorate(stack, name, lore, ctx, p);
                    if (model != 0) stack.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(model));
                    de.jakob.lotm.story.engine.StoryItems.give(p, stack);
                }
            };
        });
        register("npc", json -> {
            String tag = StoryJson.requireString(json, "tag");
            String form = StoryJson.getString(json, "form", null);
            String formNbt = StoryJson.getString(json, "form_nbt", null);
            String skin = StoryJson.getString(json, "skin", null);
            String pose = StoryJson.getString(json, "pose", null);
            Boolean slim = json.has("slim") ? StoryJson.getBool(json, "slim", false) : null;
            Boolean look = json.has("look_at_players") ? StoryJson.getBool(json, "look_at_players", true) : null;
            Boolean throughWalls = json.has("name_through_walls") ? StoryJson.getBool(json, "name_through_walls", true) : null;
            StoryText name = StoryText.parse(json.get("name"));
            String walkTo = StoryJson.getString(json, "walk_to", null);
            if (walkTo != null) StoryParseContext.refLocation(walkTo);
            double wdx = StoryJson.getDouble(json, "dx", 0), wdy = StoryJson.getDouble(json, "dy", 0), wdz = StoryJson.getDouble(json, "dz", 0);
            double speed = StoryJson.getDouble(json, "speed", 0.6);
            Float yaw = json.has("yaw") ? StoryJson.getFloat(json, "yaw", 0) : null;
            Float keepDistance = json.has("keep_distance") ? StoryJson.getFloat(json, "keep_distance", 0) : null;
            net.minecraft.nbt.CompoundTag vanish = json.has("vanish") ? de.jakob.lotm.story.npc.StoryNpcVanish.parse(json.get("vanish")) : null;
            List<JsonObject> route = new ArrayList<>();
            if (json.has("route")) {
                for (var el : json.getAsJsonArray("route")) {
                    JsonObject o;
                    if (el.isJsonPrimitive()) { o = new JsonObject(); o.addProperty("location", el.getAsString()); }
                    else o = el.getAsJsonObject();
                    StoryParseContext.refLocation(StoryJson.requireString(o, "location"));
                    route.add(o);
                }
            }
            boolean loop = StoryJson.getBool(json, "loop", false);
            Boolean follow = json.has("follow") ? StoryJson.getBool(json, "follow", true) : null;
            return ctx -> {
                if (vanish != null) {
                    de.jakob.lotm.story.npc.StoryNpcVanish.issue(ctx.server(), tag, vanish);
                    return;
                }
                Vec3 walkTarget = null;
                if (walkTo != null) {
                    GlobalPos g = StoryLocations.get(ctx, walkTo);
                    if (g == null) return;
                    walkTarget = new Vec3(g.pos().getX() + 0.5 + wdx, g.pos().getY() + wdy, g.pos().getZ() + 0.5 + wdz);
                }
                List<Vec3> points = new ArrayList<>();
                for (JsonObject o : route) {
                    GlobalPos g = StoryLocations.get(ctx, StoryJson.requireString(o, "location"));
                    if (g == null) return;
                    points.add(new Vec3(g.pos().getX() + 0.5 + StoryJson.getDouble(o, "dx", 0), g.pos().getY() + StoryJson.getDouble(o, "dy", 0),
                            g.pos().getZ() + 0.5 + StoryJson.getDouble(o, "dz", 0)));
                }
                for (ServerLevel level : ctx.server().getAllLevels()) {
                    for (var e : level.getAllEntities()) {
                        if (!(e instanceof de.jakob.lotm.story.npc.StoryNpcEntity npc) || !e.getTags().contains(tag)) continue;
                        if (follow != null) npc.follow(follow ? new Vec3(wdx, 0, wdz) : null, speed);
                        if (!points.isEmpty()) npc.walkRoute(points, speed, loop);
                        if (form != null) npc.setForm(form);
                        if (formNbt != null) npc.setFormNbt(formNbt);
                        if (skin != null) npc.setSkin(skin);
                        if (walkTarget != null) npc.walkTo(walkTarget, speed, pose, yaw);
                        else if (pose != null) npc.setStoryPose(pose);
                        if (slim != null) npc.setSlim(slim);
                        if (look != null) npc.setLookAtPlayers(look);
                        if (throughWalls != null) npc.setNameThroughWalls(throughWalls);
                        if (keepDistance != null) npc.setKeepDistance(keepDistance);
                        if (!name.isEmpty()) npc.setCustomName(name.resolve(ctx, ctx.player()));
                    }
                }
            };
        });
        register("show_choice", json -> {
            String choice = StoryJson.requireString(json, "choice");
            StoryParseContext.refChoice(choice);
            return ctx -> {
                ChoiceAction action = ctx.story().choice(choice);
                if (action != null) StoryManager.presentChoice(ctx, action);
            };
        });

        register("set_beyonder", json -> {
            String pathway = StoryJson.requireString(json, "pathway");
            int sequence = StoryJson.getInt(json, "sequence", 9);
            Target t = target(json);
            return ctx -> ctx.targets(t).forEach(p -> BeyonderData.setBeyonder(p, pathway, sequence));
        });

        StoryWorldActions.register();
        StoryBeyonderActions.register();
        StoryExtras.register();
        StoryForsaken.register();
        register("document", json -> {
            String id = StoryJson.requireString(json, "id");
            de.jakob.lotm.story.data.StoryParseContext.refDocument(id);
            boolean show = StoryJson.getBool(json, "show", true);
            Target t = target(json);
            return ctx -> de.jakob.lotm.story.engine.StoryJournal.give(ctx, ctx.targets(t), id, show);
        });
        register("learn", json -> {
            List<String> ids = new ArrayList<>();
            if (json.get("id").isJsonArray()) json.getAsJsonArray("id").forEach(e -> ids.add(e.getAsString()));
            else ids.add(json.get("id").getAsString());
            return ctx -> {
                for (String id : ids) ctx.progress().setVar("know." + id, 1);
                StoryManager.markDirty(ctx.progress());
            };
        });
    }

    public static List<StoryAction> parseWorldBlock(JsonObject world) {
        return StoryWorldActions.parseWorldBlock(world);
    }

    private static List<StoryText> loreLines(JsonObject json) {
        List<StoryText> lore = new ArrayList<>();
        var el = json.get("lore");
        if (el == null) return lore;
        if (el.isJsonArray()) el.getAsJsonArray().forEach(e -> lore.add(StoryText.parse(e)));
        else lore.add(StoryText.parse(el));
        return lore;
    }

    private static void decorate(ItemStack stack, StoryText name, List<StoryText> lore, StoryContext ctx, ServerPlayer p) {
        if (!name.isEmpty()) {
            stack.set(DataComponents.CUSTOM_NAME, name.resolve(ctx, p).copy().withStyle(st -> st.withItalic(false)));
        }
        if (!lore.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            for (StoryText l : lore) lines.add(l.resolve(ctx, p).copy().withStyle(st -> st.withItalic(true).withColor(0xA8A29A)));
            stack.set(DataComponents.LORE, new ItemLore(lines));
        }
    }

    public static StoryAction message(Component text) {
        return ctx -> ctx.members().forEach(p -> AbilityUtil.sendActionBar(p, text));
    }
}