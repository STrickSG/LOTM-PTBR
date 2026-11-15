package de.jakob.lotm.beyonders.corruption.effect.tyrant;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.StrongLightningEntity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class TyrantMajorEffects implements CorruptionEffectProvider {

    private static final int COOLDOWN_TICKS = 20 * 1200;
    private static final int DURATION_TICKS = 20 * 300;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final float STRIKE_DAMAGE = 20f;

    private static final Map<UUID, Long> stormUntil = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "tyrant"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (stormUntil.containsKey(player.getUUID())) return;
        if (!TriggerTimers.roll(player, "tyrant_storm", COOLDOWN_TICKS, CHANCE_PER_TICK)) return;

        stormUntil.put(player.getUUID(), player.level().getGameTime() + DURATION_TICKS);
        player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, 1.0f));
        player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, 1.0f));
    }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        Long until = stormUntil.get(player.getUUID());
        if (until == null) return;
        ServerLevel level = player.serverLevel();

        if (level.getGameTime() >= until) {
            stormUntil.remove(player.getUUID());
            player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, level.getRainLevel(1.0f)));
            player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, level.getThunderLevel(1.0f)));
            return;
        }
        if (player.getRandom().nextInt(8) == 0) {
            StrongLightningEntity lightning = new StrongLightningEntity(level, player, player.position(), 50, 6, STRIKE_DAMAGE,
                    BeyonderData.isGriefingEnabled(player), 1, 200f, 0xe0ac00);
            lightning.setCorruptionLightning();
            level.addFreshEntity(lightning);
        }
        if ((player.tickCount / 20) % 3 == 0) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            player.setDeltaMovement(player.getDeltaMovement().add(Math.cos(angle) * 1.2, 0.3, Math.sin(angle) * 1.2));
            player.hurtMarked = true;
        }
    }
}