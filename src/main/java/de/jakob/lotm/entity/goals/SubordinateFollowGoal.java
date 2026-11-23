package de.jakob.lotm.entity.goals;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import java.util.EnumSet;
import java.util.UUID;

public class SubordinateFollowGoal extends Goal {
    private static final double START_DISTANCE = 8.0;
    private static final double STOP_DISTANCE = 3.0;
    private static final double TELEPORT_DISTANCE = 24.0;

    private final Mob subordinate;
    private Player controller;
    private int recalcPathCooldown;

    public SubordinateFollowGoal(Mob subordinate) {
        this.subordinate = subordinate;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!findController() || !isFollowing()) return false;
        return subordinate.distanceToSqr(controller) > START_DISTANCE * START_DISTANCE;
    }

    @Override
    public boolean canContinueToUse() {
        if (!findController() || !isFollowing()) return false;
        return subordinate.distanceToSqr(controller) > STOP_DISTANCE * STOP_DISTANCE;
    }

    @Override
    public void start() {
        recalcPathCooldown = 0;
    }

    @Override
    public void stop() {
        controller = null;
        subordinate.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (controller == null) return;
        subordinate.getLookControl().setLookAt(controller, 10.0F, subordinate.getMaxHeadXRot());
        if (--recalcPathCooldown > 0) return;
        recalcPathCooldown = adjustedTickDelay(10);

        if (subordinate.isLeashed() || subordinate.isPassenger()) return;
        if (subordinate.distanceToSqr(controller) > TELEPORT_DISTANCE * TELEPORT_DISTANCE && tryTeleportNearController()) {
            return;
        }
        subordinate.getNavigation().moveTo(controller, 1.1);
    }

    private boolean isFollowing() {
        SubordinateComponent component = subordinate.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        return component.isFollowMode() && subordinate.getTarget() == null;
    }

    private boolean tryTeleportNearController() {
        BlockPos base = controller.blockPosition();
        for (int attempt = 0; attempt < 10; attempt++) {
            int dx = subordinate.getRandom().nextIntBetweenInclusive(-3, 3);
            int dy = subordinate.getRandom().nextIntBetweenInclusive(-1, 1);
            int dz = subordinate.getRandom().nextIntBetweenInclusive(-3, 3);
            if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
            BlockPos target = base.offset(dx, dy, dz);
            if (!canStandAt(target)) continue;
            subordinate.moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, subordinate.getYRot(), subordinate.getXRot());
            subordinate.getNavigation().stop();
            return true;
        }
        return false;
    }

    private boolean canStandAt(BlockPos pos) {
        if (!subordinate.isNoGravity()) {
            PathType type = WalkNodeEvaluator.getPathTypeStatic(subordinate, pos);
            if (type != PathType.WALKABLE) return false;
        }
        BlockPos offset = pos.subtract(subordinate.blockPosition());
        return subordinate.level().noCollision(subordinate, subordinate.getBoundingBox().move(offset));
    }

    private boolean findController() {
        SubordinateComponent component = subordinate.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (!component.isSubordinate()) return false;
        try {
            controller = subordinate.level().getPlayerByUUID(UUID.fromString(component.getControllerUUID()));
        } catch (IllegalArgumentException e) {
            controller = null;
        }
        return controller != null && controller.isAlive() && !controller.isSpectator();
    }
}
