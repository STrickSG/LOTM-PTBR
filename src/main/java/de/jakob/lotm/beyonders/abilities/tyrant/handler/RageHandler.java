package de.jakob.lotm.beyonders.abilities.tyrant.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncRagePacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class RageHandler {
    public static final int MAX = 100;
    public static final int RAGING_BLOW_MIN = 20;
    private static final String RAGE = "lotm_tyrant_rage";
    private static final String COMBAT = "lotm_tyrant_rage_combat";
    private static final String SUPPRESSED = "lotm_tyrant_rage_suppressed";
    private static final int HIT_DEALT = 6;
    private static final int HIT_TAKEN = 4;
    private static final int CALM_TICKS = 200;
    private static final int DECAY = 2;

    public static int clientRage;

    private RageHandler() {
    }

    public static boolean hasRage(LivingEntity entity) {
        return entity != null && BeyonderData.isBeyonder(entity)
                && "tyrant".equals(BeyonderData.getPathway(entity))
                && BeyonderData.getSequence(entity) <= 8;
    }

    public static int get(LivingEntity entity) {
        if (entity.level().isClientSide) return clientRage;
        return entity.getPersistentData().getInt(RAGE);
    }

    public static boolean full(LivingEntity entity) {
        return get(entity) >= MAX;
    }

    public static void set(LivingEntity entity, int value) {
        int clamped = Mth.clamp(value, 0, MAX);
        int old = entity.getPersistentData().getInt(RAGE);
        entity.getPersistentData().putInt(RAGE, clamped);
        if (old != clamped && entity instanceof ServerPlayer player) sync(player);
    }

    public static void add(LivingEntity entity, int amount) {
        set(entity, get(entity) + amount);
    }

    public static int consume(LivingEntity entity) {
        int rage = get(entity);
        set(entity, 0);
        return rage;
    }

    public static void suppress(LivingEntity entity, int ticks) {
        entity.getPersistentData().putLong(SUPPRESSED, entity.level().getGameTime() + ticks);
    }

    public static void sync(ServerPlayer player) {
        PacketHandler.sendToPlayer(player, new SyncRagePacket(player.getPersistentData().getInt(RAGE)));
    }

    private static void touch(LivingEntity entity) {
        entity.getPersistentData().putLong(COMBAT, entity.level().getGameTime());
    }

    private static boolean suppressed(LivingEntity entity) {
        return entity.level().getGameTime() < entity.getPersistentData().getLong(SUPPRESSED);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0) return;
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != target && hasRage(attacker) && !suppressed(attacker)) {
            add(attacker, HIT_DEALT);
            touch(attacker);
        }
        if (hasRage(target)) {
            add(target, HIT_TAKEN);
            touch(target);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0) return;
        int rage = player.getPersistentData().getInt(RAGE);
        if (rage <= 0) return;
        if (!hasRage(player)) {
            set(player, 0);
            return;
        }
        long calm = player.level().getGameTime() - player.getPersistentData().getLong(COMBAT);
        if (calm > CALM_TICKS) set(player, rage - DECAY);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) set(player, 0);
    }
}
