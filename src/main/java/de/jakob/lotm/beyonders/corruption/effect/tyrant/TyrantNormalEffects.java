package de.jakob.lotm.beyonders.corruption.effect.tyrant;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;

public class TyrantNormalEffects implements CorruptionEffectProvider {
    private static final String DRY_KEY = "lotm_scale_dry_seconds";
    private static final int LIMIT_SECONDS = 600;
    @Override public String getPathway() { return "tyrant"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        int dry = player.isInWater() ? 0 : Math.min(player.getPersistentData().getInt(DRY_KEY) + 1, LIMIT_SECONDS + 1);
        player.getPersistentData().putInt(DRY_KEY, dry);
    }
    @Override
    public float sanityCapReduction(ServerPlayer player, CorruptionTier tier) {
        return player.getPersistentData().getInt(DRY_KEY) >= LIMIT_SECONDS ? 0.10f : 0f;
    }
}
