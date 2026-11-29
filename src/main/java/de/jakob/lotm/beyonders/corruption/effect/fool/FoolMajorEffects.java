package de.jakob.lotm.beyonders.corruption.effect.fool;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.FearAuraDelayPacket;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

//your eyes are dragged into the past through the historical void, delaying your actions by one second.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FoolMajorEffects implements CorruptionEffectProvider {

    private static final int DELAY_TICKS = 20;
    private static final int MOVEMENT_SYNC_INTERVAL = 10;

    private static final Set<UUID> REPLAYING = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> PENDING = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> MOVEMENT_SYNCED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Integer> EPOCH = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "fool"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (player.tickCount % MOVEMENT_SYNC_INTERVAL != 0) return;
        MOVEMENT_SYNCED.add(player.getUUID());
        PacketHandler.sendToPlayer(player, new FearAuraDelayPacket(DELAY_TICKS));
    }
    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        UUID id = player.getUUID();
        if (REPLAYING.contains(id)) return;
        if (!CorruptionEffects.hasAtLeast(player, "fool", CorruptionTier.MAJOR)) return;
        event.setCanceled(true);
        if (!PENDING.add(id)) return;
        Ability ability = event.getAbility();
        int epoch = EPOCH.getOrDefault(id, 0);
        ServerScheduler.scheduleDelayed(DELAY_TICKS, () -> {
            PENDING.remove(id);
            if (!player.isAlive() || EPOCH.getOrDefault(id, 0) != epoch) return;
            REPLAYING.add(id);
            try { ability.useAbility(level, player); }
            finally { REPLAYING.remove(id); }
        }, level);
    }
    @Override
    public void reset(ServerPlayer player) {
        UUID id = player.getUUID();
        EPOCH.merge(id, 1, Integer::sum);
        PENDING.remove(id);
        REPLAYING.remove(id);
        if (MOVEMENT_SYNCED.remove(id)) PacketHandler.sendToPlayer(player, new FearAuraDelayPacket(0));
    }
}