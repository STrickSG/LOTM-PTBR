package de.jakob.lotm.beyonders.corruption.effect.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

//damage done to you temporarily turns off the ally system, allowing you to hit allies for 10 seconds.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class TyrantMinorEffects implements CorruptionEffectProvider {
    public static final int ALLY_DISABLE_TICKS = 200;
    private static final Map<UUID, Long> expiresAt = new ConcurrentHashMap<>();
    private static final Set<UUID> setByUs = ConcurrentHashMap.newKeySet();

    @Override public String getPathway() { return "tyrant"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void reset(ServerPlayer player) {
        UUID id = player.getUUID();
        expiresAt.remove(id);
        if (setByUs.remove(id)) AbilityUtil.ignoreAllies.remove(id);
    }
    @SubscribeEvent
    public static void onDamaged(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CorruptionEffects.has(player, "tyrant")) return;
        UUID id = player.getUUID();
        if (!AbilityUtil.ignoreAllies.containsKey(id)) {
            AbilityUtil.ignoreAllies.put(id, true);
            setByUs.add(id);
        }
        if (setByUs.contains(id)) expiresAt.put(id, player.level().getGameTime() + ALLY_DISABLE_TICKS);
    }
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        UUID id = player.getUUID();
        Long until = expiresAt.get(id);
        if (until == null || player.level().getGameTime() < until) return;
        expiresAt.remove(id);
        if (setByUs.remove(id)) AbilityUtil.ignoreAllies.remove(id);
    }
}
