package de.jakob.lotm.beyonders.corruption.effect.error;

import de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

//every 600s, with a 0.62% chance per tick after the cooldown, an avatar is made from one of your extra characteristics.
public class ErrorMajorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "error_avatar";
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final float CHANCE_PER_TICK = 0.0062f;

    @Override public String getPathway() { return "error"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (!TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, CHANCE_PER_TICK)) return;
        int seq = BeyonderData.getSequence(player);
        List<Integer> options = AvatarManager.characteristicOptions(player).stream()
                .filter(s -> !(seq <= 0 && s == 1))
                .toList();
        if (options.isEmpty()) return;
        int charSeq = options.get(player.getRandom().nextInt(options.size()));
        boolean errorBeyonder = "error".equals(BeyonderData.getPathway(player, true));
        AvatarManager.spawnCorruptionAvatar(player, charSeq, errorBeyonder);
    }

    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
    }
}