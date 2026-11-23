package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.entity.custom.ability_entities.TornadoEntity;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.StrongLightningEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class LightningStormAbility extends Ability {
    private static final int HURRICANES_NEEDED = 3;
    private static final double HURRICANE_RANGE = 80;
    private static final double CLOUD_HEIGHT = 22;
    private static final double CLOUD_SPREAD = 18;
    private static final int CAST_DELAY = 8;
    private static final List<Storm> storms = new CopyOnWriteArrayList<>();
    private static final Set<UUID> delayed = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> replaying = ConcurrentHashMap.newKeySet();

    public LightningStormAbility(String id) {
        super(id, 20, "explosion");
        optimalDistance = 12.0f;
        interactionRadius = 35;
        interactionCacheTicks = 20 * 17;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(15, 17, 19, 20));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(15000f, 7000f, 4000f, 3000f));

        baseDamage = 30f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 1500;
    }

    private static List<TornadoEntity> hurricanes(LivingEntity entity) {
        return entity.level().getEntitiesOfClass(TornadoEntity.class, entity.getBoundingBox().inflate(HURRICANE_RANGE), t -> t.isAlive() && entity.getUUID().equals(t.getCasterUUID()))
                .stream().sorted(Comparator.comparingDouble(entity::distanceToSqr)).limit(HURRICANES_NEEDED).toList();
    }

    @Override
    public boolean canUse(LivingEntity entity, boolean hasToHaveAbility, boolean doesConsumeSpirituality, boolean isCopied) {
        if (entity instanceof Player && !entity.level().isClientSide && hurricanes(entity).size() < HURRICANES_NEEDED) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.lightning_storm.no_hurricanes").withColor(0xFF4a23e8));
            return false;
        }
        return super.canUse(entity, hasToHaveAbility, doesConsumeSpirituality, isCopied);
    }

    private Vec3 ground(Level level, Vec3 loc) {
        for(int i = 0; i < 35; i++) {
            BlockState state = level.getBlockState(BlockPos.containing(loc.subtract(0, 1, 0)));
            if(state.getCollisionShape(level, BlockPos.containing(loc)).isEmpty())
                loc = loc.subtract(0, 1, 0);
        }
        return loc;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        ServerLevel serverLevel = (ServerLevel) level;
        serverLevel.setWeatherParameters(
                0,          // clearDuration (0 = start immediately)
                20 * 20,       // rainDuration (ticks → 2400 = 2 minutes)
                true,       // raining
                true        // thundering
        );

        double multiplier = multiplier(entity);
        double damage = baseDamage;

        List<Vec3> clouds = new ArrayList<>();
        List<TornadoEntity> hurricanes = hurricanes(entity);
        if (hurricanes.size() >= HURRICANES_NEEDED) {
            for (TornadoEntity hurricane : hurricanes) {
                Vec3 pos = hurricane.position();
                FxHandler.play(serverLevel, "spells_wind", pos.add(0, 2, 0), 3);
                serverLevel.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 4, pos.z, 120, 2.5, 6, 2.5, 0.25);
                serverLevel.playSound(null, hurricane.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.WEATHER, 4f, 0.4f);
                hurricane.discard();
                clouds.add(ground(level, pos.add(0, 6, 0)));
            }
        }
        else {
            Vec3 targetLoc = ground(level, AbilityUtil.getTargetLocation(entity, (int) (25* multiplier(entity)), 2, true));
            for (int i = 0; i < HURRICANES_NEEDED; i++) {
                clouds.add(ground(level, targetLoc.add(random.nextDouble(-20, 20), 6, random.nextDouble(-20, 20))));
            }
        }

        Vec3 center = clouds.stream().reduce(Vec3.ZERO, Vec3::add).scale(1.0 / clouds.size());
        double radius = clouds.stream().mapToDouble(c -> c.distanceTo(center)).max().orElse(0) + CLOUD_SPREAD + 8;
        int duration = (int) (20 * 8 * multiplier);
        storms.add(new Storm(serverLevel, center, radius, serverLevel.getGameTime() + duration, entity.getUUID()));

        for (Vec3 cloud : clouds) {
            PacketHandler.sendToNearbyPlayers(
                    new PlayPhotonBlockEffectPacket("torrential_downpour", BlockPos.containing(cloud.add(0, CLOUD_HEIGHT, 0)), 0, 0, 0, 1.2, null, -1, false, true, null),
                    serverLevel, cloud, 160
            );
        }

        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        ServerScheduler.scheduleForDuration(0, 4, duration, () -> {
            for (Vec3 cloud : clouds) {
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, cloud.x, cloud.y + CLOUD_HEIGHT, cloud.z, 14, CLOUD_SPREAD * 0.5, 1.2, CLOUD_SPREAD * 0.5, 0.01);
                serverLevel.sendParticles(ParticleTypes.CLOUD, cloud.x, cloud.y + CLOUD_HEIGHT, cloud.z, 10, CLOUD_SPREAD * 0.5, 1, CLOUD_SPREAD * 0.5, 0.01);
                for(int j = 0; j < random.nextInt(2, 7); j++) {
                    Vec3 loc = ground(level, cloud.add(random.nextDouble(-CLOUD_SPREAD, CLOUD_SPREAD), 6, random.nextDouble(-CLOUD_SPREAD, CLOUD_SPREAD)));
                    StrongLightningEntity lightning = new StrongLightningEntity(level, entity, loc, 65, 10, damage, griefing, 0, 200, 0x4a23e8);
                    level.addFreshEntity(lightning);
                }
            }
        }, serverLevel);
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        if (storms.isEmpty() || !(user.level() instanceof ServerLevel level)) return;
        UUID id = user.getUUID();
        if (replaying.contains(id)) return;
        long now = level.getGameTime();
        storms.removeIf(s -> s.level().getGameTime() > s.end());
        Storm storm = storms.stream().filter(s -> s.level() == level && !s.owner().equals(id) && s.center().distanceToSqr(user.position()) <= s.radius() * s.radius() && now <= s.end()).findFirst().orElse(null);
        if (storm == null) return;
        if (level.getEntity(storm.owner()) instanceof LivingEntity owner && AllyUtil.areAllies(owner, user)) return;
        event.setCanceled(true);
        if (!delayed.add(id)) return;
        Ability ability = event.getAbility();
        ServerScheduler.scheduleDelayed(CAST_DELAY, () -> {
            delayed.remove(id);
            if (!user.isAlive()) return;
            replaying.add(id);
            try {ability.useAbility(level, user);}
            finally {replaying.remove(id);}
        }, level);
    }

    private record Storm(ServerLevel level, Vec3 center, double radius, long end, UUID owner) {}

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 25);
    }
}
