package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;

public class StrataAbility extends PassiveAbility {
    private static final String STACKS_TAG = "PRESSURE_STACKS";
    private static int ticks = 0;

    public StrataAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 3);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel)) return;
        int stacks = getStacks(entity);
        if(stacks < 0) setStacks(entity, 0);
        ticks+=5;
        if(ticks >= 60) {
            List<LivingEntity> entities = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 10).stream().filter(e -> e instanceof ServerPlayer || e instanceof BeyonderNPCEntity).toList();
            if(!entities.isEmpty()) {
                addStack(entity);
                ticks = 0;
            }

        }

        if(ticks >= 120) {
            List<LivingEntity> entities = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 10).stream().filter(e -> e instanceof ServerPlayer || e instanceof BeyonderNPCEntity).toList();
            if(entities.isEmpty()) {
                removeStack(entity);
                ticks = 0;
            }
        }

    }
    public static int getStacks(LivingEntity entity) {
        return entity.getPersistentData().getInt(STACKS_TAG);
    }
    public static void setStacks(LivingEntity entity, int stacks) {
        entity.getPersistentData().putInt(STACKS_TAG, stacks);
    }
    private static void addStack(LivingEntity entity) {
        entity.getPersistentData().putInt(STACKS_TAG, getStacks(entity) + 1);
    }
    private static void removeStack(LivingEntity entity) {
        entity.getPersistentData().putInt(STACKS_TAG, getStacks(entity) - 1);
    }
}
