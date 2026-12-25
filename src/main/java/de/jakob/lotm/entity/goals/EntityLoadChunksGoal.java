package de.jakob.lotm.entity.goals;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class EntityLoadChunksGoal extends Goal {

    private final Mob marionette;
    private static final int RADIUS = 1;
    private final Set<ChunkPos> currentlyForced = new HashSet<>();
    private static final Map<ResourceKey<Level>, Map<Long, Integer>> USERS = new HashMap<>();
    private ResourceKey<Level> dimension;
    private long center = Long.MIN_VALUE;

    public EntityLoadChunksGoal(Mob marionette) {
        this.marionette = marionette;
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return true;
    }

    @Override
    public void tick() {
        if (!(marionette.level() instanceof ServerLevel level)) return;

        ChunkPos center = new ChunkPos(marionette.blockPosition());
        if (center.toLong() == this.center && level.dimension() == dimension) return;

        release();
        this.center = center.toLong();
        dimension = level.dimension();
        Map<Long, Integer> users = USERS.computeIfAbsent(dimension, key -> new HashMap<>());

        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                ChunkPos pos = new ChunkPos(center.x + dx, center.z + dz);
                currentlyForced.add(pos);
                if (users.merge(pos.toLong(), 1, Integer::sum) == 1) {
                    level.setChunkForced(pos.x, pos.z, true);
                }
            }
        }
    }

    public void release() {
        center = Long.MIN_VALUE;
        if (dimension == null || marionette.getServer() == null) {
            currentlyForced.clear();
            return;
        }

        ServerLevel level = marionette.getServer().getLevel(dimension);
        Map<Long, Integer> users = USERS.get(dimension);
        for (ChunkPos pos : currentlyForced) {
            int left = users == null ? 0 : users.merge(pos.toLong(), -1, Integer::sum);
            if (left > 0) continue;
            if (users != null) users.remove(pos.toLong());
            if (level != null) level.setChunkForced(pos.x, pos.z, false);
        }
        currentlyForced.clear();
    }

    public static void release(Mob mob) {
        for (WrappedGoal goal : mob.goalSelector.getAvailableGoals()) {
            if (goal.getGoal() instanceof EntityLoadChunksGoal chunks) {
                chunks.release();
            }
        }
    }

    public static void reset() {
        USERS.clear();
    }

    @Override
    public void stop() {
        release();
    }
}
