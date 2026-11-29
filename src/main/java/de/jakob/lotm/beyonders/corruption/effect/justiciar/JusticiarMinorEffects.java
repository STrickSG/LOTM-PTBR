package de.jakob.lotm.beyonders.corruption.effect.justiciar;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Obsessive-compulsive disorder: after changing hotbar slot you cannot use items for 1 second.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class JusticiarMinorEffects implements CorruptionEffectProvider {

    private static final int LOCK_TICKS = 20;

    private static final Map<UUID, Integer> lastSlot = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> lockedUntil = new ConcurrentHashMap<>();

    @Override public String getPathway() { return "justiciar"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void reset(ServerPlayer player) {
        lastSlot.remove(player.getUUID());
        lockedUntil.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!CorruptionEffects.has(player, "justiciar")) {
            lastSlot.remove(player.getUUID());
            return;
        }
        int slot = player.getInventory().selected;
        Integer previous = lastSlot.put(player.getUUID(), slot);
        if (previous != null && previous != slot) {
            lockedUntil.put(player.getUUID(), player.level().getGameTime() + LOCK_TICKS);
        }
    }
    private static boolean isLocked(Player player) {
        Long until = lockedUntil.get(player.getUUID());
        return until != null && player.level().getGameTime() < until && CorruptionEffects.has(player, "justiciar");
    }
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {if (isLocked(event.getEntity())) event.setCanceled(true);}
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {if (isLocked(event.getEntity())) event.setCanceled(true);}
    @SubscribeEvent
    public static void onStartUsing(LivingEntityUseItemEvent.Start event) {if (event.getEntity() instanceof Player player && isLocked(player)) event.setCanceled(true);}
}