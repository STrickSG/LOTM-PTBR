package de.jakob.lotm.entity.goals;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

public final class NPCAI {

    public static final float DANGER_HEALTH = 0.35f;

    private NPCAI() {}


    public static LivingEntity target(LivingEntity entity) {
        if (!(entity instanceof Mob mob)) return null;
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() ? target : null;
    }

    public static boolean hasTarget(LivingEntity entity) {
        return target(entity) != null;
    }

    public static double distance(LivingEntity entity) {
        LivingEntity target = target(entity);
        return target == null ? Double.MAX_VALUE : entity.distanceTo(target);
    }

    public static boolean within(LivingEntity entity, double max) {
        return distance(entity) <= max;
    }

    public static boolean inRange(LivingEntity entity, double min, double max) {
        double distance = distance(entity);
        return distance >= min && distance <= max;
    }

    public static boolean canSee(LivingEntity entity) {
        LivingEntity target = target(entity);
        return target != null && entity.hasLineOfSight(target);
    }

    public static boolean attack(LivingEntity entity, double range) {
        return within(entity, range) && canSee(entity);
    }

    public static boolean aoe(LivingEntity entity, double radius) {
        return within(entity, radius);
    }

    public static boolean debuff(LivingEntity entity, double range, Holder<MobEffect> effect) {
        LivingEntity target = target(entity);
        return target != null && entity.distanceTo(target) <= range && !target.hasEffect(effect);
    }


    public static float health(LivingEntity entity) {
        return entity.getMaxHealth() <= 0 ? 0 : entity.getHealth() / entity.getMaxHealth();
    }

    public static float targetHealth(LivingEntity entity) {
        LivingEntity target = target(entity);
        return target == null ? 1f : health(target);
    }

    public static boolean inDanger(LivingEntity entity) {
        return health(entity) < DANGER_HEALTH;
    }

    public static boolean recentlyHurt(LivingEntity entity, int ticks) {
        return entity.getLastHurtByMob() != null && entity.tickCount - entity.getLastHurtByMobTimestamp() <= ticks;
    }

    public static boolean hasHarmfulEffect(LivingEntity entity) {
        return entity.isOnFire() || entity.getActiveEffects().stream()
                .anyMatch(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL);
    }

    public static boolean targetHasBeneficialEffect(LivingEntity entity) {
        LivingEntity target = target(entity);
        return target != null && target.getActiveEffects().stream()
                .anyMatch(e -> e.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL);
    }

    public static boolean targetHas(LivingEntity entity, Holder<MobEffect> effect) {
        LivingEntity target = target(entity);
        return target != null && target.hasEffect(effect);
    }


    public static int enemiesNear(LivingEntity entity, double radius) {
        if (!(entity.level() instanceof ServerLevel level)) return 0;
        LivingEntity target = target(entity);
        return (int) AbilityUtil.getNearbyEntities(entity, level, entity.position(), radius).stream()
                .filter(e -> e == target || isHostileTo(e, entity))
                .filter(e -> AbilityUtil.mayDamage(entity, e))
                .count();
    }

    public static int enemiesNearTarget(LivingEntity entity, double radius) {
        LivingEntity target = target(entity);
        if (target == null || !(entity.level() instanceof ServerLevel level)) return 0;
        return 1 + (int) AbilityUtil.getNearbyEntities(target, level, target.position(), radius).stream()
                .filter(e -> e != entity && isHostileTo(e, entity))
                .filter(e -> AbilityUtil.mayDamage(entity, e))
                .count();
    }

    public static boolean outnumbered(LivingEntity entity) {
        return enemiesNear(entity, 16) >= 2;
    }

    private static boolean isHostileTo(LivingEntity other, LivingEntity entity) {
        if (other instanceof Mob mob && mob.getTarget() == entity) return true;
        if (other.getLastHurtMob() == entity && other.tickCount - other.getLastHurtMobTimestamp() < 200) return true;
        return entity instanceof Mob mob && mob.getTarget() == other;
    }


    public static boolean targetIsBeyonder(LivingEntity entity) {
        LivingEntity target = target(entity);
        return target != null && BeyonderData.isBeyonder(target);
    }

    public static boolean targetStronger(LivingEntity entity) {
        LivingEntity target = target(entity);
        return target != null && AbilityUtil.isTargetSignificantlyStronger(entity, target);
    }

    public static boolean targetWeaker(LivingEntity entity) {
        LivingEntity target = target(entity);
        return target != null && AbilityUtil.isTargetSignificantlyWeaker(entity, target);
    }

    public static boolean worthy(LivingEntity entity) {
        LivingEntity target = target(entity);
        if (target == null) return false;
        if (health(entity) < 0.5f || enemiesNear(entity, 16) >= 3) return true;
        if (target.getMaxHealth() >= 60) return true;
        return (target instanceof Player || BeyonderData.isBeyonder(target)) && !targetWeaker(entity);
    }

    public static boolean worthy(LivingEntity entity, double range) {
        return within(entity, range) && worthy(entity);
    }

    public static boolean shouldEscape(LivingEntity entity) {
        if (!hasTarget(entity)) return false;
        float health = health(entity);
        if (health < 0.25f) return true;
        if (health < 0.5f && (targetStronger(entity) || outnumbered(entity))) return true;
        return false;
    }

    public static boolean targetAirborne(LivingEntity entity) {
        LivingEntity target = target(entity);
        return target != null && !target.onGround() && !target.isInWater() && AbilityUtil.distanceToGround(target.level(), target) > 2.5;
    }

    public static double castRange(LivingEntity entity) {
        int sequence = Math.clamp(BeyonderData.getSequence(entity), 0, 9);
        return Math.clamp(1L << (9 - sequence), 10, 200);
    }


    public static boolean chance(LivingEntity entity, float probability) {
        return entity.getRandom().nextFloat() < probability;
    }
}
