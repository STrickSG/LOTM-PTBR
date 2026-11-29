package de.jakob.lotm.beyonders.corruption.effect.tyrant;

import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.StrongLightningEntity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

//every 600 seconds a thunderstorm is created around you. It has a % chance to throw everything nearby around and a % chance to hit you with strong lightning.
public class TyrantMajorEffects implements CorruptionEffectProvider {

    private static final String TIMER = "tyrant_storm";
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final int DURATION_TICKS = 20 * 300;
    private static final float THROW_CHANCE = 0.30f;
    private static final float LIGHTNING_CHANCE = 0.125f;   // same as the old nextInt(8)
    private static final double THROW_RADIUS = 10.0;
    private static final float STRIKE_DAMAGE = 20f;

    private static final Map<UUID, Long> stormUntil = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "tyrant"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.MAJOR; }

    @Override
    public void tick(ServerPlayer player, CorruptionTier tier) {
        ServerLevel level = player.serverLevel();
        UUID id = player.getUUID();
        Long until = stormUntil.get(id);
        if (until == null) {
            if (!TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, 1f)) return;
            stormUntil.put(id, level.getGameTime() + DURATION_TICKS);
            sendWeather(player, 1.0f, 1.0f);
            return;
        }
        if (level.getGameTime() >= until) {
            endStorm(player);
            return;
        }
        if (player.getRandom().nextFloat() < LIGHTNING_CHANCE) {
            StrongLightningEntity lightning = new StrongLightningEntity(level, player, player.position(), 50, 6, STRIKE_DAMAGE, BeyonderData.isGriefingEnabled(player), 1, 200f, 0xe0ac00);
            lightning.setCorruptionLightning();
            level.addFreshEntity(lightning);
        }
        if (player.getRandom().nextFloat() < THROW_CHANCE) throwEverything(player, level);
    }
    private static void throwEverything(ServerPlayer player, ServerLevel level) {
        for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(THROW_RADIUS), x -> (x instanceof LivingEntity && !(x instanceof ArmorStand)) || x instanceof ItemEntity)) fling(e, player);
        fling(player, player);
    }
    private static void fling(Entity e, ServerPlayer source) {
        double angle = source.getRandom().nextDouble() * Math.PI * 2;
        e.setDeltaMovement(e.getDeltaMovement().add(Math.cos(angle) * 1.2, 0.3, Math.sin(angle) * 1.2));
        e.hurtMarked = true;
    }
    private static void endStorm(ServerPlayer player) {
        stormUntil.remove(player.getUUID());
        ServerLevel level = player.serverLevel();
        sendWeather(player, level.getRainLevel(1.0f), level.getThunderLevel(1.0f));   // back to the real weather
    }
    private static void sendWeather(ServerPlayer player, float rain, float thunder) {
        player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, rain));
        player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, thunder));
    }
    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        if (stormUntil.remove(player.getUUID()) != null) {
            ServerLevel level = player.serverLevel();
            sendWeather(player, level.getRainLevel(1.0f), level.getThunderLevel(1.0f));
        }
    }
}
