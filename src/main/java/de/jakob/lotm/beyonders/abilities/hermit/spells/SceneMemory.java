package de.jakob.lotm.beyonders.abilities.hermit.spells;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitScenePacket;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class SceneMemory {

    private static final int SAMPLE_TICKS = 20;
    private static final int KEEP = 40;
    private static final int SHOW_SECONDS = 30;
    private static final double WATCH_RADIUS = 48;
    private static final double DEPICT_RADIUS = 12;
    private static final int MAX_GHOSTS = 48;

    private record Sample(long tick, int id, HermitScenePacket.Ghost ghost) {
    }

    private static final Map<ResourceKey<Level>, ArrayDeque<List<Sample>>> MEMORY = new HashMap<>();

    private SceneMemory() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % SAMPLE_TICKS != 0) return;
        List<ServerPlayer> warlocks = level.players().stream().filter(p -> HermitUtil.atLeast(p, 7)).toList();
        if (warlocks.isEmpty()) return;
        ArrayDeque<List<Sample>> history = MEMORY.computeIfAbsent(level.dimension(), k -> new ArrayDeque<>());
        long now = level.getGameTime();
        Set<Integer> seen = new HashSet<>();
        List<Sample> samples = new ArrayList<>();
        for (ServerPlayer warlock : warlocks) {
            AABB box = warlock.getBoundingBox().inflate(WATCH_RADIUS);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && !(e instanceof ArmorStand))) {
                if (!seen.add(e.getId())) continue;
                String type = e instanceof Player ? "player" : BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
                String name = e instanceof Player p ? p.getGameProfile().getName() : "";
                samples.add(new Sample(now, e.getId(), new HermitScenePacket.Ghost(type, e.getX(), e.getY(), e.getZ(), e.yBodyRot, 0, name)));
            }
        }
        history.addLast(samples);
        while (history.size() > KEEP) history.removeFirst();
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        MEMORY.clear();
    }

    public static boolean depict(ServerLevel level, LivingEntity caster, Vec3 at) {
        FxHandler.play(level, "hermit_scene_powder", at, 1);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2f, 1.5f);
        long now = level.getGameTime();
        List<HermitScenePacket.Ghost> ghosts = new ArrayList<>();
        Map<Integer, Integer> perEntity = new HashMap<>();
        Map<Integer, Long> lastShown = new HashMap<>();
        ArrayDeque<List<Sample>> history = MEMORY.getOrDefault(level.dimension(), new ArrayDeque<>());
        List<List<Sample>> ordered = new ArrayList<>(history);
        java.util.Collections.reverse(ordered);
        for (List<Sample> snapshot : ordered) {
            for (Sample s : snapshot) {
                long age = now - s.tick;
                if (age > SHOW_SECONDS * 20L || s.id == caster.getId()) continue;
                HermitScenePacket.Ghost g = s.ghost;
                if (at.distanceToSqr(g.x(), g.y(), g.z()) > DEPICT_RADIUS * DEPICT_RADIUS) continue;
                Long last = lastShown.get(s.id);
                if (last != null && last - s.tick < 80) continue;
                if (perEntity.merge(s.id, 1, Integer::sum) > 4) continue;
                lastShown.put(s.id, s.tick);
                ghosts.add(new HermitScenePacket.Ghost(g.type(), g.x(), g.y(), g.z(), g.yaw(), (int) age, g.name()));
                if (ghosts.size() >= MAX_GHOSTS) break;
            }
            if (ghosts.size() >= MAX_GHOSTS) break;
        }
        PacketHandler.sendToNearbyPlayers(new HermitScenePacket(at.x, at.y, at.z, ghosts), level, at, 64);
        if (ghosts.isEmpty()) HermitUtil.message(caster, "lotm.hermit.scene_empty");
        return true;
    }
}
