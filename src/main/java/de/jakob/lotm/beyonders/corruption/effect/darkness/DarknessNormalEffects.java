package de.jakob.lotm.beyonders.corruption.effect.darkness;

import de.jakob.lotm.beyonders.abilities.death.handlers.SpiritHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

public class DarknessNormalEffects implements CorruptionEffectProvider {

    private static final double RANGE = 32;
    private static final String OWNER_TAG = "lotm_spirit_owner";

    @Override public String getPathway() { return "darkness"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE),
                SpiritHandler::isSpirit)) {
            if (!mob.getPersistentData().getString(OWNER_TAG).isEmpty()) continue;
            if (AllyUtil.isAlly(mob, player.getUUID())) continue;
            if (mob.getTarget() != player && mob.hasLineOfSight(player)) mob.setTarget(player);
        }
    }
}