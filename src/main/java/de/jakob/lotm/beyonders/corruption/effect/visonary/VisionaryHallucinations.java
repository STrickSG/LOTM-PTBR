package de.jakob.lotm.beyonders.corruption.effect.visonary;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class VisionaryHallucinations {

    private static final double HEARING_RANGE = 100;
    private static final double MAX_RADIUS = 5, MIN_RADIUS = 2.5;
    private static final double HIT_REACH = 4.0, HIT_FORGIVENESS = 0.3;
    private static final int LIFETIME_TICKS = 20 * 600;
    private static final float DREAM_WOVEN_CHANCE = 0.20f;
    private static final float PLAYER_CHANCE = 0.8f;
    private static final int MAX_ACTIVE = 3;
    private static final int MAX_LINES_PER_SPEAKER = 20;
    private static final int UPDATE_INTERVAL = 2;
    private static final double SPEED_PER_TICK = 0.12;

    private static final class Hallucination {
        BeyonderNPCEntity ghost;
        int id;
        Vec3 pos;
        Vec3 target;
        long expiresAt;
        boolean dreamWoven;
        @Nullable UUID imitates;
        String name = "";
        long nextLineAt;
        int retarget;
    }

    private static final Map<UUID, List<Hallucination>> active = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<UUID, List<String>>> heard = new ConcurrentHashMap<>();   // listener -> speaker -> lines
    private static final Map<UUID, Set<UUID>> interacted = new ConcurrentHashMap<>();             // listener -> people met
    private static final Map<UUID, String> names = EntityCleanup.track(new ConcurrentHashMap<>());
    private VisionaryHallucinations() {}
    private static boolean afflicted(ServerPlayer player) {
        return CorruptionEffects.hasAtLeast(player, "visionary", CorruptionTier.MAJOR);
    }
    //memory

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer speaker = event.getPlayer();
        String line = event.getMessage().getString();
        names.put(speaker.getUUID(), speaker.getName().getString());
        for (ServerPlayer listener : speaker.server.getPlayerList().getPlayers()) {
            if (listener == speaker || !afflicted(listener)) continue;
            if (listener.level() != speaker.level() || listener.distanceTo(speaker) > HEARING_RANGE) continue;
            interacted.computeIfAbsent(listener.getUUID(), k -> ConcurrentHashMap.newKeySet()).add(speaker.getUUID());
            List<String> lines = heard.computeIfAbsent(listener.getUUID(), k -> new HashMap<>()).computeIfAbsent(speaker.getUUID(), k -> new ArrayList<>());
            lines.add(line);
            if (lines.size() > MAX_LINES_PER_SPEAKER) lines.remove(0);
        }
    }

    @SubscribeEvent
    public static void onHit(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker) || attacker == victim) return;
        names.put(victim.getUUID(), victim.getName().getString());
        names.put(attacker.getUUID(), attacker.getName().getString());
        if (afflicted(victim)) interacted.computeIfAbsent(victim.getUUID(), k -> ConcurrentHashMap.newKeySet()).add(attacker.getUUID());
        if (afflicted(attacker)) interacted.computeIfAbsent(attacker.getUUID(), k -> ConcurrentHashMap.newKeySet()).add(victim.getUUID());
    }
    //spawning
    public static void spawn(ServerPlayer player) {
        List<Hallucination> list = active.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());
        if (list.size() >= MAX_ACTIVE) return;
        ServerLevel level = player.serverLevel();
        RandomSource random = level.random;
        UUID imitates = null;
        Set<UUID> met = interacted.get(player.getUUID());
        if (met != null && !met.isEmpty() && random.nextFloat() < PLAYER_CHANCE) {
            imitates = new ArrayList<>(met).get(random.nextInt(met.size()));
        }
        BeyonderNPCEntity ghost = createNpc(level, player, imitates, false);
        Vec3 spot = null;
        for (int attempt = 0; attempt < 12 && spot == null; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = MIN_RADIUS + random.nextDouble() * (MAX_RADIUS - MIN_RADIUS);
            spot = standable(level, ghost, player.getX() + Math.cos(angle) * radius, player.getY(), player.getZ() + Math.sin(angle) * radius);
        }
        if (spot == null) return;
        ghost.setPos(spot);
        Hallucination h = new Hallucination();
        h.ghost = ghost;
        h.id = ghost.getId();
        h.pos = spot;
        h.expiresAt = level.getGameTime() + LIFETIME_TICKS;
        h.dreamWoven = random.nextFloat() < DREAM_WOVEN_CHANCE;
        h.imitates = imitates;
        h.name = imitates != null ? names.getOrDefault(imitates, "") : "";
        h.nextLineAt = level.getGameTime() + 20L * (10 + random.nextInt(20));
        player.connection.send(new ClientboundAddEntityPacket(h.id, ghost.getUUID(), spot.x, spot.y, spot.z, 0f, player.getYRot() + 180f, ModEntities.BEYONDER_NPC.get(), 0, Vec3.ZERO, 0));
        List<SynchedEntityData.DataValue<?>> data = ghost.getEntityData().getNonDefaultValues();
        if (data != null) player.connection.send(new ClientboundSetEntityDataPacket(h.id, data));
        list.add(h);
    }
    private static BeyonderNPCEntity createNpc(ServerLevel level, ServerPlayer viewer, @Nullable UUID imitates, boolean hostile) {
        BeyonderNPCEntity npc;
        if (imitates != null) {
            ServerPlayer online = viewer.server.getPlayerList().getPlayer(imitates);
            String pathway = online != null ? BeyonderData.getPathway(online, true) : BeyonderData.getPathway(viewer, true);
            int sequence = online != null ? BeyonderData.getSequence(online, false, true) : BeyonderData.getSequence(viewer, false, true);
            npc = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, hostile, "", pathway, sequence, false, false);
            npc.setTargetPlayerUUID(imitates);                              // wears their skin
            String name = names.getOrDefault(imitates, "");
            if (!name.isEmpty()) {
                npc.setCustomName(Component.literal(name));
                npc.setCustomNameVisible(true);
            }
        }
        else npc = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), level, hostile);
        npc.setQuestId("");
        npc.getPersistentData().putBoolean("Initialized", true);
        return npc;
    }
    //per tick
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<Hallucination> list = active.get(player.getUUID());
        if (list == null || list.isEmpty()) return;
        if (!afflicted(player) || player.isDeadOrDying()) {
            clear(player);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        boolean swung = player.swinging && player.swingTime == 0;
        Vec3 eye = player.getEyePosition();
        Vec3 reach = eye.add(player.getLookAngle().scale(HIT_REACH));
        for (Iterator<Hallucination> it = list.iterator(); it.hasNext(); ) {
            Hallucination h = it.next();
            if (now >= h.expiresAt || h.ghost.level() != level) {
                player.connection.send(new ClientboundRemoveEntitiesPacket(h.id));
                it.remove();
                continue;
            }
            AABB box = h.ghost.getBoundingBox().inflate(HIT_FORGIVENESS);
            if (swung && box.clip(eye, reach).isPresent()) {
                player.connection.send(new ClientboundRemoveEntitiesPacket(h.id));
                it.remove();
                if (h.dreamWoven) makeReal(level, player, h);
                continue;
            }
            if (player.tickCount % UPDATE_INTERVAL == 0) move(level, player, h);
            speak(player, h, now);
        }
    }
    private static void move(ServerLevel level, ServerPlayer player, Hallucination h) {
        RandomSource random = level.random;
        double distance = Math.sqrt(Math.pow(h.pos.x - player.getX(), 2) + Math.pow(h.pos.z - player.getZ(), 2));
        if (distance > MAX_RADIUS || h.target == null || --h.retarget <= 0) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = MIN_RADIUS + random.nextDouble() * (MAX_RADIUS - MIN_RADIUS - 0.5);
            h.target = new Vec3(player.getX() + Math.cos(angle) * radius, player.getY(), player.getZ() + Math.sin(angle) * radius);
            h.retarget = 30 + random.nextInt(40);
        }
        Vec3 toTarget = new Vec3(h.target.x - h.pos.x, 0, h.target.z - h.pos.z);
        double step = SPEED_PER_TICK * UPDATE_INTERVAL;
        if (toTarget.length() > step) {
            Vec3 next = h.pos.add(toTarget.normalize().scale(step));
            Vec3 ground = standable(level, h.ghost, next.x, player.getY(), next.z);
            if (ground != null) h.pos = ground;
            else h.retarget = 0;
        }
        h.ghost.setPos(h.pos);
        Vec3 look = player.getEyePosition().subtract(h.pos.add(0, 1.6, 0));
        float yaw = (float) (Mth.atan2(look.z, look.x) * (180.0 / Math.PI)) - 90f;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * (180.0 / Math.PI));
        h.ghost.setYRot(yaw);
        h.ghost.setXRot(pitch);
        h.ghost.setYHeadRot(yaw);
        player.connection.send(new ClientboundTeleportEntityPacket(h.ghost));
        player.connection.send(new ClientboundRotateHeadPacket(h.ghost, (byte) Mth.floor(yaw * 256.0f / 360.0f)));
    }

    private static void speak(ServerPlayer player, Hallucination h, long now) {
        if (h.imitates == null || now < h.nextLineAt) return;
        h.nextLineAt = now + 20L * (20 + player.getRandom().nextInt(40));
        Map<UUID, List<String>> byPerson = heard.get(player.getUUID());
        List<String> lines = byPerson == null ? null : byPerson.get(h.imitates);
        if (lines == null || lines.isEmpty()) return;
        String line = lines.get(player.getRandom().nextInt(lines.size()));
        AbilityUtil.sendActionBar(player, Component.translatable("chat.type.text", Component.literal(h.name), Component.literal(line)));
    }
    private static void makeReal(ServerLevel level, ServerPlayer player, Hallucination h) {
        BeyonderNPCEntity real = createNpc(level, player, h.imitates, true);
        real.setShouldDrop(false);
        real.moveTo(h.pos.x, h.pos.y, h.pos.z, h.ghost.getYRot(), 0);
        real.setPersistenceRequired();
        level.addFreshEntity(real);
        real.setHealth(real.getMaxHealth());
        real.setTarget(player);
    }
    //ground / cleanup
    @Nullable
    private static Vec3 standable(ServerLevel level, BeyonderNPCEntity ghost, double x, double y, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        for (int dy : new int[]{0, 1, -1, 2, -2}) {
            BlockPos feet = new BlockPos(bx, Mth.floor(y) + dy, bz);
            if (!level.hasChunkAt(feet)) return null;
            BlockPos below = feet.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) continue;
            if (!level.getFluidState(feet).isEmpty()) continue;
            Vec3 candidate = new Vec3(x, feet.getY(), z);
            ghost.setPos(candidate);
            if (level.noCollision(ghost)) return candidate;
        }
        return null;
    }
    public static void clear(ServerPlayer player) {
        List<Hallucination> list = active.remove(player.getUUID());
        if (list == null || list.isEmpty()) return;
        player.connection.send(new ClientboundRemoveEntitiesPacket(list.stream().mapToInt(h -> h.id).toArray()));
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        active.remove(event.getEntity().getUUID());
    }
}