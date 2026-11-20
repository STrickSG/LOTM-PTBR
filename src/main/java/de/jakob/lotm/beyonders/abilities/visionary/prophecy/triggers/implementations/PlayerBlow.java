package de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.implementations;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.triggers.context.implementations.TriggerPlayerContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
final class PlayerBlow {
    private record Blow(UUID victim, long when, boolean killed) {}

    private static final Map<UUID, Blow> blows = new HashMap<>();

    private PlayerBlow() {}

    static boolean matches(ServerLevel level, LivingEntity attacker, TriggerPlayerContext players, long armedAt, boolean killed) {
        Blow blow = blows.get(attacker.getUUID());
        if (blow == null || blow.when < armedAt) return false;
        if (killed && !blow.killed) return false;
        if (!named(level, blow.victim, players)) return false;
        blows.remove(attacker.getUUID());
        return true;
    }

    private static boolean named(ServerLevel level, UUID victim, TriggerPlayerContext players) {
        if (players.names.isEmpty()) return true;
        if (!(level.getPlayerByUUID(victim) instanceof ServerPlayer player)) return false;
        String name = player.getGameProfile().getName();
        for (String wanted : players.names) {
            if (wanted.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private static void note(LivingEntity attacker, LivingEntity victim, boolean killed) {
        if (!(attacker instanceof ServerPlayer) || !(victim instanceof ServerPlayer) || attacker == victim) return;
        if (!(attacker.level() instanceof ServerLevel level)) return;
        long when = level.getGameTime();
        Blow previous = blows.get(attacker.getUUID());
        if (previous != null && previous.when == when && previous.victim.equals(victim.getUUID()) && previous.killed) killed = true;
        blows.put(attacker.getUUID(), new Blow(victim.getUUID(), when, killed));
    }

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        LivingEntity victim = event.getEntity();
        boolean killed = victim.getHealth() <= 0 || event.getNewDamage() >= victim.getHealth();
        note(attacker, victim, killed);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        note(attacker, event.getEntity(), true);
    }
}
