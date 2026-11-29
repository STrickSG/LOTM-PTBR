package de.jakob.lotm.beyonders.corruption.effect.red_priest;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

// every 300s all mobs within 18 blocks target you, using the same targeting as Provoking.You also get Weakness I for 30s. Red Priests are immune to the weakness.
public class RedPriestMinorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "red_priest_provoked";
    private static final int INTERVAL_TICKS = 20 * 300;
    private static final double RANGE = 18;
    private static final int WEAKNESS_TICKS = 20 * 30;

    @Override public String getPathway() { return "red_priest"; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {   // 1 Hz
        // chance 1: the first call only starts the 300s clock, then it fires every 300s
        if (!TriggerTimers.roll(player, TIMER, INTERVAL_TICKS, 1f)) return;

        ServerLevel level = player.serverLevel();
        FxHandler.play(level, "provoking", player.position(), 1);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(player, level, player.getEyePosition(), RANGE)) {
            if (e instanceof Mob mob) mob.setTarget(player);
        }
        if (!"red_priest".equals(BeyonderData.getPathway(player, true))) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_TICKS, 0, false, false, true));
        }
    }
    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        if (player.level() instanceof ServerLevel level) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE * 2), m -> m.getTarget() == player)) {
                mob.setTarget(null);
            }
        }
    }
}