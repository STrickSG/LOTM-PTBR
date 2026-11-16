package de.jakob.lotm.beyonders.corruption.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionImmunity;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CorruptionDeathHandler {
    private static final Map<UUID, String> pendingCause = new ConcurrentHashMap<>();

    private CorruptionDeathHandler() {}

    //thresholds
    public static CorruptionTier getSurvivableTier(int sequence) {
        if (sequence >= 8) return CorruptionTier.NONE;
        if (sequence >= 5) return CorruptionTier.MINOR;
        if (sequence >= 3) return CorruptionTier.NORMAL;
        if (sequence >= 1) return CorruptionTier.MAJOR;
        return CorruptionTier.COMPLETE;     // only Sequence 0 survives reaching it (and is doomed, see CompleteCorruptionHandler)
    }
    public static boolean shouldDie(LivingEntity entity, CorruptionTier tier) {
        int sequence = BeyonderData.getSequence(entity, false, true);
        if (!tier.isAbove(getSurvivableTier(sequence))) return false;
        return !CorruptionImmunity.hasImmunity(entity);
    }
    //killing
    public static void checkAfterAward(ServerPlayer player, String pathway, CorruptionTier newTier) {
        if (shouldDie(player, newTier)) {
            killByCorruption(player, pathway);
        }
    }
    public static void killByCorruption(ServerPlayer player, String pathway) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) return;
        if (CorruptionImmunity.hasImmunity(player)) return;

        pendingCause.put(player.getUUID(), pathway);
        try {
            player.setHealth(0f);
            player.die(ModDamageTypes.source(player.level(), ModDamageTypes.CORRUPTION));
        } finally {
            // die() posts LivingDeathEvent synchronously, so the handler below has already consumed this
            pendingCause.remove(player.getUUID());
        }
    }

    //death event
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        pendingCause.remove(player.getUUID());
        CorruptionManager.resetMeter(player);
    }
}