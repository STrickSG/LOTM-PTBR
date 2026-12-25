package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class SunCombat {

    private SunCombat() {}

    public enum State { HOLY_OATH, PURIFICATION_HALO, SOLAR_OATH, PRAISE_THE_SUN, SOLAR_ENVOY, SUN, HOLINESS_AUTHORITY, SUN_EMBODIMENT }

    public static final double SOLAR_OATH_RADIUS = 20;
    public static final double HOLINESS_RADIUS = 100;

    private static final Map<UUID, EnumSet<State>> STATES = new HashMap<>();
    private static final Map<UUID, LivingEntity> AURA_HOLDERS = new HashMap<>();

    public record Modifier(String key, long until, float factor, Condition condition) {}

    @FunctionalInterface
    public interface Condition {
        boolean test(LivingEntity attacker, LivingEntity victim, DamageSource source);
    }

    private static final Map<UUID, Map<String, Modifier>> OUTGOING = new HashMap<>();
    private static final Map<UUID, Map<String, Modifier>> INCOMING = new HashMap<>();

    public static void set(LivingEntity entity, State state, boolean on) {
        EnumSet<State> set = STATES.computeIfAbsent(entity.getUUID(), k -> EnumSet.noneOf(State.class));
        if (on) set.add(state); else set.remove(state);
        if (set.contains(State.SOLAR_OATH) || set.contains(State.HOLINESS_AUTHORITY)) AURA_HOLDERS.put(entity.getUUID(), entity);
        else AURA_HOLDERS.remove(entity.getUUID());
        if (set.isEmpty()) STATES.remove(entity.getUUID());
    }

    public static boolean has(LivingEntity entity, State state) {
        EnumSet<State> set = STATES.get(entity.getUUID());
        return set != null && set.contains(state);
    }

    public static void addOutgoing(LivingEntity entity, String key, int ticks, float multiplier, Condition condition) {
        OUTGOING.computeIfAbsent(entity.getUUID(), k -> new HashMap<>())
                .put(key, new Modifier(key, entity.level().getGameTime() + ticks, multiplier, condition));
    }

    public static void addIncoming(LivingEntity entity, String key, int ticks, float factor, Condition condition) {
        INCOMING.computeIfAbsent(entity.getUUID(), k -> new HashMap<>())
                .put(key, new Modifier(key, entity.level().getGameTime() + ticks, factor, condition));
    }

    public static void removeOutgoing(LivingEntity entity, String key) {
        Map<String, Modifier> map = OUTGOING.get(entity.getUUID());
        if (map != null) map.remove(key);
    }

    public static boolean hasOutgoing(LivingEntity entity, String key) {
        Map<String, Modifier> map = OUTGOING.get(entity.getUUID());
        return map != null && map.containsKey(key) && map.get(key).until >= entity.level().getGameTime();
    }

    private static boolean isSun(LivingEntity entity) {
        return BeyonderData.isBeyonder(entity) && "sun".equals(BeyonderData.getPathway(entity));
    }

    private static boolean isLightseeker(LivingEntity entity) {
        return isSun(entity) && BeyonderData.getSequence(entity) <= 2;
    }

    private static int holinessTier(LivingEntity entity) {
        if (has(entity, State.HOLINESS_AUTHORITY)) return 2;
        int best = 0;
        for (LivingEntity holder : AURA_HOLDERS.values()) {
            if (holder == entity || !has(holder, State.HOLINESS_AUTHORITY) || holder.level() != entity.level()) continue;
            if (holder.distanceToSqr(entity) > HOLINESS_RADIUS * HOLINESS_RADIUS || !AllyUtil.areAllies(holder, entity)) continue;
            best = Math.max(best, isSun(entity) ? 2 : 1);
        }
        return best;
    }

    private static boolean inAlliedSolarOath(LivingEntity entity) {
        for (LivingEntity holder : AURA_HOLDERS.values()) {
            if (holder == entity || !has(holder, State.SOLAR_OATH) || holder.level() != entity.level()) continue;
            if (holder.distanceToSqr(entity) <= SOLAR_OATH_RADIUS * SOLAR_OATH_RADIUS && AllyUtil.areAllies(holder, entity)) return true;
        }
        return false;
    }

    public static float maxBuff(int sequence) {
        if (sequence <= 0) return 4.0f;
        if (sequence <= 2) return 3.4f;
        if (sequence <= 4) return 2.8f;
        if (sequence <= 6) return 2.6f;
        if (sequence <= 7) return 1.3f;
        return 1.0f;
    }

    public static float outgoingMultiplier(LivingEntity attacker, LivingEntity victim, DamageSource source) {
        float tier = 1f;
        if (has(attacker, State.HOLY_OATH) || has(attacker, State.PURIFICATION_HALO)) tier = Math.max(tier, 1.3f);
        if (has(attacker, State.SOLAR_OATH)) tier = Math.max(tier, 1.4f);
        else if (inAlliedSolarOath(attacker)) tier = Math.max(tier, 1.3f);
        if (has(attacker, State.PRAISE_THE_SUN)) tier = Math.max(tier, 1.7f);
        int holiness = holinessTier(attacker);
        if (holiness == 2) tier = Math.max(tier, 2f);
        else if (holiness == 1) tier = Math.max(tier, 1.5f);

        float mult = tier;
        if (source.is(ModDamageTypes.HOLY) && SunPurity.isEvil(victim) && !AllyUtil.areAllies(attacker, victim)) mult *= 2f;

        if (isLightseeker(attacker)) {
            int violations = de.jakob.lotm.beyonders.abilities.sun.justice.JusticeEnforcement.violations(attacker.getUUID(), victim.getUUID());
            if (violations > 0 && de.jakob.lotm.beyonders.abilities.sun.justice.JusticeEnforcement.justiceActive(attacker.getUUID(), attacker.level().getGameTime())) {
                mult *= Math.min(5, 2 + violations);
            }
        }

        Map<String, Modifier> mods = OUTGOING.get(attacker.getUUID());
        if (mods != null) {
            long now = attacker.level().getGameTime();
            for (Modifier m : mods.values()) {
                if (m.until >= now && m.condition.test(attacker, victim, source)) mult *= m.factor;
            }
        }
        return mult;
    }

    public static float damageReduction(LivingEntity victim, LivingEntity attacker) {
        boolean evil = attacker != null && SunPurity.isEvil(attacker) && !AllyUtil.areAllies(attacker, victim);
        boolean praise = has(victim, State.PRAISE_THE_SUN);
        float r = 0f;
        if (praise) r = 0.3f;
        // corrupting decay (death, abyss, ...) is covered by "evil"; Twilight Giant decay is the dusk of a natural
        // cycle, not corruption, so the Sun gets no extra resistance against it
        if (evil && isLightseeker(victim)) r = Math.max(r, praise ? 0.5f : 0.3f);
        if (has(victim, State.SOLAR_ENVOY)) r = Math.max(r, praise ? 0.5f : 0.3f);
        if (has(victim, State.SUN)) r = Math.max(r, praise ? 0.6f : 0.5f);
        int holiness = holinessTier(victim);
        if (holiness == 2) r = Math.max(r, evil ? 0.7f : 0.5f);
        else if (holiness == 1) r = Math.max(r, 0.4f);
        if (has(victim, State.SUN_EMBODIMENT)) r = Math.max(r, holiness > 0 ? (evil ? 0.85f : 0.8f) : 0.6f);
        return r;
    }

    public static void burnEquipment(LivingEntity e, int durability) {
        if (durability <= 0) return;
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            net.minecraft.world.item.ItemStack stack = e.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.isDamageableItem()) stack.hurtAndBreak(durability, e, slot);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel)) return;
        LivingEntity victim = event.getEntity();
        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity l ? l : null;

        float amount = event.getAmount();
        if (attacker != null && attacker != victim) amount *= outgoingMultiplier(attacker, victim, event.getSource());
        amount *= 1f - damageReduction(victim, attacker);

        Map<String, Modifier> mods = INCOMING.get(victim.getUUID());
        if (mods != null) {
            long now = victim.level().getGameTime();
            for (Modifier m : mods.values()) {
                if (m.until >= now && m.condition.test(attacker, victim, event.getSource())) amount *= m.factor;
            }
        }
        event.setAmount(amount);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        UUID id = event.getEntity().getUUID();
        OUTGOING.remove(id);
        INCOMING.remove(id);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 100 != 0) return;
        long now = event.getServer().overworld().getGameTime();
        OUTGOING.values().forEach(m -> m.values().removeIf(mod -> mod.until < now));
        OUTGOING.values().removeIf(Map::isEmpty);
        INCOMING.values().forEach(m -> m.values().removeIf(mod -> mod.until < now));
        INCOMING.values().removeIf(Map::isEmpty);
        AURA_HOLDERS.values().removeIf(LivingEntity::isRemoved);
    }
}
