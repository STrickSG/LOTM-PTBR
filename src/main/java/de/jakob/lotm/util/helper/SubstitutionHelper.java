package de.jakob.lotm.util.helper;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.goals.NPCAI;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class SubstitutionHelper {

    public static final int NPC_MAX_STOCK = 2;

    private static final Map<String, Map<UUID, Integer>> NPC_CREATED = new HashMap<>();

    private SubstitutionHelper() {}

    public static int npcBudget(int playerMax) {
        return Math.max(2, playerMax / 2);
    }

    public static int npcCreated(String abilityId, LivingEntity entity) {
        return NPC_CREATED.getOrDefault(abilityId, Map.of()).getOrDefault(entity.getUUID(), 0);
    }

    public static boolean mayPrepare(String abilityId, LivingEntity entity, int stock, int playerMax) {
        if (entity instanceof Player) return stock < playerMax;
        return stock < Math.min(playerMax, NPC_MAX_STOCK) && npcCreated(abilityId, entity) < npcBudget(playerMax);
    }

    public static void recordPrepared(String abilityId, LivingEntity entity) {
        if (entity instanceof Player) return;
        NPC_CREATED.computeIfAbsent(abilityId, k -> new HashMap<>()).merge(entity.getUUID(), 1, Integer::sum);
    }

    public static boolean npcShouldPrepare(String abilityId, LivingEntity entity, int stock, int playerMax) {
        return NPCAI.hasTarget(entity) && mayPrepare(abilityId, entity, stock, playerMax);
    }

    public static float npcPreparePriority(int stock) {
        return stock == 0 ? 3f : 1.2f;
    }

    private static final Set<UUID> BYPASSING = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> SEALED = new java.util.concurrent.ConcurrentHashMap<>();

    public static void bypass(LivingEntity target, Runnable hit) {
        BYPASSING.add(target.getUUID());
        try {
            hit.run();
        } finally {
            BYPASSING.remove(target.getUUID());
        }
    }

    public static void seal(LivingEntity entity, int ticks) {
        SEALED.merge(entity.getUUID(), entity.level().getGameTime() + ticks, Math::max);
    }

    public static boolean bypassed(LivingEntity entity) {
        if (BYPASSING.contains(entity.getUUID())) return true;
        Long until = SEALED.get(entity.getUUID());
        if (until == null) return false;
        if (until > entity.level().getGameTime()) return true;
        SEALED.remove(entity.getUUID());
        return false;
    }

    private static final Map<UUID, Long> LAST_SUBSTITUTION = new java.util.concurrent.ConcurrentHashMap<>();

    public static boolean substitutedWithin(LivingEntity entity, int ticks) {
        Long at = LAST_SUBSTITUTION.get(entity.getUUID());
        return at != null && entity.level().getGameTime() - at <= ticks;
    }

    public static void playSubstitution(ServerLevel level, LivingEntity entity, String fx, Vec3 oldPos, Vec3 newPos) {
        LAST_SUBSTITUTION.put(entity.getUUID(), level.getGameTime());
        double scale = FxHandler.bodyScale(entity);
        FxHandler.play(level, fx, oldPos, scale);
        FxHandler.play(level, fx + "_arrive", newPos, scale);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player) return;
        UUID uuid = event.getEntity().getUUID();
        NPC_CREATED.values().forEach(map -> map.remove(uuid));
        LAST_SUBSTITUTION.remove(uuid);
    }
}
