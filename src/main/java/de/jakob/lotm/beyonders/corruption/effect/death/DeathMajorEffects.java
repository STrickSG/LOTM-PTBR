package de.jakob.lotm.beyonders.corruption.effect.death;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;


public class DeathMajorEffects implements CorruptionEffectProvider {

    @Override public String getPathway() { return "death"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (player.tickCount % 5 != 0) return;
        player.setData(ModAttachments.ABSOLUTE_DEATH_UNTIL, player.level().getGameTime() + 10);
    }
}