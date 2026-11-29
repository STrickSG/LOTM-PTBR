package de.jakob.lotm.beyonders.abilities.red_priest.hunt;

import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.RedPriestMarkPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WeakSpots {

    public record Spot(float height, float angle, long expires) {
    }

    public static final double RANGE = 24;
    private static final int MAX_TARGETS = 6;
    private static final int SPOT_LIFETIME = 20 * 10;
    private static final int OUT_OF_VIEW_GRACE = 20 * 3;

    private static final Map<UUID, Map<Integer, Spot>> SPOTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<Integer, Long>> LAST_SEEN = new ConcurrentHashMap<>();

    private WeakSpots() {
    }

    public static double surfaceRadius(LivingEntity entity, float height) {
        return entity.getBbWidth() * (height > 0.78f ? 0.42 : 0.34) + 0.02;
    }

    public static Vec3 outward(float bodyYawDegrees, float angle) {
        double a = Math.toRadians(bodyYawDegrees) + angle;
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

    public static Vec3 position(LivingEntity entity, Vec3 feet, float bodyYawDegrees, float height, float angle) {
        Vec3 out = outward(bodyYawDegrees, angle);
        return feet.add(out.scale(surfaceRadius(entity, height))).add(0, entity.getBbHeight() * height, 0);
    }

    public static Vec3 position(LivingEntity entity, Spot spot) {
        return position(entity, entity.position(), entity.yBodyRot, spot.height(), spot.angle());
    }

    public static double tolerance(LivingEntity entity) {
        return 0.27 + 0.1 * Math.max(entity.getBbWidth(), entity.getBbHeight() * 0.4);
    }

    public static boolean rayHits(LivingEntity target, Spot spot, Vec3 eye, Vec3 dir, double maxLength) {
        Vec3 p = position(target, spot);
        Vec3 d = dir.normalize();
        double t = Mth.clamp(p.subtract(eye).dot(d), 0, maxLength);
        Vec3 closest = eye.add(d.scale(t));
        if (closest.distanceTo(p) > tolerance(target)) return false;
        return facing(target, spot, eye);
    }

    public static boolean segmentHits(LivingEntity target, Spot spot, Vec3 from, Vec3 to) {
        Vec3 p = position(target, spot);
        Vec3 seg = to.subtract(from);
        double len2 = seg.lengthSqr();
        double t = len2 < 1.0e-6 ? 0 : Mth.clamp(p.subtract(from).dot(seg) / len2, 0, 1);
        Vec3 closest = from.add(seg.scale(t));
        if (closest.distanceTo(p) > tolerance(target) * 1.25) return false;
        return facing(target, spot, from);
    }

    private static boolean facing(LivingEntity target, Spot spot, Vec3 viewer) {
        Vec3 p = position(target, spot);
        Vec3 n = outward(target.yBodyRot, spot.angle());
        Vec3 toViewer = viewer.subtract(p);
        return toViewer.lengthSqr() < 1.0e-6 || n.dot(toViewer.normalize()) > -0.15;
    }

    public static Spot get(LivingEntity caster, LivingEntity target) {
        Map<Integer, Spot> spots = SPOTS.get(caster.getUUID());
        return spots == null ? null : spots.get(target.getId());
    }

    public static void refresh(ServerPlayer caster) {
        ServerLevel level = caster.serverLevel();
        long now = level.getGameTime();
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();

        List<LivingEntity> candidates = new ArrayList<>(AbilityUtil.getNearbyEntities(caster, level, eye, RANGE));
        candidates.removeIf(e -> !e.isAlive() || e.isInvisible()
                || e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) < 0.35
                || !caster.hasLineOfSight(e));
        candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
        if (candidates.size() > MAX_TARGETS) candidates = candidates.subList(0, MAX_TARGETS);

        Map<Integer, Spot> spots = SPOTS.computeIfAbsent(caster.getUUID(), k -> new HashMap<>());
        Map<Integer, Long> seen = LAST_SEEN.computeIfAbsent(caster.getUUID(), k -> new HashMap<>());
        for (LivingEntity target : candidates) {
            seen.put(target.getId(), now);
            Spot spot = spots.get(target.getId());
            if (spot == null || spot.expires() <= now) roll(caster, target, spots, now);
        }

        Iterator<Map.Entry<Integer, Spot>> it = spots.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Spot> entry = it.next();
            Entity target = level.getEntity(entry.getKey());
            Long last = seen.get(entry.getKey());
            boolean stale = target == null || !target.isAlive() || target.distanceToSqr(caster) > RANGE * RANGE * 2.25
                    || last == null || now - last > OUT_OF_VIEW_GRACE;
            if (stale) {
                it.remove();
                seen.remove(entry.getKey());
                send(caster, RedPriestMarkPacket.WEAK_CLEAR, entry.getKey(), 0, 0, 0);
            }
        }
    }

    public static void struck(ServerPlayer caster, LivingEntity target) {
        Map<Integer, Spot> spots = SPOTS.get(caster.getUUID());
        if (spots == null) return;
        Spot old = spots.get(target.getId());
        if (old != null) send(caster, RedPriestMarkPacket.WEAK_HIT, target.getId(), old.height(), old.angle(), 12);
        roll(caster, target, spots, caster.level().getGameTime());
    }

    public static void clear(ServerPlayer caster) {
        Map<Integer, Spot> spots = SPOTS.remove(caster.getUUID());
        LAST_SEEN.remove(caster.getUUID());
        if (spots == null) return;
        for (Integer id : spots.keySet()) send(caster, RedPriestMarkPacket.WEAK_CLEAR, id, 0, 0, 0);
    }

    public static void forget(UUID caster) {
        SPOTS.remove(caster);
        LAST_SEEN.remove(caster);
    }

    private static void roll(ServerPlayer caster, LivingEntity target, Map<Integer, Spot> spots, long now) {
        RandomSource random = caster.getRandom();
        float height = switch (random.nextInt(10)) {
            case 0, 1, 2 -> 0.82f + random.nextFloat() * 0.1f;
            case 3, 4, 5, 6 -> 0.56f + random.nextFloat() * 0.18f;
            case 7, 8 -> 0.42f + random.nextFloat() * 0.1f;
            default -> 0.16f + random.nextFloat() * 0.12f;
        };
        float roll = random.nextFloat();
        float angle;
        if (roll < 0.6f) angle = (random.nextFloat() - 0.5f) * Mth.PI * 0.66f;
        else if (roll < 0.85f) angle = (random.nextBoolean() ? 1 : -1) * Mth.PI * (0.4f + random.nextFloat() * 0.25f);
        else angle = Mth.PI + (random.nextFloat() - 0.5f) * Mth.PI * 0.5f;
        Spot spot = new Spot(height, angle, now + SPOT_LIFETIME);
        spots.put(target.getId(), spot);
        send(caster, RedPriestMarkPacket.WEAK_SPOT, target.getId(), height, angle, SPOT_LIFETIME + 40);
    }

    private static void send(ServerPlayer caster, int kind, int entityId, float a, float b, int ticks) {
        PacketHandler.sendToPlayer(caster, new RedPriestMarkPacket(kind, entityId, a, b, ticks, 0L));
    }
}
