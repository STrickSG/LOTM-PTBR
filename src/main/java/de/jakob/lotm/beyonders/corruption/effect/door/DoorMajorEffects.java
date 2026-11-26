
package de.jakob.lotm.beyonders.corruption.effect.door;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.dimension.ModDimensions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class DoorMajorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "door_disrupt";
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final float CHANCE_PER_TICK = 0.0062f;

    private static final List<ResourceKey<Level>> DESTINATIONS = List.of(
            ModDimensions.SPIRIT_WORLD_DIMENSION_KEY,
            ModDimensions.ABYSS_DIMENSION_KEY,
            ModDimensions.MIRROR_WORLD_DIMENSION_KEY,
            ModDimensions.UNDERWORLD_DIMENSION,
            Level.NETHER,
            Level.END
    );

    @Override
    public String getPathway() {
        return "door";
    }
    @Override
    public CorruptionTier minimumTier() {
        return CorruptionTier.MAJOR;
    }
    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
    }
    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (DoorTeleportLock.isLocked(player)) return;
        if (TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, CHANCE_PER_TICK)) disrupt(player);
    }
    private static void disrupt(ServerPlayer player) {
        ServerLevel from = player.serverLevel();
        List<ServerLevel> destinations = new ArrayList<>();
        for (ResourceKey<Level> key : DESTINATIONS) {
            ServerLevel level = player.server.getLevel(key);
            if (level != null && level != from) destinations.add(level);
        }
        if (destinations.isEmpty()) return;
        double radius = 3 + player.getRandom().nextDouble() * 2;
        List<Entity> targets = new ArrayList<>(from.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), e -> e != player && e.isAlive() && e.distanceToSqr(player) <= radius * radius));
        targets.add(player);
        DoorTeleportLock.lock(player, (5 + player.getRandom().nextInt(6)) * 20);
        for (Entity entity : targets) {
            if (entity instanceof ServerPlayer sp && sp.isSpectator()) continue;
            ServerLevel destination = destinations.get(player.getRandom().nextInt(destinations.size()));
            if (!entity.canChangeDimensions(from, destination)) continue;
            Vec3 spot = DoorSpace.safeSpot(destination, entity);
            entity.changeDimension(new DimensionTransition(destination, spot, Vec3.ZERO, entity.getYRot(), entity.getXRot(), DimensionTransition.DO_NOTHING));
        }
    }
    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        DoorTeleportLock.clear(player.getUUID());
    }
}
