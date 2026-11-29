package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CorruptionSyncEvents {
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) CorruptionManager.sync(player);
    }
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (!event.isEndConquered()) CorruptionManager.afterDeath(player);
            CorruptionManager.sync(player);
        }
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CorruptionManager.forgetSpiritVision(event.getEntity().getUUID());
        de.jakob.lotm.beyonders.corruption.effect.TriggerTimers.forget(event.getEntity().getUUID());
        de.jakob.lotm.beyonders.corruption.effect.hanged_man.HangedManPhantoms.forget(event.getEntity().getUUID());
    }
    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) CorruptionManager.sync(player);
    }
}