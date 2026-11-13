package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public final class CorruptionEffects {
    private CorruptionEffects() {}
    public static boolean has(LivingEntity entity, String pathway) {return tier(entity, pathway).level() >= CorruptionTier.MINOR.level();}
    public static boolean hasAtLeast(LivingEntity entity, String pathway, CorruptionTier minimum) {return tier(entity, pathway).level() >= minimum.level();}
    public static CorruptionTier tier(LivingEntity entity, String pathway) {
        if (!(entity instanceof ServerPlayer player)) return CorruptionTier.NONE;
        if (player.isCreative() || player.isSpectator()) return CorruptionTier.NONE;
        return CorruptionManager.get(player).getTier(pathway);
    }
}