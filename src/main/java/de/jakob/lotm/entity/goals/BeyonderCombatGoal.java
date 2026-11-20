package de.jakob.lotm.entity.goals;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

public class BeyonderCombatGoal extends Goal {

    private static final Map<String, Float> MELEE_AFFINITY = Map.ofEntries(
            Map.entry("twilight_giant", 1.0f),
            Map.entry("red_priest", 0.8f),
            Map.entry("tyrant", 0.55f),
            Map.entry("abyss", 0.5f),
            Map.entry("hanged_man", 0.45f),
            Map.entry("black_emperor", 0.35f),
            Map.entry("sun", 0.35f),
            Map.entry("death", 0.25f),
            Map.entry("demoness", 0.25f),
            Map.entry("justiciar", 0.3f),
            Map.entry("mother", 0.15f),
            Map.entry("darkness", 0.2f),
            Map.entry("fool", 0.2f),
            Map.entry("door", 0.1f),
            Map.entry("error", 0.2f),
            Map.entry("visionary", 0.15f),
            Map.entry("wheel_of_fortune", 0.15f)
    );

    private static final double MELEE_DISTANCE = 1.8;
    private static final int PLAN_INTERVAL = 20;

    private final PathfinderMob mob;
    private final double speed;

    private int planTimer = 0;
    private double preferredDistance = 8;
    private boolean wantsMelee = false;

    private int attackCooldown = 0;
    private int leapCooldown = 0;
    private int pathCooldown = 0;
    private int dodgeCooldown = 0;
    private int noSightTicks = 0;

    private boolean strafeClockwise;
    private boolean strafeBackwards;
    private int strafeTicks = 0;
    private int lastHurtTime = 0;

    public BeyonderCombatGoal(PathfinderMob mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return NPCAI.hasTarget(mob);
    }

    @Override
    public boolean canContinueToUse() {
        return NPCAI.hasTarget(mob);
    }

    @Override
    public void start() {
        planTimer = 0;
        strafeClockwise = mob.getRandom().nextBoolean();
        mob.setAggressive(true);
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        mob.setSprinting(false);
        mob.getNavigation().stop();
        mob.getMoveControl().strafe(0, 0);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = NPCAI.target(mob);
        if (target == null) return;

        if (attackCooldown > 0) attackCooldown--;
        if (leapCooldown > 0) leapCooldown--;
        if (pathCooldown > 0) pathCooldown--;
        if (dodgeCooldown > 0) dodgeCooldown--;

        if (--planTimer <= 0) {
            plan(target);
            planTimer = PLAN_INTERVAL;
        }

        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        double distance = mob.distanceTo(target);
        boolean canSee = mob.getSensing().hasLineOfSight(target);
        noSightTicks = canSee ? 0 : noSightTicks + 1;

        boolean justHurt = mob.hurtTime > 0 && mob.hurtTime != lastHurtTime && mob.hurtTime >= 9;
        lastHurtTime = mob.hurtTime;

        if (!canSee && noSightTicks > 15) {
            chase(target, distance);
        } else if (wantsMelee) {
            fightUpClose(target, distance, canSee);
        } else {
            keepDistance(target, distance, justHurt);
        }

        tryMelee(target, distance, canSee);
    }

    private void plan(LivingEntity target) {
        String pathway = BeyonderData.getPathway(mob);
        float affinity = MELEE_AFFINITY.getOrDefault(pathway, 0.3f);
        boolean canPunch = mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE);

        double weighted = 0;
        double weights = 0;
        List<Ability> abilities = AbilityUseGoal.getUsableAbilities(mob);
        for (Ability ability : abilities) {
            if (!ability.hasOptimalDistance || ability instanceof ToggleAbility) continue;
            if (!ability.canUse(mob)) continue;
            double weight = 1.0 + (9 - Math.clamp(ability.lowestSequenceUsable(), 0, 9)) * 0.15;
            weighted += ability.optimalDistance * weight;
            weights += weight;
        }

        float health = NPCAI.health(mob);
        boolean losing = health < 0.3f && !NPCAI.targetWeaker(mob);

        if (weights > 0) {
            preferredDistance = Math.clamp(weighted / weights, 2.5, 20.0);
            wantsMelee = canPunch && preferredDistance <= 4.0 && !losing;
        } else {
            wantsMelee = canPunch && !losing && mob.getRandom().nextFloat() < Math.max(affinity, 0.2f) + 0.3f;
            preferredDistance = wantsMelee ? MELEE_DISTANCE : 10.0;
        }

        if (!wantsMelee && canPunch && !losing && mob.getRandom().nextFloat() < affinity * 0.5f) {
            wantsMelee = true;
            preferredDistance = MELEE_DISTANCE;
        }

        if (losing) {
            preferredDistance = Math.max(preferredDistance, 14.0);
        }
    }

    private void chase(LivingEntity target, double distance) {
        mob.getMoveControl().strafe(0, 0);
        if (pathCooldown <= 0 || mob.getNavigation().isDone()) {
            mob.getNavigation().moveTo(target, distance > 12 ? speed * 1.25 : speed);
            pathCooldown = 10;
        }
        mob.setSprinting(distance > 12);
    }

    private void fightUpClose(LivingEntity target, double distance, boolean canSee) {
        mob.getMoveControl().strafe(0, 0);
        if (distance > MELEE_DISTANCE) {
            if (pathCooldown <= 0 || mob.getNavigation().isDone()) {
                mob.getNavigation().moveTo(target, distance > 6 ? speed * 1.3 : speed * 1.1);
                pathCooldown = 5;
            }
            mob.setSprinting(distance > 6);

            if (canSee && leapCooldown <= 0 && mob.onGround() && distance > 3.5 && distance < 9
                    && Math.abs(target.getY() - mob.getY()) < 2.5) {
                Vec3 dir = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
                mob.setDeltaMovement(mob.getDeltaMovement().add(dir.scale(0.75)).add(0, 0.42, 0));
                mob.hasImpulse = true;
                leapCooldown = 60 + mob.getRandom().nextInt(40);
            }
        } else {
            mob.getNavigation().stop();
            mob.setSprinting(false);
        }
    }

    private void keepDistance(LivingEntity target, double distance, boolean justHurt) {
        double tolerance = Math.max(1.5, preferredDistance * 0.25);
        mob.setSprinting(false);

        if (distance > preferredDistance + tolerance) {
            mob.getMoveControl().strafe(0, 0);
            if (pathCooldown <= 0 || mob.getNavigation().isDone()) {
                mob.getNavigation().moveTo(target, distance > preferredDistance + 10 ? speed * 1.25 : speed);
                pathCooldown = 10;
            }
            mob.setSprinting(distance > preferredDistance + 10);
            return;
        }

        if (distance < preferredDistance - tolerance) {
            if (pathCooldown <= 0 || mob.getNavigation().isDone()) {
                Vec3 away = DefaultRandomPos.getPosAway(mob, (int) Math.ceil(preferredDistance - distance) + 4, 4, target.position());
                if (away != null && away.distanceToSqr(target.position()) > mob.distanceToSqr(target)) {
                    mob.getNavigation().moveTo(away.x, away.y, away.z, speed * 1.2);
                    pathCooldown = 15;
                    return;
                }
            }
            if (!mob.getNavigation().isDone()) return;
            strafeBackwards = true;
        } else {
            strafeBackwards = false;
        }

        mob.getNavigation().stop();
        strafeTicks++;
        if (justHurt || mob.horizontalCollision || (strafeTicks >= 20 && mob.getRandom().nextFloat() < 0.04f)) {
            strafeClockwise = !strafeClockwise;
            strafeTicks = 0;
        }

        if (justHurt && dodgeCooldown <= 0 && mob.onGround() && mob.getRandom().nextFloat() < 0.4f) {
            Vec3 toTarget = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
            Vec3 side = new Vec3(-toTarget.z, 0, toTarget.x).scale(strafeClockwise ? 0.55 : -0.55);
            mob.setDeltaMovement(mob.getDeltaMovement().add(side).add(0, 0.3, 0));
            mob.hasImpulse = true;
            dodgeCooldown = 50 + mob.getRandom().nextInt(30);
        }

        mob.getMoveControl().strafe(strafeBackwards ? -0.5f : 0f, strafeClockwise ? 0.5f : -0.5f);
    }

    private void tryMelee(LivingEntity target, double distance, boolean canSee) {
        if (attackCooldown > 0 || !canSee || !mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) return;
        if (!mob.isWithinMeleeAttackRange(target)) return;

        if (!wantsMelee && (distance > 2.2 || mob.getRandom().nextFloat() > 0.35f)) {
            attackCooldown = 10;
            return;
        }

        mob.swing(InteractionHand.MAIN_HAND);
        mob.doHurtTarget(target);
        attackCooldown = wantsMelee ? 16 + mob.getRandom().nextInt(6) : 30;
    }
}
