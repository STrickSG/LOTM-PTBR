package de.jakob.lotm.entity.goals;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.helper.subordinates.SubordinateComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class SubordinateStayGoal extends Goal {
    private static final double RETURN_DISTANCE_SQR = 2.5 * 2.5;

    private final Mob subordinate;

    public SubordinateStayGoal(Mob subordinate) {
        this.subordinate = subordinate;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        SubordinateComponent component = subordinate.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (!component.isSubordinate() || component.isFollowMode()) return false;
        return subordinate.getTarget() == null;
    }

    @Override
    public void start() {
        SubordinateComponent component = subordinate.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        if (component.getStayPos() == null) component.setStayPos(subordinate.blockPosition());
    }

    @Override
    public void tick() {
        SubordinateComponent component = subordinate.getData(ModAttachments.SUBORDINATE_COMPONENT.get());
        BlockPos post = component.getStayPos();
        if (post == null) {
            post = subordinate.blockPosition();
            component.setStayPos(post);
        }
        if (subordinate.distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5) > RETURN_DISTANCE_SQR) {
            if (subordinate.getNavigation().isDone()) {
                subordinate.getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1.0);
            }
        } else {
            subordinate.getNavigation().stop();
        }
    }
}
