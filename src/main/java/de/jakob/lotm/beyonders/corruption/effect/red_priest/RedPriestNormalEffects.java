package de.jakob.lotm.beyonders.corruption.effect.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.KillQuota;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

//you need to fight and kill a creature of the same or higher sequence than you every 15 minutes, or you lose 10% of your max sanity (until you do).
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class RedPriestNormalEffects implements CorruptionEffectProvider {

    private static final String QUOTA = "red_priest";
    private static final long INTERVAL_TICKS = 20L * 60 * 15;
    private static final float SANITY_CAP_PENALTY = 0.10f;

    @Override public String getPathway() { return "red_priest"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        KillQuota.startIfAbsent(player, QUOTA);
    }
    @Override
    public float sanityCapReduction(ServerPlayer player, CorruptionTier tier) {
        return KillQuota.overdue(player, QUOTA, INTERVAL_TICKS) ? SANITY_CAP_PENALTY : 0f;
    }
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        LivingEntity victim = event.getEntity();
        if (victim == killer) return;
        if (!CorruptionEffects.hasAtLeast(killer, "red_priest", CorruptionTier.NORMAL)) return;
        if (!BeyonderData.isBeyonder(victim)) return;
        if (BeyonderData.getSequence(victim, false, true) > BeyonderData.getSequence(killer, false, true)) return;
        KillQuota.record(killer, QUOTA);
    }
    @Override
    public void reset(ServerPlayer player) {
        KillQuota.clear(player.getUUID(), QUOTA);
    }
}