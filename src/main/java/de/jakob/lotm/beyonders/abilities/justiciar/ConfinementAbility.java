package de.jakob.lotm.beyonders.abilities.justiciar;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.TheCorroderAbility;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ConfinementAbility extends Ability {

    public static final List<ConfinementZone> ACTIVE_ZONES = new CopyOnWriteArrayList<>();

    public ConfinementAbility(String id) {
        super(id, 30f, "confinement");
        interactionRadius = 15;
        hasOptimalDistance = false;
        postsUsedAbilityEventManually = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("justiciar", 6));
    }

    @Override
    protected float getSpiritualityCost() {
        return 600;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        ServerLevel serverLevel = (ServerLevel) level;

        ACTIVE_ZONES.stream()
                .filter(z -> z.ownerId.equals(entity.getUUID()))
                .findFirst()
                .ifPresent(existing -> removeZone(existing, serverLevel));

        int radius   = 6;
        int duration = (int) (1200 * multiplier(entity));
        Vec3 center  = AbilityUtil.getTargetLocation(entity, 12, 2f);

        List<BlockPos> placed = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dy) != radius && Math.abs(dz) != radius) continue;
                    BlockPos pos = BlockPos.containing(center.x + dx, center.y + dy, center.z + dz);
                    if (!serverLevel.getBlockState(pos).isAir()) continue;
                    serverLevel.setBlock(pos, Blocks.BARRIER.defaultBlockState(), 3);
                    placed.add(pos);
                }
            }
        }

        ConfinementZone zone = new ConfinementZone(entity.getUUID(), center, radius, serverLevel, placed);
        ACTIVE_ZONES.add(zone);

        FxHandler.play(serverLevel, "confinement_rise", center, radius / 6.0);

        Location centerLoc = new Location(center, serverLevel);

        ServerScheduler.scheduleForDuration(20, 40, duration, () -> {
                    if (!zone.isActive()) return;
                    FxHandler.play(serverLevel, "confinement_hold", center, radius / 6.0);
                }, () -> removeZone(zone, serverLevel), serverLevel,
                () -> AbilityUtil.getTimeInArea(entity, centerLoc));

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, center, entity, this, interactionFlags, radius, 20 * 2));
    }

    private static void removeZone(ConfinementZone zone, ServerLevel level) {
        for (BlockPos pos : zone.barriers) {
            if (level.getBlockState(pos).is(Blocks.BARRIER)) {
                level.removeBlock(pos, false);
            }
        }
        if (zone.isActive()) FxHandler.play(level, "confinement_break", zone.center, zone.radius / 6.0);
        zone.deactivate();
        ACTIVE_ZONES.remove(zone);
    }

    @SubscribeEvent
    public static void onEntityTeleport(EntityTeleportEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        if (entity.level().isClientSide) return;
        if (!(entity.level() instanceof ServerLevel serverLevel)) return;

        Vec3 destination = new Vec3(event.getTargetX(), event.getTargetY(), event.getTargetZ());

        for (ConfinementZone zone : ACTIVE_ZONES) {
            if (!zone.level.equals(serverLevel) || !zone.isActive()) continue;
            boolean insideNow  = entity.position().distanceTo(zone.center) <= zone.radius + 1.0;
            boolean outsideDest = destination.distanceTo(zone.center) > zone.radius;
            if (insideNow && outsideDest) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onCasterDeath(LivingDeathEvent event) {
        UUID id = event.getEntity().getUUID();
        if (!(event.getEntity().level() instanceof ServerLevel serverLevel)) return;

        ACTIVE_ZONES.stream()
                .filter(z -> z.ownerId.equals(id))
                .findFirst()
                .ifPresent(z -> removeZone(z, serverLevel));
    }

    @SubscribeEvent
    public static void onCasterLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        if (!(event.getEntity().level() instanceof ServerLevel serverLevel)) return;

        ACTIVE_ZONES.stream()
                .filter(z -> z.ownerId.equals(id))
                .findFirst()
                .ifPresent(z -> removeZone(z, serverLevel));
    }
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ConfinementZone zone : ACTIVE_ZONES) {
            if (!zone.isActive() || zone.barriers.isEmpty()) continue;
            TheCorroderAbility.corrodeBlocks(zone.level, zone.barriers);
            // Once the wall is fully eaten the zone ends and its teleport block lifts
            if (zone.barriers.isEmpty()) removeZone(zone, zone.level);
        }
    }

    public static class ConfinementZone {
        public final UUID ownerId;
        public final Vec3 center;
        public final double radius;
        public final ServerLevel level;
        public final List<BlockPos> barriers;
        private boolean active = true;

        public ConfinementZone(UUID ownerId, Vec3 center, double radius, ServerLevel level, List<BlockPos> barriers) {
            this.ownerId  = ownerId;
            this.center   = center;
            this.radius   = radius;
            this.level    = level;
            this.barriers = barriers;
        }

        public boolean isActive() { return active; }
        public void deactivate()  { active = false; }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 12);
    }
}