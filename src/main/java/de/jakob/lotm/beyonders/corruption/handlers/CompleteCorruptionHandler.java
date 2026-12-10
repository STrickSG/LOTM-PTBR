package de.jakob.lotm.beyonders.corruption.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CompleteCorruptionHandler {
    private static final int DOOM_TICKS = 20 * 300;
    private static final Map<UUID, Long> doomAt = new ConcurrentHashMap<>();

    private CompleteCorruptionHandler() {}

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (player.isCreative() || player.isSpectator()) return;
        String complete = completePathway(CorruptionManager.get(player));
        UUID id = player.getUUID();
        if (complete == null) {
            doomAt.remove(id);
            return;
        }
        long now = player.level().getGameTime();
        Long at = doomAt.get(id);
        if (at == null) {
            doomAt.put(id, now + DOOM_TICKS);
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.complete_corruption_handler.complete_corruption_you_have_five_minutes", "Complete corruption. You have five minutes left.").withColor(0xb04bd6));
            return;
        }
        if (now >= at) {
            doomAt.remove(id);
            CorruptionDeathHandler.killByCorruption(player, complete);
            return;
        }
        long secondsLeft = (at - now) / 20;
        if (secondsLeft == 120 || secondsLeft == 60 || secondsLeft == 30 || secondsLeft == 10) AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.complete_corruption_handler.s_seconds_remain", "%s seconds remain.", String.valueOf(secondsLeft)).withColor(0xb04bd6));
    }
    private static String completePathway(CorruptionComponent component) {
        for (Map.Entry<String, CorruptionTier> entry : component.getPermanent().entrySet()) if (entry.getValue() == CorruptionTier.COMPLETE) return entry.getKey();
        return null;
    }
    /** A death of any cause ends the countdown; otherwise the old deadline would carry over into the next life. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) doomAt.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        doomAt.remove(event.getEntity().getUUID());
    }
}