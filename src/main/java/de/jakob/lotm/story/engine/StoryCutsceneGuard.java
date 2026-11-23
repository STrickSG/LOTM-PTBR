package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryCutsceneGuard {

    private static final long MAX_TICKS = 20L * 150;
    private static final Map<UUID, Long> HELD = new ConcurrentHashMap<>();

    private StoryCutsceneGuard() {}

    public static void hold(ServerPlayer p) {
        HELD.put(p.getUUID(), p.serverLevel().getGameTime());
        for (Mob mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p)) {
            mob.setTarget(null);
        }
    }

    public static void release(ServerPlayer p) {
        HELD.remove(p.getUUID());
    }

    public static boolean held(ServerPlayer p) {
        Long since = HELD.get(p.getUUID());
        if (since == null) return false;
        if (p.serverLevel().getGameTime() - since > MAX_TICKS) {
            HELD.remove(p.getUUID());
            return false;
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && held(p)
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer p && held(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HELD.remove(event.getEntity().getUUID());
    }
}
