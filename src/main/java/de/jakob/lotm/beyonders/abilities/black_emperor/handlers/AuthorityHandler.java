package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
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

    private static boolean resolvingRedirect = false;

    public static void clearServerState() {
        DEFERRED.clear();
    }

    private AuthorityHandler() {
    }

    public static void deferNextHit(LivingEntity entity, int ticks) {
        DEFERRED.put(entity.getUUID(), new Window(now(entity) + ticks, 1));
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
        if (reflect(event.getEntity(), event.getSource(), event.getAmount())) {
            event.setAmount(0f);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        if (reflect(event.getEntity(), event.getSource(), event.getNewDamage())) {
            event.setNewDamage(0f);
        }
    }

    private static boolean reflect(LivingEntity victim, DamageSource source, float amount) {
        if (victim == null || source == null) return false;
        if (victim.level().isClientSide() || resolvingRedirect) return false;
        if (amount <= 0f) return false;

        Window window = active(DEFERRED, victim);
        if (window == null) return false;

        LivingEntity attacker = attackerOf(source);
        if (attacker == null || attacker == victim) return false;

        DEFERRED.remove(victim.getUUID());
        resolvingRedirect = true;
        try {
            attacker.invulnerableTime = 0;
            attacker.hurt(attacker.damageSources().magic(), amount);
        } finally {
            resolvingRedirect = false;
        }
        AuthoritySupport.negationBurst(attacker);
        AuthoritySupport.bar(attacker, "lotm.black_emperor.authority_handler.cause_and_effect_reverse_your");
        return true;
    }

    private static LivingEntity attackerOf(DamageSource source) {
        if (source.getEntity() instanceof LivingEntity attacker) return attacker;
        return source.getDirectEntity() instanceof Projectile projectile
                && projectile.getOwner() instanceof LivingEntity shooter ? shooter : null;
    }

    public static void clearRules(LivingEntity entity) {
        if (entity == null) return;
        UUID id = entity.getUUID();
        DEFERRED.remove(id);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        if (overworld == null) return;
        long now = overworld.getGameTime();
        purge(DEFERRED, now);
    }

    private static void purge(Map<UUID, Window> map, long now) {
        if (map.isEmpty()) return;
        map.entrySet().removeIf(entry -> now >= entry.getValue().until() || entry.getValue().stacks() <= 0);
    }
}
