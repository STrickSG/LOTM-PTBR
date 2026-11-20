package de.jakob.lotm.entity.goals;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.UUID;

public class SubordinateTargetGoal extends TargetGoal {
    private static final int MEMORY_TICKS = 200;
    private static final double MAX_RANGE = 32.0;
    private static final double STAY_DEFEND_RANGE = 16.0;

    private final Mob subordinate;
    private UUID controllerUUID;
    private Player controller;
    private LivingEntity candidate;

    public SubordinateTargetGoal(Mob subordinate) {
        super(subordinate, false);
        this.subordinate = subordinate;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        SubordinateComponent component = subordinate.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (!component.isSubordinate() || !component.shouldAttack()) return false;
        try {
            controllerUUID = UUID.fromString(component.getControllerUUID());
        } catch (IllegalArgumentException e) {
            return false;
        }
        controller = subordinate.level().getPlayerByUUID(controllerUUID);
        if (controller != null && !controller.isAlive()) controller = null;

        LivingEntity current = subordinate.getTarget();
        if (current != null && (current.level() != subordinate.level()
                || SubordinateUtils.isFriendly(controllerUUID, controller, current))) {
            subordinate.setTarget(null);
        }

        candidate = findTarget(component.isFollowMode());
        return candidate != null && candidate != subordinate.getTarget();
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        if (candidate != null) subordinate.setTarget(candidate);
        candidate = null;
    }

    // TargetGoal#stop would clear the target this goal just handed over
    @Override
    public void stop() {
    }

    private LivingEntity findTarget(boolean following) {
        LivingEntity attacker = subordinate.getLastHurtByMob();
        if (attacker != null && subordinate.tickCount - subordinate.getLastHurtByMobTimestamp() < MEMORY_TICKS
                && isValid(attacker, MAX_RANGE)) {
            return attacker;
        }
        if (controller == null) return null;

        double range = following ? MAX_RANGE : STAY_DEFEND_RANGE;

        LivingEntity controllerAttacker = controller.getLastHurtByMob();
        if (controllerAttacker != null && controller.tickCount - controller.getLastHurtByMobTimestamp() < MEMORY_TICKS
                && isValid(controllerAttacker, range)) {
            return controllerAttacker;
        }

        if (following) {
            LivingEntity controllerTarget = controller.getLastHurtMob();
            if (controllerTarget != null && controller.tickCount - controller.getLastHurtMobTimestamp() < MEMORY_TICKS
                    && isValid(controllerTarget, range)) {
                return controllerTarget;
            }
        }
        return null;
    }

    private boolean isValid(LivingEntity target, double range) {
        if (target == subordinate || !target.isAlive() || target.isRemoved()) return false;
        if (target.level() != subordinate.level()) return false;
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        if (subordinate.distanceToSqr(target) > range * range) return false;
        return !SubordinateUtils.isFriendly(controllerUUID, controller, target);
    }
}
