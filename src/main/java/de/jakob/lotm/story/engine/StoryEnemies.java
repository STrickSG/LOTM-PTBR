package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.story.data.StoryQuest;
import de.jakob.lotm.story.objective.StoryObjective;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashSet;
import java.util.Set;

/**
 * Keeps what a quest needs defeated within reach: an enemy the open objectives ask for (a kill objective's tag, or a
 * quest's "leash" list) that wanders, flies or gets knocked far from the players is brought back a few steps away and
 * set on them again.
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryEnemies {

    private static final double FAR = 36;
    private static final double SEARCH = 192;

    private StoryEnemies() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 40 != 13) return;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            StoryContext ctx = StoryManager.contextFor(player);
            if (ctx == null) continue;
            Set<String> tags = wanted(ctx);
            if (tags.isEmpty()) continue;
            ServerLevel level = player.serverLevel();
            AABB box = player.getBoundingBox().inflate(SEARCH);
            for (Entity e : level.getEntities((Entity) null, box, en -> en instanceof LivingEntity l && l.isAlive() && hasAny(en, tags))) {
                if (nearestMember(ctx, e) < FAR) continue;
                bringBack((LivingEntity) e, player);
            }
        }
    }

    private static Set<String> wanted(StoryContext ctx) {
        Set<String> out = new HashSet<>();
        for (var entry : ctx.progress().active().entrySet()) {
            StoryQuest quest = ctx.story().quest(entry.getKey());
            if (quest == null) continue;
            out.addAll(quest.leash());
            QuestState state = entry.getValue();
            for (int i = 0; i < quest.objectives().size(); i++) {
                StoryObjective o = quest.objectives().get(i);
                String tag = o.killTag();
                if (tag != null && state.get(i) < o.count()) out.add(tag);
            }
        }
        return out;
    }

    private static boolean hasAny(Entity e, Set<String> tags) {
        for (String t : e.getTags()) if (tags.contains(t)) return true;
        return false;
    }

    private static double nearestMember(StoryContext ctx, Entity e) {
        double best = Double.MAX_VALUE;
        for (ServerPlayer m : ctx.members()) {
            if (m.level() == e.level() && m.isAlive()) best = Math.min(best, m.distanceTo(e));
        }
        return best;
    }

    private static void bringBack(LivingEntity e, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 to = spotNear(level, player);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 1, e.getZ(), 16, 0.4, 0.8, 0.4, 0.02);
        e.teleportTo(level, to.x, to.y, to.z, java.util.Set.of(), e.getYRot(), e.getXRot());
        e.fallDistance = 0;
        if (e instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(player);
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE, to.x, to.y + 1, to.z, 16, 0.4, 0.8, 0.4, 0.02);
    }

    /** Somewhere six to nine blocks from the player with room to stand, in front of them if possible. */
    private static Vec3 spotNear(ServerLevel level, ServerPlayer player) {
        double yaw = Math.toRadians(player.getYRot());
        for (int ring = 0; ring < 3; ring++) {
            double r = 6 + ring * 1.5;
            for (int k = 0; k < 8; k++) {
                double a = yaw + k * Math.PI / 4;
                int x = (int) Math.floor(player.getX() - Math.sin(a) * r), z = (int) Math.floor(player.getZ() + Math.cos(a) * r);
                for (int dy = 2; dy >= -3; dy--) {
                    BlockPos p = new BlockPos(x, player.getBlockY() + dy, z);
                    if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
                            && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                            && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) {
                        return Vec3.atBottomCenterOf(p);
                    }
                }
            }
        }
        return player.position();
    }
}
