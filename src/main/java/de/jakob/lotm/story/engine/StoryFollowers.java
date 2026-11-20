package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryFollowers {

    private static final double FAR = 28;
    private static final double LOST = 48;

    private StoryFollowers() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 7) return;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            for (LivingEntity f : SubordinateUtils.getLoadedSubordinates(player)) {
                SubordinateComponent c = f.getData(de.jakob.lotm.attachments.ModAttachments.SUBORDINATE_COMPONENT.get());
                if (c == null || !c.isFollowMode()) continue;
                boolean otherLevel = f.level() != player.level();
                double d = otherLevel ? Double.MAX_VALUE : f.distanceTo(player);
                if (d < FAR) continue;
                if (!otherLevel && d < LOST && f instanceof Mob mob && mob.getTarget() != null && mob.getTarget().isAlive()
                        && mob.getTarget().distanceTo(player) < LOST) continue;
                bringBack(f, player);
            }
        }
    }

    private static void bringBack(LivingEntity f, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 to = spotNear(level, player);
        if (f instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        f.teleportTo(level, to.x, to.y, to.z, java.util.Set.of(), f.getYRot(), f.getXRot());
        f.fallDistance = 0;
        level.sendParticles(ParticleTypes.CLOUD, to.x, to.y + 1, to.z, 10, 0.3, 0.5, 0.3, 0.02);
        level.playSound(null, to.x, to.y, to.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.NEUTRAL, 0.4f, 1.2f);
    }

    private static Vec3 spotNear(ServerLevel level, ServerPlayer player) {
        BlockPos base = player.blockPosition();
        float yaw = player.getYRot() * ((float) Math.PI / 180f);
        double bx = Math.sin(yaw) * 2.5, bz = -Math.cos(yaw) * 2.5;
        int[][] tries = {{(int) Math.round(bx), (int) Math.round(bz)}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {1, -2}, {-2, 1}};
        for (int[] t : tries) {
            for (int dy = 1; dy >= -2; dy--) {
                BlockPos p = base.offset(t[0], dy, t[1]);
                if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)
                        && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                        && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) {
                    return Vec3.atBottomCenterOf(p);
                }
            }
        }
        return player.position();
    }
}
