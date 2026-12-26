package de.jakob.lotm.beyonders.abilities.darkness.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.darkness.NightDomainAbility;
import de.jakob.lotm.beyonders.abilities.darkness.NightmareAbility;
import de.jakob.lotm.beyonders.abilities.darkness.handlers.NightmareWorld;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.ConcealedDomainEntity;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.DarknessPourEntity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public class NocturnalityAbility extends PassiveAbility {

    private static final List<Shroud> SHROUDS = new CopyOnWriteArrayList<>();

    public NocturnalityAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 9));
    }

    public static int darkness(LivingEntity entity) {
        if (ConcealedDomainEntity.ENTITIES_INSIDE_DOMAIN.contains(entity.getUUID())) return 2;
        if (shrouded(entity)) return 2;
        Level level = entity.level();
        if (BeyonderData.getSequence(entity) > 4) return level.isNight() ? 1 : 0;
        int light = level.getMaxLocalRawBrightness(entity.blockPosition());
        if (light <= 3) return 2;
        if (light <= 7) return 1;
        if (light >= 14) return -2;
        if (light >= 12) return -1;
        return 0;
    }

    public static Shroud shroud(ServerLevel level, Vec3 center, double radius, int ticks) {
        Shroud shroud = new Shroud(level.dimension(), center, radius, level.getGameTime() + ticks);
        SHROUDS.add(shroud);
        return shroud;
    }

    public static void lift(Shroud shroud) {
        SHROUDS.remove(shroud);
    }

    private static boolean shrouded(LivingEntity entity) {
        if (NightmareAbility.hasActiveNightmare(entity) || NightmareAbility.isAffectedByNightmare(entity)
                || NightmareAbility.isDreaming(entity) || NightmareWorld.inside(entity)) return true;
        if (NightDomainAbility.surging(entity) || ConcealmentAbility.shrouded(entity) || DarknessPourEntity.covers(entity)) return true;
        long now = entity.level().getGameTime();
        SHROUDS.removeIf(shroud -> shroud.until() <= now);
        for (Shroud shroud : SHROUDS) {
            if (shroud.dimension().equals(entity.level().dimension())
                    && shroud.center().distanceToSqr(entity.position()) <= shroud.radius() * shroud.radius()) return true;
        }
        return false;
    }

    public static boolean isNocturnal(LivingEntity entity) {
        return darkness(entity) > 0;
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (entity instanceof ServerPlayer player && player.tickCount % 15 == 0) {
            int sinceRest = player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
            player.getStats().setValue(player, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), Math.max(0, sinceRest - 10));
        }
    }

    public record Shroud(ResourceKey<Level> dimension, Vec3 center, double radius, long until) {}
}
