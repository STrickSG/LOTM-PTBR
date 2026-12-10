package de.jakob.lotm.beyonders.corruption.effect.hanged_man;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManCurses;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

// Major now: you gain 1 stack of depravity every 600 seconds (the old body-distortion mutation is gone).
public class HangedManMajorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "hanged_man_depravity";
    private static final int INTERVAL_TICKS = 20 * 600;
    private static final int CURSE_TICKS = 20 * 60;
    private static final float CURSE_DAMAGE = 6f;

    @Override public String getPathway() { return "hanged_man"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {   // 1 Hz
        if (TriggerTimers.roll(player, TIMER, INTERVAL_TICKS, 1f)) gainDepravityStack(player);
    }

    private static void gainDepravityStack(ServerPlayer player) {
        int sequence = BeyonderData.getSequence(player, false, true);
        HangedManCurses.curse(player.serverLevel(), player, player, HangedManCurses.Kind.PROFANE, CURSE_TICKS, CURSE_DAMAGE, sequence);
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.hanged_man_major_effects.depravity_takes_root_in_you", "Depravity takes root in you...").withColor(0xC8243A));
    }

    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
    }
}