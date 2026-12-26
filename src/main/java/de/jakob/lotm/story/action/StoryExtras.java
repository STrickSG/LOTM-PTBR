package de.jakob.lotm.story.action;

import com.google.gson.JsonObject;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.acting.method.ActingEngine;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.beyonders.potions.PotionItemHandler;
import de.jakob.lotm.beyonders.potions.PotionRecipe;
import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import de.jakob.lotm.beyonders.potions.PotionRecipes;
import de.jakob.lotm.dimension.forsaken_land.isle.court.SasrirEncounter;
import de.jakob.lotm.story.condition.StoryConditions;
import de.jakob.lotm.story.data.StoryJson;
import de.jakob.lotm.story.engine.StoryItems;
import de.jakob.lotm.story.engine.StoryManager;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class StoryExtras {

    private StoryExtras() {}

    public static @Nullable PotionRecipe recipe(String pathway, int sequence) {
        BeyonderPotion potion = PotionItemHandler.selectPotionOfPathwayAndSequence(null, pathway, sequence);
        if (potion == null) return null;
        for (PotionRecipe r : PotionRecipes.RECIPES) if (r.potion() == potion) return r;
        return null;
    }

    public static @Nullable ItemStack recipeItem(PotionRecipe recipe) {
        for (var holder : PotionRecipeItemHandler.ITEMS.getEntries()) {
            if (holder.get() instanceof PotionRecipeItem item && item.getRecipe() == recipe) return new ItemStack(item);
        }
        return null;
    }

    public static List<ItemStack> ingredients(PotionRecipe r) {
        return List.of(r.supplementaryIngredient1(), r.supplementaryIngredient2(), r.supplementaryIngredient3(),
                r.supplementaryIngredient4(), r.mainIngredient());
    }

    private static String pathwayFor(ServerPlayer p, String spec) {
        return spec == null || spec.isBlank() || spec.equals("player") ? BeyonderData.getPathway(p) : spec;
    }

    private static int sequenceFor(ServerPlayer p, int spec) {
        // negative = relative to the player: -1 = one step up from where they are
        return spec > 0 ? spec : BeyonderData.getSequence(p) + spec;
    }

    private static void teleportWithFollowers(ServerPlayer p, ServerLevel level, Vec3 to, float yaw) {
        List<net.minecraft.world.entity.LivingEntity> followers = p.serverLevel().getEntitiesOfClass(
                net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(32),
                e -> de.jakob.lotm.util.helper.subordinates.SubordinateUtils.isSubordinateOf(e, p.getUUID()));
        p.fallDistance = 0;
        SasrirEncounter.grantPassage(p, level);
        p.teleportTo(level, to.x, to.y, to.z, yaw, 0);
        int n = 0;
        for (net.minecraft.world.entity.LivingEntity f : followers) {
            double a = n++ * 2.1;
            f.teleportTo(level, to.x + Math.cos(a) * 1.5, to.y, to.z + Math.sin(a) * 1.5, java.util.Set.of(), f.getYRot(), f.getXRot());
        }
    }

    private static boolean holds(ServerPlayer p, ItemStack need) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(need.getItem())) n += s.getCount();
        return n >= need.getCount();
    }

    public static boolean holdsMain(ServerPlayer p, PotionRecipe r) {
        if (holds(p, r.mainIngredient())) return true;
        var characteristic = de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler
                .selectCharacteristicOfPathwayAndSequence(r.potion().getPathway(), r.potion().getSequence());
        return characteristic != null && holds(p, new ItemStack(characteristic));
    }

    public static void register() {
        StoryActions.register("brewing_kit", json -> {
            int sequence = StoryJson.getInt(json, "sequence", -1);
            String pathway = StoryJson.getString(json, "pathway", "player");
            boolean withRecipe = StoryJson.getBool(json, "recipe", true);
            String which = StoryJson.getString(json, "ingredients", "all");
            java.util.List<Integer> slots = new java.util.ArrayList<>();
            if (json.has("slots")) for (var el : json.getAsJsonArray("slots")) slots.add(el.getAsInt());
            de.jakob.lotm.story.engine.StoryContext.Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    PotionRecipe r = recipe(pathwayFor(p, pathway), sequenceFor(p, sequence));
                    if (r == null) continue;
                    List<ItemStack> give = new ArrayList<>();
                    if (withRecipe) {
                        ItemStack item = recipeItem(r);
                        if (item != null) give.add(item);
                    }
                    List<ItemStack> all = ingredients(r);
                    for (int k = 0; k < all.size(); k++) {
                        ItemStack need = all.get(k);
                        String ns = BuiltInRegistries.ITEM.getKey(need.getItem()).getNamespace();
                        boolean vanilla = ns.equals("minecraft");
                        if (!slots.isEmpty()) {
                            boolean wanted = which.equals("all") || (which.equals("mod") && !vanilla) || (which.equals("vanilla") && vanilla);
                            if (slots.contains(k) && wanted) give.add(need.copy());
                            continue;
                        }
                        if (which.equals("all") || (which.equals("mod") && !vanilla) || (which.equals("vanilla") && vanilla)) give.add(need.copy());
                    }
                    int until = r.potion().getSequence();
                    for (ItemStack s : give) StoryItems.give(p, s, until);
                }
            };
        });
        StoryActions.register("acting_deed", json -> {
            String principle = StoryJson.getString(json, "principle", "");
            String scene = StoryJson.getString(json, "scene", principle);
            de.jakob.lotm.story.engine.StoryContext.Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) ActingEngine.storyDeed(p, principle, scene);
            };
        });
        StoryActions.register("digest", json -> {
            float amount = StoryJson.getFloat(json, "amount", 0.1f);
            de.jakob.lotm.story.engine.StoryContext.Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) if (BeyonderData.isBeyonder(p)) BeyonderData.digest(p, amount, true);
            };
        });
        StoryActions.register("sanity", json -> {
            float amount = StoryJson.getFloat(json, "amount", -0.05f);
            de.jakob.lotm.story.engine.StoryContext.Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    var s = p.getData(ModAttachments.SANITY_COMPONENT);
                    s.setSanityAndSync(s.getSanity() + amount, p);
                }
            };
        });
        StoryActions.register("save_position", json -> {
            String id = StoryJson.requireString(json, "id");
            de.jakob.lotm.story.engine.StoryContext.Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    ctx.progress().setText("pos." + id + "." + p.getUUID(), p.level().dimension().location() + " "
                            + p.getX() + " " + p.getY() + " " + p.getZ() + " " + p.getYRot());
                }
                StoryManager.markDirty(ctx.progress());
            };
        });
        StoryActions.register("spirit_world", json -> {
            boolean enter = StoryJson.getBool(json, "enter", true);
            de.jakob.lotm.story.engine.StoryContext.Target t = StoryActions.target(json);
            return ctx -> {
                ServerLevel spirit = ctx.server().getLevel(de.jakob.lotm.dimension.ModDimensions.SPIRIT_WORLD_DIMENSION_KEY);
                if (spirit == null) return;
                for (ServerPlayer p : ctx.targets(t)) {
                    if (enter) {
                        if (p.level() == spirit) continue;
                        ctx.progress().setText("pos.spirit_world." + p.getUUID(), p.level().dimension().location() + " "
                                + p.getX() + " " + p.getY() + " " + p.getZ() + " " + p.getYRot());
                        Vec3 at = de.jakob.lotm.dimension.spirit_world.SpiritWorldHandler.getCoordinatesInSpiritWorld(p.position(), spirit);
                        net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(at);
                        int guard = 0;
                        while (!spirit.getBlockState(pos).isAir() && guard++ < 256) pos = pos.above();
                        if (spirit.getBlockState(pos.below()).isAir())
                            spirit.setBlockAndUpdate(pos.below(), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState());
                        SasrirEncounter.grantPassage(p, spirit);
                        p.teleportTo(spirit, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot(), p.getXRot());
                        spirit.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 120, 1.5, 1, 1.5, 0.01);
                    } else {
                        String saved = ctx.progress().getText("pos.spirit_world." + p.getUUID());
                        if (saved == null || p.level() != spirit) continue;
                        String[] a = saved.split(" ");
                        ServerLevel level = ctx.server().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(a[0])));
                        if (level == null) continue;
                        p.teleportTo(level, Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]), Float.parseFloat(a[4]), p.getXRot());
                        p.fallDistance = 0;
                    }
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.7f);
                }
                StoryManager.markDirty(ctx.progress());
            };
        });
        StoryActions.register("death_guard", json -> {
            boolean remove = StoryJson.getBool(json, "remove", false);
            String trigger = StoryJson.getString(json, "trigger", "");
            boolean once = StoryJson.getBool(json, "once", true);
            float heal = StoryJson.getFloat(json, "heal", 0.3f);
            de.jakob.lotm.story.engine.StoryContext.Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    if (remove) de.jakob.lotm.story.engine.StoryCombat.clearDeathGuard(p);
                    else de.jakob.lotm.story.engine.StoryCombat.setDeathGuard(p, trigger, once, heal);
                }
            };
        });
        StoryActions.register("forsaken_landfall", json -> {
            int along = StoryJson.getInt(json, "along", 220);
            de.jakob.lotm.story.engine.StoryContext.Target t = StoryActions.target(json);
            return ctx -> {
                var isle = de.jakob.lotm.dimension.forsaken_land.isle.ForsakenIsle.state();
                ServerLevel overworld = ctx.server().overworld();
                for (ServerPlayer p : ctx.targets(t)) {
                    if (isle != null) {
                        var frame = de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame.of(isle.geometry());
                        int middle = de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame.WIDTH / 2;
                        int x = frame.worldX(along, middle), z = frame.worldZ(along, middle);
                        int y = overworld.getChunk(x >> 4, z >> 4).getHeight(
                                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
                        teleportWithFollowers(p, overworld, new Vec3(x + 0.5, Math.max(y, overworld.getSeaLevel() + 1), z + 0.5), frame.yaw(false));
                    } else {
                        ServerLevel dest = ctx.server().getLevel(de.jakob.lotm.dimension.forsaken_land.ForsakenLand.DIMENSION);
                        if (dest == null) continue;
                        Vec3 pos = de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt.arrival(dest);
                        if (pos == null) {
                            int y = dest.getChunk(0, 0).getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 8, 8) + 1;
                            pos = new Vec3(8.5, y, 8.5);
                        }
                        teleportWithFollowers(p, dest, pos, p.getYRot());
                    }
                }
            };
        });
        StoryActions.register("store_day", json -> {
            String name = StoryJson.requireString(json, "name");
            return ctx -> {
                ctx.progress().setVar(name, (int) (ctx.server().overworld().getDayTime() / 24000L));
                StoryManager.markDirty(ctx.progress());
            };
        });
        StoryActions.register("return", json -> {
            String id = StoryJson.requireString(json, "id");
            de.jakob.lotm.story.engine.StoryContext.Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    String saved = ctx.progress().getText("pos." + id + "." + p.getUUID());
                    if (saved == null) continue;
                    String[] a = saved.split(" ");
                    ServerLevel level = ctx.server().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(a[0])));
                    if (level == null) continue;
                    SasrirEncounter.grantPassage(p, level);
                    p.teleportTo(level, Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]),
                            Float.parseFloat(a[4]), p.getXRot());
                    p.fallDistance = 0;
                }
            };
        });
    }

    private static @Nullable Entity nearestTagged(ServerPlayer p, String tag, double radius) {
        Entity best = null;
        double bestD = radius * radius;
        for (Entity e : p.serverLevel().getEntities((Entity) null, p.getBoundingBox().inflate(radius), e -> e.getTags().contains(tag))) {
            double d = e.distanceToSqr(p);
            if (d <= bestD) { bestD = d; best = e; }
        }
        return best;
    }

    public static void registerConditions() {
        StoryConditions.register("forsaken_isle", json -> ctx -> de.jakob.lotm.dimension.forsaken_land.isle.ForsakenIsle.state() != null);
        StoryConditions.register("has_brewing_kit", json -> {
            int sequence = StoryJson.getInt(json, "sequence", -1);
            String pathway = StoryJson.getString(json, "pathway", "player");
            boolean needRecipe = StoryJson.getBool(json, "recipe", true);
            return ctx -> ctx.testPlayers(p -> {
                if (sequence > 0 && BeyonderData.isBeyonder(p) && BeyonderData.getSequence(p) <= sequence) return true;
                PotionRecipe r = recipe(pathwayFor(p, pathway), sequenceFor(p, sequence));
                if (r == null) return false;
                if (needRecipe) {
                    ItemStack item = recipeItem(r);
                    if (item == null || !holds(p, item)) return false;
                }
                for (ItemStack need : r.supplementaryIngredients()) if (!holds(p, need)) return false;
                return holdsMain(p, r);
            });
        });
        StoryConditions.register("sanity", json -> {
            float min = StoryJson.getFloat(json, "min", 0f), max = StoryJson.getFloat(json, "max", 1f);
            return ctx -> ctx.testPlayers(p -> {
                float s = p.getData(ModAttachments.SANITY_COMPONENT).getSanity();
                return s >= min && s <= max;
            });
        });
        StoryConditions.register("digestion", json -> {
            float min = StoryJson.getFloat(json, "min", 1f);
            return ctx -> ctx.testPlayers(p -> BeyonderData.getDigestionProgress(p) >= min);
        });
        StoryConditions.register("near_entity", json -> {
            String tag = StoryJson.requireString(json, "tag");
            double radius = StoryJson.getDouble(json, "radius", 16);
            return ctx -> ctx.testPlayers(p -> nearestTagged(p, tag, radius) != null);
        });
        StoryConditions.register("seen_by", json -> {
            String tag = StoryJson.requireString(json, "tag");
            double radius = StoryJson.getDouble(json, "radius", 10);
            double sneak = StoryJson.getDouble(json, "sneak_radius", 4);
            return ctx -> ctx.testPlayers(p -> {
                double r = p.isShiftKeyDown() ? sneak : radius;
                for (Entity e : p.serverLevel().getEntities((Entity) null, p.getBoundingBox().inflate(r), e -> e.getTags().contains(tag))) {
                    if (e.distanceTo(p) > r) continue;
                    Vec3 look = e.getViewVector(1f);
                    Vec3 to = p.getEyePosition().subtract(e.getEyePosition()).normalize();
                    if (e.distanceTo(p) < 2.0 || (look.dot(to) > 0.35 && e instanceof net.minecraft.world.entity.LivingEntity l && l.hasLineOfSight(p))) return true;
                }
                return false;
            });
        });
        StoryConditions.register("riding", json -> {
            String id = StoryJson.getString(json, "entity", null);
            return ctx -> ctx.testPlayers(p -> {
                Entity v = p.getVehicle();
                if (v == null) return false;
                if (id == null) return true;
                String key = BuiltInRegistries.ENTITY_TYPE.getKey(v.getType()).toString();
                return key.equals(id) || (id.equals("minecraft:boat") && key.endsWith("boat"));
            });
        });
        StoryConditions.register("built", json -> {
            String location = StoryJson.requireString(json, "location");
            de.jakob.lotm.story.data.StoryParseContext.refLocation(location);
            return ctx -> {
                de.jakob.lotm.story.engine.StoryLocations.get(ctx, location);
                return de.jakob.lotm.story.engine.StoryLocations.isBuilt(ctx.server(), ctx.story(), location);
            };
        });
        StoryConditions.register("days_since", json -> {
            String name = StoryJson.requireString(json, "name");
            int min = StoryJson.getInt(json, "min", 1);
            return ctx -> ctx.server().overworld().getDayTime() / 24000L - ctx.progress().getVar(name) >= min;
        });
        StoryConditions.register("is_night", json -> ctx -> {
            long t = ctx.server().overworld().getDayTime() % 24000L;
            return t >= 13000 && t <= 23000;
        });
    }
}
