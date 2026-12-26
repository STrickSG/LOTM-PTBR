package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncRagePacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class RageHandler {
    public static final int THRESHOLD = 100;
    public static final int MAX_THRESHOLDS = 6;
    public static final int MAX = THRESHOLD * MAX_THRESHOLDS;
    public static final int RAGING_BLOW_COST = 25;
    private static final String RAGE = "lotm_tyrant_rage";
    private static final String COMBAT = "lotm_tyrant_rage_combat";
    private static final float HEALTH_PER_THRESHOLD = 1.5f;
    private static final float POISON_FACTOR = 1.5f;
    private static final float LOW_SANITY = 0.5f;
    private static final float LOW_SANITY_FACTOR = 1.5f;
    private static final int CALM_TICKS = 200;
    private static final int DECAY = 2;
    private static final Set<UUID> ENRAGED = ConcurrentHashMap.newKeySet();
    private static final int BURST_WINDOW = 200;
    private static final float BURST_HEALTH = 0.2f;
    private static final Map<UUID, Deque<Hit>> HITS = new ConcurrentHashMap<>();

    public static int clientRage;

    private RageHandler() {
    }

    public static boolean hasRage(LivingEntity entity) {
        return entity != null && BeyonderData.isBeyonder(entity)
                && "tyrant".equals(BeyonderData.getPathway(entity))
                && BeyonderData.getSequence(entity) <= 8;
    }

    public static int thresholds(int sequence) {
        return sequence <= 4 ? 5 : sequence <= 6 ? 3 : sequence <= 7 ? 2 : sequence <= 8 ? 1 : 0;
    }

    public static int cap(int sequence) {
        return THRESHOLD * Math.min(MAX_THRESHOLDS, thresholds(sequence));
    }

    public static int cap(LivingEntity entity) {
        return cap(BeyonderData.getSequence(entity));
    }

    public static int get(LivingEntity entity) {
        if (entity.level().isClientSide) return clientRage;
        return (int) entity.getPersistentData().getFloat(RAGE);
    }

    public static int reachedThresholds(LivingEntity entity) {
        return Math.min(get(entity) / THRESHOLD, thresholds(BeyonderData.getSequence(entity)));
    }

    public static boolean full(LivingEntity entity) {
        int cap = cap(entity);
        return cap > 0 && get(entity) >= cap;
    }

    public static void set(LivingEntity entity, float value) {
        float clamped = Mth.clamp(value, 0, cap(entity));
        int old = (int) entity.getPersistentData().getFloat(RAGE);
        entity.getPersistentData().putFloat(RAGE, clamped);
        updateAllies(entity);
        if (old != (int) clamped && entity instanceof ServerPlayer player) sync(player);
    }

    public static void add(LivingEntity entity, float amount) {
        if (amount > 0 && WrathGrant.rageBlocked(entity)) return;
        set(entity, entity.getPersistentData().getFloat(RAGE) + amount);
    }

    public static int consume(LivingEntity entity) {
        int rage = get(entity);
        set(entity, 0);
        return rage;
    }

    public static boolean spend(LivingEntity entity, int amount) {
        if (get(entity) < amount) return false;
        add(entity, -amount);
        return true;
    }

    public static void sync(ServerPlayer player) {
        PacketHandler.sendToPlayer(player, new SyncRagePacket((int) player.getPersistentData().getFloat(RAGE)));
    }

    private static void updateAllies(LivingEntity entity) {
        UUID id = entity.getUUID();
        if (full(entity) && BeyonderData.getSequence(entity) > 5) {
            if (!ENRAGED.contains(id) && AbilityUtil.ignoreAllies.putIfAbsent(id, true) == null) ENRAGED.add(id);
        } else if (ENRAGED.remove(id)) {
            AbilityUtil.ignoreAllies.remove(id);
        }
    }

    private static float gain(LivingEntity entity, float damage) {
        float rage = damage / Math.max(1, entity.getMaxHealth()) / HEALTH_PER_THRESHOLD * THRESHOLD;
        if (entity.hasEffect(MobEffects.POISON)) rage *= POISON_FACTOR;
        if (entity.getData(ModAttachments.SANITY_COMPONENT).getSanity() < LOW_SANITY) rage *= LOW_SANITY_FACTOR;
        return rage;
    }

    private static void burst(LivingEntity entity, float damage) {
        long now = entity.level().getGameTime();
        Deque<Hit> hits = HITS.computeIfAbsent(entity.getUUID(), id -> new ArrayDeque<>());
        hits.addLast(new Hit(now, damage));
        while (!hits.isEmpty() && now - hits.peekFirst().time > BURST_WINDOW) hits.pollFirst();
        float total = 0;
        for (Hit hit : hits) total += hit.damage;
        if (total < entity.getMaxHealth() * BURST_HEALTH) return;
        hits.clear();
        add(entity, THRESHOLD);
    }

    public static void touch(LivingEntity entity) {
        entity.getPersistentData().putLong(COMBAT, entity.level().getGameTime());
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0) return;
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        if (hasRage(target)) {
            add(target, gain(target, event.getNewDamage()));
            touch(target);
            if (BeyonderData.getSequence(target) <= 5) burst(target, event.getNewDamage());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0) return;
        float rage = player.getPersistentData().getFloat(RAGE);
        if (rage <= 0) return;
        if (!hasRage(player)) {
            set(player, 0);
            return;
        }
        long calm = player.level().getGameTime() - player.getPersistentData().getLong(COMBAT);
        if (calm > CALM_TICKS && !SeaKingdom.inDomain(player)) set(player, rage - DECAY);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        HITS.remove(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer player) set(player, 0);
    }

    private record Hit(long time, float damage) {}
}
