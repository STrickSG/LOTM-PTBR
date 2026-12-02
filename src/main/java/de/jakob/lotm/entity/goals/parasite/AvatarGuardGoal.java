package de.jakob.lotm.entity.goals.parasite;

import de.jakob.lotm.beyonders.abilities.error.parasitism.AvatarManager;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteApi;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteHostData;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteStage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;

/**
 * Picks targets for a taken-over avatar according to its stance. Replaces every target goal the body had, so a
 * zombie avatar never goes for its owner. Defensive: whoever hurts it or its owner, and whatever the owner attacks.
 * Aggressive: also hostile creatures and players nearby. Passive: never fights.
 */
public class AvatarGuardGoal extends Goal {

    private static final double REACH = 24;
    private static final double SCAN = 16;

    private final Mob mob;
    private int cooldown;

    public AvatarGuardGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        // canUse runs every other tick; look around roughly twice a second
        if (cooldown-- > 0) return false;
        cooldown = 4;
        ParasiteHostData data = ParasiteApi.hostData(mob);
        if (data == null || !data.isDeepAvatar()) return false;

        LivingEntity current = mob.getTarget();
        if (current != null && (data.stance == ParasiteStage.Stance.PASSIVE || !valid(data.owner, current, 40))) {
            mob.setTarget(null);
        }
        if (data.stance == ParasiteStage.Stance.PASSIVE || mob.getTarget() != null) return false;

        LivingEntity pick = pick(data);
        if (pick != null) mob.setTarget(pick);
        return false;
    }

    @Nullable
    private LivingEntity pick(ParasiteHostData data) {
        if (valid(data.owner, mob.getLastHurtByMob(), REACH)) return mob.getLastHurtByMob();
        ServerPlayer owner = AvatarManager.ownerOf(mob);
        if (owner != null && owner.level() == mob.level()) {
            if (valid(data.owner, owner.getLastHurtByMob(), REACH)) return owner.getLastHurtByMob();
            if (owner.tickCount - owner.getLastHurtMobTimestamp() < 100 && valid(data.owner, owner.getLastHurtMob(), REACH)) {
                return owner.getLastHurtMob();
            }
        }
        if (data.stance != ParasiteStage.Stance.AGGRESSIVE) return null;
        UUID ownerId = data.owner;
        return mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(SCAN), entity ->
                        valid(ownerId, entity, SCAN) && (entity instanceof Enemy || entity instanceof Player
                                || (entity instanceof Mob other && AvatarManager.isFriendly(ownerId, other.getTarget()))))
                .stream()
                .min(Comparator.comparingDouble(mob::distanceToSqr))
                .orElse(null);
    }

    private boolean valid(UUID owner, @Nullable LivingEntity target, double range) {
        if (target == null || target == mob || !target.isAlive() || target.level() != mob.level()) return false;
        if (!target.canBeSeenAsEnemy() || mob.distanceToSqr(target) > range * range) return false;
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        return !AvatarManager.isFriendly(owner, target);
    }
}
