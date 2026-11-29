package de.jakob.lotm.beyonders.abilities.red_priest.hunt;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.RedPriestMarkPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CullMarks {

    private static final Map<UUID, Map<Integer, Long>> STARTS = new ConcurrentHashMap<>();

    private CullMarks() {
    }

    private static long start(LivingEntity caster, LivingEntity target) {
        Map<Integer, Long> starts = STARTS.get(caster.getUUID());
        Long start = starts == null ? null : starts.get(target.getId());
        return start != null ? start : CullTiming.defaultStart(target.getId());
    }

    public static float grade(LivingEntity caster, LivingEntity target) {
        long now = caster.level().getGameTime();
        long start = start(caster, target);
        float best = 0f;
        for (int back = 0; back <= CullTiming.LENIENCY; back++) {
            best = Math.max(best, CullTiming.closeness(now - back, start));
        }
        return best;
    }

    public static void restart(LivingEntity caster, LivingEntity target, float closeness) {
        long now = caster.level().getGameTime();
        Map<Integer, Long> starts = STARTS.computeIfAbsent(caster.getUUID(), k -> new HashMap<>());
        if (starts.size() > 128) starts.clear();
        starts.put(target.getId(), now);
        if (caster instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new RedPriestMarkPacket(RedPriestMarkPacket.CULL_RESET, target.getId(), 0, 0, 0, now));
            PacketHandler.sendToPlayer(player, new RedPriestMarkPacket(RedPriestMarkPacket.CULL_HIT, target.getId(), closeness, 0, 10, now));
        }
    }

    public static void forget(UUID caster) {
        STARTS.remove(caster);
    }
}
