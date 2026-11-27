package de.jakob.lotm.beyonders.corruption.effect.twilight_giant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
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

//you need to fight and kill an EVIL creature of the same or higher sequence than you every 30 minutes, or you lose 10% of your max sanity.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class TwilightGiantNormalEffects implements CorruptionEffectProvider {

    private static final String QUOTA = "twilight_giant";
    private static final long INTERVAL_TICKS = 20L * 60 * 30;
    private static final float SANITY_CAP_PENALTY = 0.10f;

    @Override public String getPathway() { return TwilightGiantMinorEffects.PATHWAY; }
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
        if (!CorruptionEffects.hasAtLeast(killer, TwilightGiantMinorEffects.PATHWAY, CorruptionTier.NORMAL)) return;
        if (!SunPurity.isEvil(victim)) return;
        if (!BeyonderData.isBeyonder(victim)) return;
        if (BeyonderData.getSequence(victim, false, true) > BeyonderData.getSequence(killer, false, true)) return;   // same or higher = same or lower number
        KillQuota.record(killer, QUOTA);
    }

    @Override
    public void reset(ServerPlayer player) {
        KillQuota.clear(player.getUUID(), QUOTA);
    }
}