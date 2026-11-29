package de.jakob.lotm.beyonders.corruption.effect.black_emperor;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.beyonders.corruption.effect.HotbarJump;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BlackEmperorNormalEffects implements CorruptionEffectProvider {
    private static final int COOLDOWN_TICKS = 20 * 120;
    private static final String COOLDOWN_KEY = "black_emperor_jump";
    private static final Map<UUID, Integer> lastSlot = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "black_emperor"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        int slot = player.getInventory().selected;
        Integer previous = lastSlot.put(player.getUUID(), slot);
        if (previous == null || previous == slot) return;

        if (TriggerTimers.trigger(player, COOLDOWN_KEY, COOLDOWN_TICKS)) {
            lastSlot.put(player.getUUID(), HotbarJump.jump(player));
        }
    }
    public static int redirectWheel(ServerPlayer player, int requested, int wheelCount) {
        if (!CorruptionEffects.hasAtLeast(player, "black_emperor", CorruptionTier.NORMAL)) return requested;
        if (wheelCount <= 1) return requested;
        if (!TriggerTimers.trigger(player, COOLDOWN_KEY, COOLDOWN_TICKS)) return requested;

        int next = player.getRandom().nextInt(wheelCount - 1);
        if (next >= requested) next++;
        return next;
    }
    public static int redirectSelection(ServerPlayer player, SelectableAbility ability, int selected) {
        if (!CorruptionEffects.hasAtLeast(player, "black_emperor", CorruptionTier.NORMAL)) return selected;
        int options = ability.getSequenceDependantAbilityNames(BeyonderData.getSequence(player, false, true)).length;
        if (options <= 1) return selected;
        if (!TriggerTimers.trigger(player, COOLDOWN_KEY, COOLDOWN_TICKS)) return selected;
        int next = player.getRandom().nextInt(options - 1);
        if (next >= selected) next++;
        return next;
    }
}