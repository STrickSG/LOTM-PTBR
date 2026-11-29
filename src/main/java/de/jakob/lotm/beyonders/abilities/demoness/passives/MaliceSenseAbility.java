package de.jakob.lotm.beyonders.abilities.demoness.passives;

import de.jakob.lotm.beyonders.abilities.common.SpiritVisionAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MaliceSenseAbility extends PassiveAbility {
    public static final String ID = "malice_sense_ability";
    private static final double RANGE = 32;
    private static final Map<UUID, Set<Integer>> GLOWING = new ConcurrentHashMap<>();

    public MaliceSenseAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 8));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer sensor)) return;
        Set<Integer> glowing = GLOWING.computeIfAbsent(sensor.getUUID(), uuid -> new HashSet<>());
        Set<Integer> malicious = new HashSet<>();
        boolean emotions = sensor.tickCount % 20 < 5;
        for (LivingEntity other : serverLevel.getEntitiesOfClass(LivingEntity.class, sensor.getBoundingBox().inflate(RANGE),
                living -> living != sensor && living.isAlive() && !living.isSpectator())) {
            boolean malice = malice(other, sensor);
            if (malice) {
                malicious.add(other.getId());
                if (glowing.add(other.getId())) SpiritVisionAbility.setGlowingForPlayer(other, sensor, true);
            }
            if (!emotions || !(other instanceof Player)) continue;
            ParticleOptions emotion = malice ? ParticleTypes.ANGRY_VILLAGER
                    : other.getHealth() < other.getMaxHealth() * 0.3f ? ParticleTypes.FALLING_WATER
                    : desires(other, sensor) ? ParticleTypes.HEART : null;
            if (emotion != null) {
                serverLevel.sendParticles(sensor, emotion, true, other.getX(), other.getY() + other.getBbHeight() + 0.4, other.getZ(), 1, 0.15, 0.05, 0.15, 0);
            }
        }
        glowing.removeIf(id -> {
            if (malicious.contains(id)) return false;
            Entity gone = serverLevel.getEntity(id);
            if (gone != null) SpiritVisionAbility.setGlowingForPlayer(gone, sensor, false);
            return true;
        });
    }

    private static boolean malice(LivingEntity other, LivingEntity sensor) {
        if (other instanceof Mob mob && mob.getTarget() == sensor) return true;
        if (other.getLastHurtMob() == sensor && other.tickCount - other.getLastHurtMobTimestamp() < 20 * 15) return true;
        return sensor.getLastHurtByMob() == other && sensor.tickCount - sensor.getLastHurtByMobTimestamp() < 20 * 15;
    }

    private static boolean desires(LivingEntity other, LivingEntity sensor) {
        Vec3 toSensor = sensor.getEyePosition().subtract(other.getEyePosition());
        double distance = toSensor.length();
        if (distance > 16 || distance < 1.0E-3) return false;
        return other.getLookAngle().dot(toSensor.scale(1 / distance)) > 0.97 && other.hasLineOfSight(sensor);
    }
}
