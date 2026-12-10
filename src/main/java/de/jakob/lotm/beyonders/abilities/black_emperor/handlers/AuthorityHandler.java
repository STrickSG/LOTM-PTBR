package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import net.minecraft.network.chat.Component;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class AuthorityHandler {

    private record Window(long until, int stacks) {
        Window consume() {
            return new Window(until, Math.max(0, stacks - 1));
        }
    }

    private static final Map<UUID, Window> DEFERRED = new ConcurrentHashMap<>();
    private static final Map<UUID, Window> NULLIFIED = new ConcurrentHashMap<>();
    private static final Map<UUID, Window> SEVERED = new ConcurrentHashMap<>();
    private static final Map<UUID, Window> CORONATED = new ConcurrentHashMap<>();
    private static final Map<UUID, Window> ABOLISHED = new ConcurrentHashMap<>();

    private static boolean resolvingRedirect = false;

    private AuthorityHandler() {
    }

    public static void deferNextHit(LivingEntity entity, int ticks) {
        DEFERRED.put(entity.getUUID(), new Window(now(entity) + ticks, 1));
    }

    public static void nullifyAttacks(LivingEntity entity, int ticks) {
        NULLIFIED.put(entity.getUUID(), new Window(now(entity) + ticks, 1));
    }

    public static void severBenefits(LivingEntity entity, int ticks) {
        SEVERED.put(entity.getUUID(), new Window(now(entity) + ticks, 1));
    }

    public static void coronate(LivingEntity entity, int ticks) {
        CORONATED.put(entity.getUUID(), new Window(now(entity) + ticks, 1));
    }

    public static void abolishHits(LivingEntity entity, int hits, int ticks) {
        ABOLISHED.put(entity.getUUID(), new Window(now(entity) + ticks, hits));
    }

    private static long now(LivingEntity entity) {
        return entity.level().getGameTime();
    }

    private static Window active(Map<UUID, Window> map, LivingEntity entity) {
        Window window = map.get(entity.getUUID());
        if (window == null) return null;
        if (now(entity) >= window.until()) return null;
        return window;
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;

        Window abolished = active(ABOLISHED, victim);
        if (abolished != null && abolished.stacks() > 0) {
            event.setAmount(0f);
            ABOLISHED.put(victim.getUUID(), abolished.consume());
            AuthoritySupport.negationBurst(victim);
            AuthoritySupport.bar(victim, Component.translatableWithFallback("lotmcraft.msg.authority_handler.consequence_abolished", "Consequence abolished."));
            return;
        }

        Entity attackerEntity = event.getSource().getEntity();

        Window deferred = active(DEFERRED, victim);
        if (!resolvingRedirect && deferred != null
                && attackerEntity instanceof LivingEntity attacker && attacker != victim) {
            float amount = event.getAmount();
            event.setAmount(0f);
            DEFERRED.remove(victim.getUUID());
            if (amount > 0f) {
                resolvingRedirect = true;
                try {
                    attacker.hurt(attacker.damageSources().magic(), amount);
                } finally {
                    resolvingRedirect = false;
                }
                AuthoritySupport.negationBurst(attacker);
                AuthoritySupport.bar(attacker, Component.translatableWithFallback("lotmcraft.msg.authority_handler.cause_and_effect_reverse_your_own", "Cause and effect reverse. Your own blow returns."));
            }
            return;
        }

        if (attackerEntity instanceof LivingEntity attacker && active(NULLIFIED, attacker) != null) {
            event.setAmount(0f);
            AuthoritySupport.bar(attacker, Component.translatableWithFallback("lotmcraft.msg.authority_handler.your_attack_was_defined_as_nothing", "Your attack was defined as nothing."));
            return;
        }

        if (active(CORONATED, victim) != null) {
            event.setAmount(event.getAmount() * 1.35f);
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (active(CORONATED, entity) != null) {
            event.setAmount(0f);
        }
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (active(SEVERED, entity) == null) return;
        if (event.getEffectInstance().getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        event.getServer().overworld();
        long now = event.getServer().overworld().getGameTime();
        purge(DEFERRED, now);
        purge(NULLIFIED, now);
        purge(SEVERED, now);
        purge(CORONATED, now);
        purge(ABOLISHED, now);
    }

    private static void purge(Map<UUID, Window> map, long now) {
        if (map.isEmpty()) return;
        map.entrySet().removeIf(entry -> now >= entry.getValue().until() || entry.getValue().stacks() <= 0);
    }
}
