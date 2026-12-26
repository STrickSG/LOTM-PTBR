package de.jakob.lotm.story.engine;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class StoryDialogueGrace {

    public static final String HELD_TAG = "lotm_story_held";
    private static final double RANGE = 40;
    private static final double RELEASE_RANGE = RANGE + 8;
    private static final int MAX_READ_TICKS = 20 * 90;

    private static final Map<UUID, Integer> sent = new HashMap<>();
    private static final Map<UUID, Integer> readingSince = new HashMap<>();
    private static final Set<UUID> held = EntityCleanup.track(new HashSet<>());
    private static final Set<UUID> sheltered = new HashSet<>();
    /** A hit taken or dealt this recently means the player was already in combat; no shelter then. */
    private static final int COMBAT_WINDOW = 20 * 8;

    private StoryDialogueGrace() {}

    public static void dialogueSent(ServerPlayer player) {
        sent.merge(player.getUUID(), 1, Integer::sum);
        if (readingSince.putIfAbsent(player.getUUID(), player.server.getTickCount()) == null) {
            if (inCombat(player)) sheltered.remove(player.getUUID());
            else sheltered.add(player.getUUID());
        }
    }

    private static boolean inCombat(ServerPlayer player) {
        int now = player.tickCount;
        boolean hurt = player.getLastHurtByMob() != null && now - player.getLastHurtByMobTimestamp() < COMBAT_WINDOW;
        boolean hit = player.getLastHurtMob() != null && now - player.getLastHurtMobTimestamp() < COMBAT_WINDOW;
        return hurt || hit;
    }

    public static boolean isSheltered(ServerPlayer player) {
        return sheltered.contains(player.getUUID()) && isReading(player);
    }

    public static void dialogueRead(ServerPlayer player, int seen) {
        if (seen >= sent.getOrDefault(player.getUUID(), 0)) {
            readingSince.remove(player.getUUID());
            sheltered.remove(player.getUUID());
        }
    }

    public static boolean isReading(ServerPlayer player) {
        Integer since = readingSince.get(player.getUUID());
        return since != null && player.server.getTickCount() - since < MAX_READ_TICKS;
    }

    private static boolean isStoryFoe(Entity e) {
        if (!(e instanceof Mob mob) || !mob.isAlive()) return false;
        if (mob.getTags().contains(HELD_TAG)) return true;
        boolean story = false;
        for (String tag : mob.getTags()) {
            if (tag.startsWith("story_")) {
                story = true;
                break;
            }
        }
        if (!story || SubordinateUtils.isSubordinate(mob)) return false;
        if (mob instanceof BeyonderNPCEntity npc) return npc.isHostile();
        return mob instanceof Enemy || mob.getTarget() instanceof Player;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 2 != 0) return;
        List<ServerPlayer> readers = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isAlive() && !p.isSpectator() && isReading(p)) readers.add(p);
        }
        for (ServerPlayer reader : readers) {
            if (isSheltered(reader)) {
                for (Mob mob : reader.serverLevel().getEntitiesOfClass(Mob.class, reader.getBoundingBox().inflate(RANGE),
                        m -> m.getTarget() == reader)) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
            }
            for (Mob mob : reader.serverLevel().getEntitiesOfClass(Mob.class, reader.getBoundingBox().inflate(RANGE),
                    StoryDialogueGrace::isStoryFoe)) {
                if (held.contains(mob.getUUID())) continue;
                if (mob.isNoAi()) continue;
                mob.setNoAi(true);
                mob.addTag(HELD_TAG);
                mob.getNavigation().stop();
                held.add(mob.getUUID());
            }
        }
        if (held.isEmpty()) return;
        Set<UUID> keep = new HashSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (UUID id : held) {
                Entity e = level.getEntity(id);
                if (!(e instanceof Mob mob)) continue;
                boolean near = false;
                for (ServerPlayer reader : readers) {
                    if (reader.level() == level && reader.distanceToSqr(mob) < RELEASE_RANGE * RELEASE_RANGE) {
                        near = true;
                        break;
                    }
                }
                if (near && mob.isAlive()) keep.add(id);
                else release(mob);
            }
        }
        held.retainAll(keep);
    }

    private static void release(Mob mob) {
        mob.removeTag(HELD_TAG);
        mob.setNoAi(false);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof Mob mob && mob.getTags().contains(HELD_TAG) && !held.contains(mob.getUUID())) {
            release(mob);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        // Fighting back (abilities still work with the screen open) ends the shelter.
        if (attacker instanceof ServerPlayer source && source != event.getEntity() && sheltered.contains(source.getUUID())) {
            sheltered.remove(source.getUUID());
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !isReading(player)) return;
        if (isSheltered(player)) {
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setCanceled(true);
            return;
        }
        if (attacker instanceof LivingEntity && isStoryFoe(attacker)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isSheltered(player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && isSheltered(player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        sent.remove(event.getEntity().getUUID());
        readingSince.remove(event.getEntity().getUUID());
        sheltered.remove(event.getEntity().getUUID());
    }
}
