package de.jakob.lotm.beyonders.corruption.effect;

import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public final class CorruptionStatus {

    private record Timed(long until, int ceiling) {}

    private static final Map<UUID, Timed> soothed = new ConcurrentHashMap<>();
    private static final Map<UUID, Timed> boosted = new ConcurrentHashMap<>();
    private static final Map<UUID, Timed> weakened = new ConcurrentHashMap<>();
    private static final Map<UUID, Timed> surged = new ConcurrentHashMap<>();

    private CorruptionStatus() {}

    private static void put(Map<UUID, Timed> map, LivingEntity entity, int ticks, int ceiling) {map.put(entity.getUUID(), new Timed(entity.level().getGameTime() + ticks, ceiling));}

    private static Timed active(Map<UUID, Timed> map, LivingEntity entity) {
        Timed t = map.get(entity.getUUID());
        return t != null && entity.level().getGameTime() < t.until() ? t : null;
    }
    public static void soothe(LivingEntity target, int ticks, int ceilingLevel) { put(soothed, target, ticks, ceilingLevel); }
    public static void boost(LivingEntity target, int ticks) { put(boosted, target, ticks, 0); }
    public static void weaken(LivingEntity target, int ticks, int ceilingLevel) { put(weakened, target, ticks, ceilingLevel); }
    public static void surge(LivingEntity target, int ticks) { put(surged, target, ticks, 0); }
    public static boolean isSurged(LivingEntity entity) { return active(surged, entity) != null; }
    public static boolean isSoothed(LivingEntity entity, CorruptionTier tier) {
        Timed t = active(soothed, entity);
        return t != null && tier != CorruptionTier.COMPLETE && tier.level() <= t.ceiling();
    }
    public static CorruptionTier effectiveTier(LivingEntity entity, CorruptionTier tier) {
        if (tier == CorruptionTier.NONE || tier == CorruptionTier.COMPLETE) return tier;
        int level = tier.level();
        Timed weak = active(weakened, entity);
        if (weak != null && level <= weak.ceiling()) level--;
        if (active(boosted, entity) != null) level++;
        if (active(surged, entity) != null) level = CorruptionTier.MAJOR.level();
        return CorruptionTier.fromLevel(Math.max(0, Math.min(CorruptionTier.MAJOR.level(), level)));
    }
    public static void apocalypse(LivingEntity caster, double radius) {
        if (!(caster.level() instanceof ServerLevel level)) return;
        for (ServerPlayer target : level.players()) {
            if (target == caster || target.distanceTo(caster) > radius || AllyUtil.areAllies(caster, target)) continue;
            String worst = null;
            int worstLevel = 0;
            for (Map.Entry<String, CorruptionTier> e : CorruptionManager.get(target).getPermanent().entrySet()) {
                if (e.getValue().level() > worstLevel) { worstLevel = e.getValue().level(); worst = e.getKey(); }
            }
            if (worst == null) continue;
            if (CorruptionDeathHandler.getSurvivableTier(BeyonderData.getSequence(target, false, true)).level() < CorruptionTier.MAJOR.level()) {
                CorruptionDeathHandler.killByCorruption(target, worst);
            } else {
                surge(target, 20 * 30);
            }
        }
    }
}