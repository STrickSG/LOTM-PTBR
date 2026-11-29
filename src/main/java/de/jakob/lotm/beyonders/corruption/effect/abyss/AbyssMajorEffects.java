package de.jakob.lotm.beyonders.corruption.effect.abyss;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionImmunity;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionResistance;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Map;

//all Minor corruption gives 1% corruption on the meter every 60 seconds, until that corruption reaches Normal level.
public class AbyssMajorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "abyss_drip";
    private static final int INTERVAL_TICKS = 20 * 60;
    private static final float METER_PERCENT = 1.0f;

    @Override public String getPathway() { return "abyss"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {   // 1 Hz
        if (player.isCreative() || player.isSpectator()) return;
        if (CorruptionImmunity.hasImmunity(player)) return;
        if (!TriggerTimers.roll(player, TIMER, INTERVAL_TICKS, 1f)) return;

        CorruptionComponent component = CorruptionManager.get(player);
        boolean added = false;
        for (Map.Entry<String, CorruptionTier> e : new ArrayList<>(component.getPermanent().entrySet())) {
            if (e.getValue() != CorruptionTier.MINOR) continue;
            if (CorruptionResistance.ignores(player, e.getKey())) continue;
            component.addTemporary(e.getKey(), METER_PERCENT);
            added = true;
        }
        if (!added) return;
        if (component.isMeterFull()) CorruptionManager.awardPermanentTier(player);
        else CorruptionManager.sync(player);
    }

    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
    }
}
