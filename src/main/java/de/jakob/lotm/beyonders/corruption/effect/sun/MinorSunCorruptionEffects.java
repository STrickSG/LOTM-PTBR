package de.jakob.lotm.beyonders.corruption.effect.sun;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.server.level.ServerPlayer;

//Nyctophobia: being in darkness drains your sanity every second.
public class MinorSunCorruptionEffects implements CorruptionEffectProvider {

    private static final int DARK_LIGHT_LEVEL = 4;
    private static final float SANITY_DRAIN_PER_SECOND = 0.003f;

    @Override public String getPathway() { return "sun"; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        if (player.level().getMaxLocalRawBrightness(player.blockPosition()) > DARK_LIGHT_LEVEL) return;
        player.getData(ModAttachments.SANITY_COMPONENT).increaseSanityAndSyncIgnoreSequence(-SANITY_DRAIN_PER_SECOND, player);
    }
}