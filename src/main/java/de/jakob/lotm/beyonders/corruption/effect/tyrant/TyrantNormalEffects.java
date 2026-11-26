package de.jakob.lotm.beyonders.corruption.effect.tyrant;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Sheet: you grow gills and scales and can't breathe on land. On land you lose oxygen at 25% of the rate
// you'd lose it underwater, and you regain oxygen in the water.
public class TyrantNormalEffects implements CorruptionEffectProvider {

    private static final float LAND_DRAIN_PER_TICK = 0.25f;
    private static final int WATER_REGAIN_PER_TICK = 4;
    private static final float DROWN_DAMAGE = 2.0f;

    private static final Map<UUID, Float> AIR = new ConcurrentHashMap<>();
    @Override public String getPathway() { return "tyrant"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        UUID id = player.getUUID();
        if (player.isCreative() || player.isSpectator()) { AIR.remove(id); return; }
        float max = player.getMaxAirSupply();
        float air = AIR.getOrDefault(id, (float) player.getAirSupply());
        if (player.isInWaterOrBubble()) air = Math.min(max, air + WATER_REGAIN_PER_TICK);
        else {
            air -= LAND_DRAIN_PER_TICK;
            if (air <= -20f) {
                air = 0f;
                player.hurt(player.damageSources().drown(), DROWN_DAMAGE);
            }
        }
        AIR.put(id, air);
        player.setAirSupply((int) Math.floor(air));
    }
    @Override
    public void reset(ServerPlayer player) {
        AIR.remove(player.getUUID());
        player.setAirSupply(player.getMaxAirSupply());
    }
}
