package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class PrecisionAbility extends ToggleAbility {

    public static final String ID = "precision_ability";

    public PrecisionAbility(String id) {
        super(id);
        canBeShared = false;
        hasOptimalDistance = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(50f, 24f, 16f, 12f, 9f, 6f));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 5));
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        level.playSound(null, entity.blockPosition(), SoundEvents.CROSSBOW_QUICK_CHARGE_3.value(), SoundSource.PLAYERS, 0.8f, 0.8f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
    }

    public static boolean isActive(@Nullable Entity entity) {
        return entity instanceof LivingEntity living && !living.isRemoved()
                && LOTMCraft.abilityHandler.getById(ID) instanceof ToggleAbility toggle && toggle.isActiveForEntity(living);
    }

    public static double homingRadius(LivingEntity owner) {
        return 4.0 + 0.6 * Math.max(0, 5 - BeyonderData.getSequence(owner));
    }

    public static boolean steer(Entity projectile, LivingEntity owner, double maxTurnDegrees) {
        if (!(projectile.level() instanceof ServerLevel level)) return false;
        Vec3 velocity = projectile.getDeltaMovement();
        double speed = velocity.length();
        if (speed < 1.0e-3) return false;
        Vec3 dir = velocity.scale(1 / speed);
        double radius = homingRadius(owner);

        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity candidate : AbilityUtil.getNearbyEntities(owner, level, projectile.position(), radius)) {
            Vec3 to = candidate.getBoundingBox().getCenter().subtract(projectile.position());
            double dist = to.length();
            if (dist < 1.0e-3 || to.scale(1 / dist).dot(dir) < 0.2) continue;
            if (!candidate.hasLineOfSight(projectile)) continue;
            if (dist < bestScore) {
                bestScore = dist;
                best = candidate;
            }
        }
        if (best == null) return false;

        Vec3 want = best.getBoundingBox().getCenter().subtract(projectile.position()).normalize();
        double angle = Math.acos(Mth.clamp(dir.dot(want), -1, 1));
        double max = Math.toRadians(maxTurnDegrees);
        Vec3 next = angle <= max ? want : slerp(dir, want, max / angle);
        projectile.setDeltaMovement(next.scale(speed));
        projectile.hasImpulse = true;
        return true;
    }

    private static Vec3 slerp(Vec3 a, Vec3 b, double t) {
        double dot = Mth.clamp(a.dot(b), -1, 1);
        double theta = Math.acos(dot) * t;
        Vec3 rel = b.subtract(a.scale(dot));
        if (rel.lengthSqr() < 1.0e-9) return a;
        rel = rel.normalize();
        return a.scale(Math.cos(theta)).add(rel.scale(Math.sin(theta))).normalize();
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return de.jakob.lotm.entity.goals.NPCAI.hasTarget(entity);
    }
}
