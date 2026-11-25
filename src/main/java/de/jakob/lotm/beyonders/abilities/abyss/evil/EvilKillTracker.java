package de.jakob.lotm.beyonders.abilities.abyss.evil;

import de.jakob.lotm.beyonders.abilities.abyss.MonarchOfTheSinfulAbility;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class EvilKillTracker {

    //tuning
    public static final float PLAYER_KILL = 1.0f;
    public static final float BEYONDER_NPC_KILL = 0.1f;
    public static final float VILLAGER_KILL = 0.05f;
    public static final int MIN_SEQ_GAP = 2;
    public static final int GRACE_TICKS = 20 * 60 * 15;
    public static final int REVENGE_WINDOW_TICKS = 20 * 60 * 60;
    public static final int ENGAGEMENT_TIMEOUT_TICKS = 20 * 60;

    private record Pair(UUID a, UUID b) {
        static Pair of(UUID x, UUID y) {
            return x.compareTo(y) <= 0 ? new Pair(x, y) : new Pair(y, x);
        }
    }
    private static final class Engagement {
        final UUID aggressor;
        long lastHit;
        Engagement(UUID aggressor, long lastHit) {
            this.aggressor = aggressor;
            this.lastHit = lastHit;
        }
    }
    private record Kill(UUID victim, long time, boolean justified) {}
    private static final Map<Pair, Engagement> ENGAGEMENTS = new ConcurrentHashMap<>();
    private static final Map<UUID, List<Kill>> KILLS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> GRACE_UNTIL = new ConcurrentHashMap<>();
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHit(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim) || !(event.getSource().getEntity() instanceof ServerPlayer attacker) || attacker == victim) return;
        long now = now(attacker);
        Pair key = Pair.of(attacker.getUUID(), victim.getUUID());
        Engagement e = ENGAGEMENTS.get(key);
        if (e == null || now - e.lastHit > ENGAGEMENT_TIMEOUT_TICKS) ENGAGEMENTS.put(key, new Engagement(attacker.getUUID(), now));
        else e.lastHit = now;
    }
    //kills
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || dead == killer) return;
        if (dead instanceof ServerPlayer victim) {
            playerKill(killer, victim);
            return;
        }
        float gain;
        if (dead instanceof Villager) gain = VILLAGER_KILL;
        else if (!(dead instanceof Player) && BeyonderData.isBeyonder(dead)) gain = BEYONDER_NPC_KILL;
        else return;
        if (EvilStacks.isEvil(killer)) return;
        EvilStacks.add(killer, gain);
    }
    private static void playerKill(ServerPlayer killer, ServerPlayer victim) {
        MinecraftServer server = killer.getServer();
        if (server == null) return;
        long now = now(killer);
        UUID killerId = killer.getUUID();
        boolean justified = isJustified(server, killer, victim, now);
        KILLS.computeIfAbsent(killerId, k -> new CopyOnWriteArrayList<>()).add(new Kill(victim.getUUID(), now, justified));
        Pair key = Pair.of(killerId, victim.getUUID());
        Engagement fight = ENGAGEMENTS.remove(key);
        boolean attackedFirst = fight != null && fight.aggressor.equals(killerId) && now - fight.lastHit <= ENGAGEMENT_TIMEOUT_TICKS;
        if (justified) {
            return;
        }
        GRACE_UNTIL.put(killerId, now + GRACE_TICKS);
        if (EvilStacks.isEvil(killer)) return;
        float amount = PLAYER_KILL;
        int multiplier;
        int gap = MonarchOfTheSinfulAbility.seqOf(victim) - MonarchOfTheSinfulAbility.seqOf(killer);
        if (attackedFirst && gap >= MIN_SEQ_GAP && !EvilStacks.isEvil(victim)) {
            multiplier = gap + 1;
            amount *= multiplier;
        }
        EvilStacks.add(killer, amount);
    }
    private static boolean isJustified(MinecraftServer server, ServerPlayer killer, ServerPlayer victim, long now) {
        Long grace = GRACE_UNTIL.get(victim.getUUID());
        if (grace != null && now < grace) return true;
        for (Kill k : KILLS.getOrDefault(victim.getUUID(), List.of())) {
            if (k.justified() || now - k.time() > REVENGE_WINDOW_TICKS) continue;
            if (k.victim().equals(killer.getUUID())) return true;
            ServerPlayer wronged = server.getPlayerList().getPlayer(k.victim());
            if (wronged != null && AllyUtil.areAllies(killer, wronged)) return true;
        }
        return false;
    }

    //housekeeping
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        long now = event.getServer().overworld().getGameTime();
        if (now % 1200 != 0) return;
        ENGAGEMENTS.values().removeIf(e -> now - e.lastHit > ENGAGEMENT_TIMEOUT_TICKS);
        GRACE_UNTIL.values().removeIf(until -> now >= until);
        KILLS.values().forEach(list -> list.removeIf(k -> now - k.time() > REVENGE_WINDOW_TICKS));
        KILLS.values().removeIf(List::isEmpty);
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ENGAGEMENTS.keySet().removeIf(p -> p.a().equals(id) || p.b().equals(id));
    }
    private static long now(ServerPlayer p) {
        MinecraftServer server = p.getServer();
        return server == null ? 0L : server.overworld().getGameTime();
    }
}