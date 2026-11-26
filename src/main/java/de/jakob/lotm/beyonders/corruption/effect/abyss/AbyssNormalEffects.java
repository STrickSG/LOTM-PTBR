package de.jakob.lotm.beyonders.corruption.effect.abyss;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

// Sheet: you gain 20% more corruption, your body is tinted black, and count as a evil pathway to evil stacks not in this branch
public class AbyssNormalEffects implements CorruptionEffectProvider {

    private static final float EXTRA_CORRUPTION_GAIN = 0.20f;   // was 0.25 in the old version

    @Override public String getPathway() { return "abyss"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public float corruptionGainBonus(ServerPlayer player, CorruptionTier tier) { return EXTRA_CORRUPTION_GAIN; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {}
    public static boolean countsAsEvil(LivingEntity entity) {
        return true; //wait for abyss branch
    }
}
