package de.jakob.lotm.beyonders.abilities.darkness.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.entity.custom.ability_entities.darkness_pathway.ConcealedDomainEntity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class NocturnalityAbility extends PassiveAbility {

    public NocturnalityAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("darkness", 9));
    }

    public static int darkness(LivingEntity entity) {
        if (ConcealedDomainEntity.ENTITIES_INSIDE_DOMAIN.contains(entity.getUUID())) return 2;
        Level level = entity.level();
        if (BeyonderData.getSequence(entity) > 4) return level.isNight() ? 1 : 0;
        int light = level.getMaxLocalRawBrightness(entity.blockPosition());
        if (light <= 3) return 2;
        if (light <= 7) return 1;
        if (light >= 14) return -2;
        if (light >= 12) return -1;
        return 0;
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
}
