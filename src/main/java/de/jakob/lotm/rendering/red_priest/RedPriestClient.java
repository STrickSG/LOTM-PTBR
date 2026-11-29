package de.jakob.lotm.rendering.red_priest;

import de.jakob.lotm.beyonders.abilities.red_priest.CullAbility;
import de.jakob.lotm.network.packets.toClient.RedPriestMarkPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RedPriestClient {

    public record Spot(float height, float angle, long expires) {
    }

    public record Flash(int entityId, float a, float b, long start) {
    }

    public static final int CULL_MEMORY = 60;

    static final Map<Integer, Spot> WEAK_SPOTS = new HashMap<>();
    static final List<Flash> WEAK_HITS = new ArrayList<>();
    static final Map<Integer, Long> CULL_STARTS = new HashMap<>();
    static final List<Flash> CULL_HITS = new ArrayList<>();
    static final Map<Integer, Long> LAST_SEEN = new HashMap<>();
    static final Map<Integer, Boolean> VISIBLE = new HashMap<>();
    static int warTarget = -1;
    static long warTargetUntil;

    private RedPriestClient() {
    }

    private static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }

    public static void apply(RedPriestMarkPacket packet) {
        long now = now();
        switch (packet.kind()) {
            case RedPriestMarkPacket.WEAK_SPOT -> WEAK_SPOTS.put(packet.entityId(), new Spot(packet.a(), packet.b(), now + packet.ticks()));
            case RedPriestMarkPacket.WEAK_CLEAR -> WEAK_SPOTS.remove(packet.entityId());
            case RedPriestMarkPacket.WEAK_HIT -> WEAK_HITS.add(new Flash(packet.entityId(), packet.a(), packet.b(), now));
            case RedPriestMarkPacket.CULL_RESET -> CULL_STARTS.put(packet.entityId(), packet.time());
            case RedPriestMarkPacket.CULL_HIT -> CULL_HITS.add(new Flash(packet.entityId(), packet.a(), 0, now));
            case RedPriestMarkPacket.WAR_TARGET -> {
                warTarget = packet.ticks() > 0 ? packet.entityId() : -1;
                warTargetUntil = now + packet.ticks();
            }
            default -> {
            }
        }
    }

    public static void clear() {
        WEAK_SPOTS.clear();
        WEAK_HITS.clear();
        CULL_STARTS.clear();
        CULL_HITS.clear();
        LAST_SEEN.clear();
        VISIBLE.clear();
        warTarget = -1;
    }

    public static long cullStart(int entityId) {
        Long start = CULL_STARTS.get(entityId);
        return start != null ? start : de.jakob.lotm.beyonders.abilities.red_priest.hunt.CullTiming.defaultStart(entityId);
    }

    public static boolean isWarTarget(Entity entity) {
        return warTarget >= 0 && entity.getId() == warTarget && warTargetUntil >= now();
    }

    public static boolean rememberedBehindWall(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !CullAbility.isActive(mc.player)) return false;
        Long seen = LAST_SEEN.get(entity.getId());
        return seen != null && !VISIBLE.getOrDefault(entity.getId(), false) && now() - seen <= CULL_MEMORY;
    }

    @Nullable
    public static Integer glowColor(Entity entity) {
        if (isWarTarget(entity)) return 0xFF2A2A;
        if (rememberedBehindWall(entity)) return 0xB3261E;
        return null;
    }
}
