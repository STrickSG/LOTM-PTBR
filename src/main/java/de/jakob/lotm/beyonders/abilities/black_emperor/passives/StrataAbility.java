package de.jakob.lotm.beyonders.abilities.black_emperor.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncPressureTowardPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.*;

public class StrataAbility extends PassiveAbility {
    private static final String STACKS_TAG = "PRESSURE_STACKS";

    private static final HashMap<LivingEntity, List<String>> PRESSURED_TOWARD = new HashMap<>();
    private static final HashMap<UUID, Integer> ticks = EntityCleanup.track(new HashMap<>());

    private static final ResourceLocation PRESSURE_SPEED_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "frenzied_pressure_speed");
    private static final ResourceLocation PRESSURE_DAMAGE_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "frenzied_pressure_damage");

    public static void clearServerState() {
        PRESSURED_TOWARD.clear();
        ticks.clear();
    }

    public StrataAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 3);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel)) return;
        int stacks = getStacks(entity);
        int max = maxStacks(entity);
        if(stacks < 0) setStacks(entity, 0);
        if(stacks >= max) setStacks(entity, max);
        int tick = ticks.getOrDefault(entity.getUUID(), 0);
        ticks.put(entity.getUUID(), tick + 5);
        int gain_tick = 60;
        if(entity.getPersistentData().getBoolean("FRENZY_GIANT")) gain_tick = 40;
        List<LivingEntity> entities = (tick < gain_tick && tick < 120) ? List.of() : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), 10).stream().filter(e -> e instanceof ServerPlayer || e instanceof BeyonderNPCEntity).toList();
        if(tick >= gain_tick) {
            if(stacks >= max) ticks.put(entity.getUUID(), 0);
            else if(!entities.isEmpty()) {
                addStack(entity);
                ticks.put(entity.getUUID(), 0);
            }

        }

        if(tick >= 120 && entities.isEmpty()) {
            removeStack(entity);
            ticks.put(entity.getUUID(), 0);
        }

        if(AuthoritySupport.atCrown(entity) && stacks > 0 && serverLevel.getGameTime() % 60 == 0) {
            press(entity, serverLevel, stacks);
        }

        if(entity instanceof ServerPlayer emperor && serverLevel.getGameTime() % 20 == 0) {
            syncHud(emperor);
        }
    }

    private static int maxStacks(LivingEntity entity) {
        return AuthoritySupport.atCrown(entity) ? 300 : 150;
    }

    private static void press(LivingEntity owner, ServerLevel level, int stacks) {
        int steps = Math.min(5, stacks / 25);
        if(steps <= 0) return;
        int sequence = BeyonderData.getSequence(owner);
        double span = sequence <= 2 ? 20.0 : 15.0;
        for(LivingEntity target : AbilityUtil.getNearbyEntities(owner, level, owner.position(), span)) {
            if(!BeyonderData.isBeyonder(target) || AllyUtil.areAllies(owner, target) || !AbilityUtil.mayTarget(owner, target)) continue;
            apply(target, Attributes.MOVEMENT_SPEED, PRESSURE_SPEED_ID, -0.10 * steps);
            apply(target, Attributes.ATTACK_DAMAGE, PRESSURE_DAMAGE_ID, -0.05 * steps);
            if(sequence <= 1 && target instanceof ServerPlayer pressed && BeyonderData.isBeyonder(pressed)) {
                BeyonderData.reduceSpirituality(pressed, BeyonderData.getMaxSpirituality(pressed) * 0.01f);
            }
            target.getPersistentData().putLong("FRENZIED_PRESSED_UNTIL", level.getGameTime() + 100);
            FxHandler.playAtFeet(level, "strata_press", target);
            ServerScheduler.scheduleDelayed(100, () -> {
                if(target.getPersistentData().getLong("FRENZIED_PRESSED_UNTIL") > target.level().getGameTime()) return;
                clear(target, Attributes.MOVEMENT_SPEED, PRESSURE_SPEED_ID);
                clear(target, Attributes.ATTACK_DAMAGE, PRESSURE_DAMAGE_ID);
                target.getPersistentData().remove("FRENZIED_PRESSED_UNTIL");
            }, level);
        }
    }

    private static void apply(LivingEntity target, Holder<Attribute> attribute, ResourceLocation id, double amount) {
        AttributeInstance instance = target.getAttribute(attribute);
        if(instance == null) return;
        AttributeModifier existing = instance.getModifier(id);
        if(existing != null && existing.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL && Math.abs(existing.amount() - amount) < 1.0E-4) return;
        instance.removeModifier(id);
        instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void clear(LivingEntity target, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = target.getAttribute(attribute);
        if(instance != null) instance.removeModifier(id);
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

    private static void syncHud(ServerPlayer emperor) {
        List<Integer> ids = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        String self = emperor.getUUID().toString();
        for(Map.Entry<LivingEntity, List<String>> entry : PRESSURED_TOWARD.entrySet()) {
            LivingEntity target = entry.getKey();
            if(!target.isAlive() || target.level() != emperor.level() || !entry.getValue().getFirst().equals(self)) continue;
            int stacks = Integer.parseInt(entry.getValue().getLast());
            if(stacks <= 0) continue;
            ids.add(target.getId());
            counts.add(stacks);
        }
        int[] idArray = new int[ids.size()];
        int[] countArray = new int[ids.size()];
        for(int i = 0; i < ids.size(); i++) {
            idArray[i] = ids.get(i);
            countArray[i] = counts.get(i);
        }
        CompoundTag data = new CompoundTag();
        data.putIntArray("ids", idArray);
        data.putIntArray("stacks", countArray);
        PacketHandler.sendToPlayer(emperor, new SyncPressureTowardPacket(data));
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
        PRESSURED_TOWARD.keySet().removeIf(pressured -> pressured.isRemoved());
        PRESSURED_TOWARD.put(entity, new ArrayList<>(List.of(towards.toString(), String.valueOf(stacks))));
    }

    public static void clearPressured(LivingEntity entity) {
        PRESSURED_TOWARD.remove(entity);
    }

    public static void addStacksToward(LivingEntity entity, UUID target, int stacks) {
        setPressuredToward(entity, target, getPressuredTowardStacks(entity, target)+stacks);
    }
}
