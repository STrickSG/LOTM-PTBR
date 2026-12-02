package de.jakob.lotm.entity.goals.parasite;

import de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarManager;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteApi;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteHostData;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteStage;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Carries out a taken-over avatar's movement order: follow the owner, hold a spot, or walk to a spot.
 * Fights near the avatar are allowed to interrupt it; wandering is not.
 */
public class AvatarMovementGoal extends Goal {

    private static final double FOLLOW_START = 6 * 6;
    private static final double FOLLOW_STOP = 2.5 * 2.5;
    private static final double TELEPORT = 40 * 40;

    private final Mob mob;
    private int repath;

    public AvatarMovementGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Nullable
    private ParasiteHostData data() {
        ParasiteHostData data = ParasiteApi.hostData(mob);
        return data != null && data.isDeepAvatar() ? data : null;
    }

    @Nullable
    private LivingEntity owner() {
        ServerPlayer owner = AvatarManager.ownerOf(mob);
        if (owner == null || owner.level() != mob.level() || !owner.isAlive()) return null;
        ParasiteState state = ParasiteApi.state(owner);
        if (state.isHidden() || state.isSpectating()) return null;
        return owner;
    }

    private boolean fighting(double radius) {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && mob.distanceToSqr(target) < radius * radius;
    }

    private static Vec3 center(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos);
    }

    @Override
    public boolean canUse() {
        return shouldRun(false);
    }

    @Override
    public boolean canContinueToUse() {
        return shouldRun(true);
    }

    private boolean shouldRun(boolean running) {
        ParasiteHostData data = data();
        if (data == null) return false;
        if (data.movement == ParasiteStage.Movement.FOLLOW) {
            LivingEntity owner = owner();
            if (owner == null) return false;
            double distance = mob.distanceToSqr(owner);
            if (fighting(16) && distance < 32 * 32) return false;
            return distance > (running ? FOLLOW_STOP : FOLLOW_START);
        }
        if (data.anchor == null) return false;
        double distance = mob.distanceToSqr(center(data.anchor));
        if (fighting(12) && distance < 16 * 16) return false;
        // staying holds the spot even when already there, so nothing else makes it wander off
        return data.movement == ParasiteStage.Movement.STAY || distance > 2.0 * 2.0;
    }

    @Override
    public void start() {
        repath = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ParasiteHostData data = data();
        if (data == null || --repath > 0) return;
        repath = 10;

        if (data.movement == ParasiteStage.Movement.FOLLOW) {
            LivingEntity owner = owner();
            if (owner == null) return;
            mob.getLookControl().setLookAt(owner, 10f, mob.getMaxHeadXRot());
            if (mob.distanceToSqr(owner) > TELEPORT) {
                teleportNear(owner.blockPosition());
            } else {
                mob.getNavigation().moveTo(owner, 1.2);
            }
            return;
        }

        if (data.anchor == null) return;
        Vec3 anchor = center(data.anchor);
        if (mob.distanceToSqr(anchor) <= 2.0 * 2.0) {
            mob.getNavigation().stop();
            return;
        }
        if (!mob.getNavigation().moveTo(anchor.x, anchor.y, anchor.z, 1.1)) {
            // too far for one path: head towards it in steps
            Vec3 step = mob.position().add(anchor.subtract(mob.position()).normalize().scale(16));
            mob.getNavigation().moveTo(step.x, step.y, step.z, 1.1);
        }
    }

    private void teleportNear(BlockPos around) {
        for (int i = 0; i < 12; i++) {
            int dx = mob.getRandom().nextIntBetweenInclusive(-3, 3);
            int dz = mob.getRandom().nextIntBetweenInclusive(-3, 3);
            if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos pos = around.offset(dx, dy, dz);
                if (!mob.level().getBlockState(pos.below()).isSolid()) continue;
                Vec3 target = Vec3.atBottomCenterOf(pos);
                if (!mob.level().noCollision(mob, mob.getBoundingBox().move(target.subtract(mob.position())))) continue;
                mob.teleportTo(target.x, target.y, target.z);
                mob.getNavigation().stop();
                return;
            }
        }
    }
}
