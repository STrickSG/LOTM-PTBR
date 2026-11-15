package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.*;

public class StrataAbility extends PassiveAbility {
    private static final String STACKS_TAG = "PRESSURE_STACKS";

    private static final HashMap<LivingEntity, List<String>> PRESSURED_TOWARD = new HashMap<>();
    private static final HashMap<UUID, Integer> ticks = new HashMap<>();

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
        if(stacks >= 100) setStacks(entity, 100);
        int tick = ticks.getOrDefault(entity.getUUID(), 0);
        ticks.put(entity.getUUID(), tick + 5);
        int gain_tick = 60;
        if(entity.getPersistentData().getBoolean("FRENZY_GIANT")) gain_tick = 40;
        if(tick >= gain_tick) {
            List<LivingEntity> entities = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 10).stream().filter(e -> e instanceof ServerPlayer || e instanceof BeyonderNPCEntity).toList();
            if(stacks >= 100) tick = 120;
            else if(!entities.isEmpty()) {
                addStack(entity);
                ticks.put(entity.getUUID(), 0);
            }

        }

        if(tick >= 120) {
            List<LivingEntity> entities = AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 10).stream().filter(e -> e instanceof ServerPlayer || e instanceof BeyonderNPCEntity).toList();
            if(entities.isEmpty()) {
                removeStack(entity);
                ticks.put(entity.getUUID(), 0);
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

    public static UUID getPressuredToward(LivingEntity entity) {
        if(!PRESSURED_TOWARD.containsKey(entity))return null;
        return UUID.fromString(PRESSURED_TOWARD.get(entity).getFirst());
    }

    public static int getPressuredTowardStacks(LivingEntity entity, UUID target) {
        if(String.valueOf(getPressuredToward(entity)).equals(target.toString())) return Integer.parseInt(PRESSURED_TOWARD.get(entity).getLast());
        else return 0;
    }

    public static void setPressuredToward(LivingEntity entity, UUID towards, int stacks) {
        if(getPressuredToward(entity) != towards) {
            clearPressured(entity);
        }
        PRESSURED_TOWARD.put(entity, new ArrayList<>(List.of(towards.toString(), String.valueOf(stacks))));
    }

    public static void clearPressured(LivingEntity entity) {
        PRESSURED_TOWARD.remove(entity);
    }

    public static void addStacksToward(LivingEntity entity, UUID target, int stacks) {
        setPressuredToward(entity, target, getPressuredTowardStacks(entity, target)+stacks);
    }
}
