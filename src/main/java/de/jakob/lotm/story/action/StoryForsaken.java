package de.jakob.lotm.story.action;

import de.jakob.lotm.story.condition.StoryConditions;
import de.jakob.lotm.story.data.StoryJson;
import de.jakob.lotm.story.data.StoryParseContext;
import de.jakob.lotm.story.engine.StoryContext.Target;
import de.jakob.lotm.story.engine.StoryLight;
import de.jakob.lotm.story.engine.StoryLocations;
import de.jakob.lotm.story.network.StoryNetwork;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class StoryForsaken {

    private StoryForsaken() {}

    static void register() {
        StoryActions.register("ember", json -> {
            int level = StoryJson.getInt(json, "level", 0);
            int add = StoryJson.getInt(json, "add", 0);
            boolean remove = StoryJson.getBool(json, "remove", false);
            Boolean flicker = json.has("flicker") ? StoryJson.getBool(json, "flicker", false) : null;
            Integer dim = json.has("dim") ? StoryJson.getInt(json, "dim", 0) : null;
            Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    if (flicker != null) StoryLight.setFlicker(p, flicker);
                    if (dim != null) StoryLight.setDim(p, dim);
                    ItemStack charm = StoryLight.charm(p);
                    if (remove) {
                        if (!charm.isEmpty()) {
                            de.jakob.lotm.story.engine.StoryItems.forget(p, st -> st.is(charm.getItem()), 1);
                            charm.shrink(charm.getCount());
                        }
                        StoryLight.setFlicker(p, false);
                        StoryLight.setDim(p, 0);
                        StoryLight.clear(p);
                        continue;
                    }
                    if (level <= 0 && add == 0) continue;
                    if (charm.isEmpty()) {
                        ItemStack made = StoryLight.makeCharm(Math.max(1, level > 0 ? level : add));
                        de.jakob.lotm.story.engine.StoryItems.give(p, made);
                    } else {
                        StoryLight.setLevel(charm, level > 0 ? level : StoryLight.level(charm) + add);
                        de.jakob.lotm.story.engine.StoryItems.updateRecord(p, charm);
                    }
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.4f);
                    p.serverLevel().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 24, 0.6, 0.8, 0.6, 0.02);
                }
            };
        });

        StoryActions.register("cutscene", json -> {
            boolean lock = StoryJson.getBool(json, "lock", true);
            int flags = (lock ? StoryNetwork.Cutscene.LOCK : 0)
                    | (StoryJson.getBool(json, "hide_hud", true) ? StoryNetwork.Cutscene.HIDE_HUD : 0)
                    | (StoryJson.getBool(json, "mute_music", true) ? StoryNetwork.Cutscene.MUTE : 0)
                    | (StoryJson.getBool(json, "third_person", false) ? StoryNetwork.Cutscene.THIRD_PERSON : 0)
                    | (StoryJson.getBool(json, "letterbox", true) ? StoryNetwork.Cutscene.LETTERBOX : 0)
                    | (StoryJson.getBool(json, "until_dialogue", false) ? StoryNetwork.Cutscene.UNTIL_DIALOGUE : 0);
            Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    p.connection.send(new StoryNetwork.Cutscene(flags, 0, 0, 0, 0));
                    if (lock) de.jakob.lotm.story.engine.StoryCutsceneGuard.hold(p);
                    else de.jakob.lotm.story.engine.StoryCutsceneGuard.release(p);
                }
            };
        });

        StoryActions.register("fade", json -> {
            boolean out = StoryJson.getBool(json, "out", true);
            float seconds = StoryJson.getFloat(json, "seconds", 1.5f);
            Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) p.connection.send(new StoryNetwork.Cutscene(
                        out ? StoryNetwork.Cutscene.FADE_OUT : StoryNetwork.Cutscene.FADE_IN, 0, 0, 0, seconds));
            };
        });

        StoryActions.register("camera", json -> {
            String location = StoryJson.getString(json, "look_at", null);
            if (location != null) StoryParseContext.refLocation(location);
            double dx = StoryJson.getDouble(json, "dx", 0), dy = StoryJson.getDouble(json, "dy", 1.6), dz = StoryJson.getDouble(json, "dz", 0);
            String tag = StoryJson.getString(json, "look_at_entity", null);
            Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    net.minecraft.world.phys.Vec3 at = null;
                    if (location != null) {
                        GlobalPos g = StoryLocations.get(ctx, location);
                        if (g != null && g.dimension().equals(p.level().dimension())) {
                            at = new net.minecraft.world.phys.Vec3(g.pos().getX() + 0.5 + dx, g.pos().getY() + dy, g.pos().getZ() + 0.5 + dz);
                        }
                    } else if (tag != null) {
                        net.minecraft.world.entity.Entity e = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class,
                                p.getBoundingBox().inflate(64), en -> en.getTags().contains(tag)).stream().findFirst().orElse(null);
                        if (e != null) at = e.getEyePosition();
                    }
                    p.connection.send(at == null ? new StoryNetwork.Cutscene(StoryNetwork.Cutscene.LOOK_CLEAR, 0, 0, 0, 0)
                            : new StoryNetwork.Cutscene(StoryNetwork.Cutscene.LOOK, at.x, at.y, at.z, 0));
                }
            };
        });

        StoryActions.register("open_door", json -> {
            String location = StoryJson.requireString(json, "location");
            StoryParseContext.refLocation(location);
            int radius = StoryJson.getInt(json, "radius", 3);
            boolean open = StoryJson.getBool(json, "open", true);
            return ctx -> {
                GlobalPos g = StoryLocations.get(ctx, location);
                if (g == null) return;
                net.minecraft.server.level.ServerLevel level = ctx.server().getLevel(g.dimension());
                if (level == null) return;
                boolean any = false;
                for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(g.pos().offset(-radius, -radius, -radius), g.pos().offset(radius, radius, radius))) {
                    net.minecraft.world.level.block.state.BlockState st = level.getBlockState(p);
                    if (st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock && st.getValue(net.minecraft.world.level.block.DoorBlock.OPEN) != open) {
                        level.setBlock(p, st.setValue(net.minecraft.world.level.block.DoorBlock.OPEN, open), 10);
                        any = true;
                    } else if (st.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock && st.getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN) != open) {
                        level.setBlock(p, st.setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, open), 10);
                        any = true;
                    }
                }
                if (any) level.playSound(null, g.pos(), open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1f, 0.9f);
            };
        });

        StoryActions.register("player_walk", json -> {
            boolean stop = StoryJson.getBool(json, "stop", false);
            String location = StoryJson.getString(json, "location", null);
            if (location != null) StoryParseContext.refLocation(location);
            double dx = StoryJson.getDouble(json, "dx", 0), dz = StoryJson.getDouble(json, "dz", 0);
            float speed = StoryJson.getFloat(json, "speed", 0.5f);
            Target t = StoryActions.target(json);
            return ctx -> {
                GlobalPos pos = stop || location == null ? null : StoryLocations.get(ctx, location);
                for (ServerPlayer p : ctx.targets(t)) {
                    if (pos == null) {
                        p.connection.send(new StoryNetwork.Cutscene(StoryNetwork.Cutscene.STOP, 0, 0, 0, 0));
                    } else if (pos.dimension().equals(p.level().dimension())) {
                        p.connection.send(new StoryNetwork.Cutscene(StoryNetwork.Cutscene.WALK,
                                pos.pos().getX() + 0.5 + dx, pos.pos().getY(), pos.pos().getZ() + 0.5 + dz, speed));
                    }
                }
            };
        });

        StoryActions.register("gather_companions", json -> {
            String tag = StoryJson.getString(json, "tag", null);
            Target t = StoryActions.target(json);
            return ctx -> {
                for (ServerPlayer p : ctx.targets(t)) {
                    int n = 0;
                    for (LivingEntity e : SubordinateUtils.getLoadedSubordinates(p)) {
                        if (tag != null && !e.getTags().contains(tag)) continue;
                        if (e.level() == p.level() && e.distanceTo(p) < 24) continue;
                        double a = n++ * 2.1;
                        e.teleportTo(p.serverLevel(), p.getX() + Math.cos(a) * 1.5, p.getY(), p.getZ() + Math.sin(a) * 1.5,
                                java.util.Set.of(), e.getYRot(), e.getXRot());
                    }
                }
            };
        });
    }

    public static void registerConditions() {
        StoryConditions.register("ember", json -> {
            int min = StoryJson.getInt(json, "min", 1);
            return ctx -> ctx.testPlayers(p -> StoryLight.level(p) >= min);
        });
    }
}
