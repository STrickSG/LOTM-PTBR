package de.jakob.lotm.story.engine;

import de.jakob.lotm.story.action.StoryAction;
import de.jakob.lotm.story.data.StoryDefinition;
import de.jakob.lotm.story.objective.StoryEvent;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class StoryBarriers {

    private static final Map<String, Long> cooldowns = new HashMap<>();

    private StoryBarriers() {}

    static void tick(MinecraftServer server, StoryDefinition story) {
        StorySavedData data = StorySavedData.get(server);
        Map<String, List<ServerPlayer>> groups = new HashMap<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.tickCount < StoryManager.JOIN_GRACE_TICKS) continue;
            GameType mode = p.gameMode.getGameModeForPlayer();
            if (mode == GameType.CREATIVE || mode == GameType.SPECTATOR) continue;
            groups.computeIfAbsent(StoryManager.groupKey(story, p), k -> new ArrayList<>()).add(p);
        }
        long now = server.overworld().getGameTime();
        for (var group : groups.entrySet()) {
            StoryProgress progress = data.find(story.id().toString(), group.getKey());
            if (progress == null || !progress.started()) continue;
            StoryContext ctx = new StoryContext(server, story, progress, null, null);
            for (StoryDefinition.Barrier barrier : story.barriers().values()) {
                if (!barrier.activeWhen().test(ctx)) continue;
                GlobalPos center = StoryLocations.get(ctx, barrier.location());
                if (center == null) continue;
                for (ServerPlayer player : group.getValue()) {
                    if (!player.level().dimension().equals(center.dimension())) continue;
                    if (!Double.isNaN(barrier.floorDy()) && player.getY() < center.pos().getY() + barrier.floorDy()) {
                        catchFall(ctx, player, barrier, center);
                        continue;
                    }
                    double cx = center.pos().getX() + 0.5, cz = center.pos().getZ() + 0.5;
                    double dx = player.getX() - cx, dz = player.getZ() - cz;
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (barrier.keepOut()) {
                        if (dist >= barrier.radius()) continue;
                        pushOut(ctx, player, barrier, dx, dz, dist);
                    } else {
                        if (dist <= barrier.radius()) continue;
                        pullBack(player, cx, cz, dx, dz, dist, barrier.radius());
                    }
                    String key = player.getUUID() + "|" + barrier.id();
                    Long ready = cooldowns.get(key);
                    if (ready != null && now < ready) continue;
                    cooldowns.put(key, now + barrier.cooldownTicks());
                    onHit(ctx.withPlayer(player), barrier, player);
                }
            }
        }
    }

    private static void pullBack(ServerPlayer player, double cx, double cz, double dx, double dz, double dist, double radius) {
        if (dist > radius + 6) {
            double tx = cx + dx / dist * (radius - 3), tz = cz + dz / dist * (radius - 3);
            ServerLevel level = player.serverLevel();
            int ty = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(tx), (int) Math.floor(tz));
            player.teleportTo(level, tx, ty, tz, player.getYRot(), player.getXRot());
        } else {
            player.setDeltaMovement(-dx / dist * 0.9, 0.3, -dz / dist * 0.9);
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false));
    }

    private static void catchFall(StoryContext ctx, ServerPlayer player, StoryDefinition.Barrier barrier, GlobalPos center) {
        GlobalPos to = barrier.exit() != null ? StoryLocations.get(ctx, barrier.exit()) : null;
        if (to == null || !to.dimension().equals(center.dimension())) to = center;
        player.teleportTo(player.serverLevel(), to.pos().getX() + 0.5, to.pos().getY() + 0.1, to.pos().getZ() + 0.5,
                player.getYRot(), player.getXRot());
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.fallDistance = 0;
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false));
        onHit(ctx.withPlayer(player), barrier, player);
    }

    private static void pushOut(StoryContext ctx, ServerPlayer player, StoryDefinition.Barrier barrier, double dx, double dz, double dist) {
        if (dist < barrier.radius() - 2.5 && barrier.exit() != null) {
            GlobalPos exit = StoryLocations.get(ctx, barrier.exit());
            if (exit != null && exit.dimension().equals(player.level().dimension())) {
                player.teleportTo(player.serverLevel(), exit.pos().getX() + 0.5, exit.pos().getY(), exit.pos().getZ() + 0.5,
                        player.getYRot(), player.getXRot());
                return;
            }
        }
        double nx = dist < 0.01 ? 1 : dx / dist, nz = dist < 0.01 ? 0 : dz / dist;
        player.setDeltaMovement(nx * 0.7, 0.2, nz * 0.7);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, false));
    }

    private static void onHit(StoryContext ctx, StoryDefinition.Barrier barrier, ServerPlayer player) {
        if (barrier.sound() != null) {
            player.playNotifySound(SoundEvent.createVariableRangeEvent(barrier.sound()), SoundSource.AMBIENT, 1.0f, 0.7f);
        }
        String var = "barrier." + barrier.id();
        ctx.progress().setVar(var, ctx.progress().getVar(var) + 1);
        StoryManager.markDirty(ctx.progress());
        StoryAction.runAll(barrier.onHit(), ctx);
        StoryManager.processEvent(ctx, new StoryEvent.Trigger(player, "barrier:" + barrier.id(), 1));
    }

    static void clear() {
        cooldowns.clear();
    }
}
