package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

public abstract class HangedManSummonEntity extends PathfinderMob {

    @Nullable
    protected UUID ownerUUID;
    protected int lifetime = 20 * 60;
    protected float summonDamage = 6f;

    protected HangedManSummonEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public void setup(@Nullable LivingEntity owner, int lifetime, float damage) {
        this.ownerUUID = owner == null ? null : owner.getUUID();
        this.lifetime = lifetime;
        this.summonDamage = damage;
    }

    @Nullable
    public LivingEntity getOwner() {
        if (ownerUUID == null || !(level() instanceof ServerLevel serverLevel)) return null;
        Entity entity = serverLevel.getEntity(ownerUUID);
        return entity instanceof LivingEntity living ? living : null;
    }

    public boolean isOwnedBy(Entity entity) {
        return ownerUUID != null && ownerUUID.equals(entity.getUUID());
    }

    protected boolean isLoyal() {
        return true;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new DefendOwnerGoal(this));
        targetSelector.addGoal(2, new HurtByTargetGoal(this));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (isLoyal()) {
            if (isOwnedBy(target)) return false;
            if (target instanceof HangedManSummonEntity summon && ownerUUID != null && ownerUUID.equals(summon.ownerUUID)) return false;
            LivingEntity owner = getOwner();
            if (owner != null && !AbilityUtil.mayTarget(owner, target)) return false;
        }
        return super.canAttack(target);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity living) onMeleeHit(living);
        return hurt;
    }

    protected void onMeleeHit(LivingEntity target) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount > lifetime || (isLoyal() && ownerUUID != null && tickCount > 40 && getOwner() == null)) {
            dissipate();
        }
    }

    protected String dissipateEffect() {
        return "shadow_lurk_exit";
    }

    public void dissipate() {
        if (level() instanceof ServerLevel serverLevel) {
            FxHandler.play(serverLevel, dissipateEffect(), position(), Math.max(0.6, getBbHeight() / 1.8));
        }
        discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel serverLevel) {
            FxHandler.play(serverLevel, dissipateEffect(), position(), Math.max(0.6, getBbHeight() / 1.8));
        }
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 4 && !level().isClientSide) {
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerUUID != null) tag.putUUID("Owner", ownerUUID);
        tag.putInt("Lifetime", lifetime);
        tag.putFloat("SummonDamage", summonDamage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) ownerUUID = tag.getUUID("Owner");
        lifetime = tag.getInt("Lifetime");
        summonDamage = tag.getFloat("SummonDamage");
    }

    protected static class FollowOwnerGoal extends Goal {
        private final HangedManSummonEntity mob;
        private LivingEntity owner;

        FollowOwnerGoal(HangedManSummonEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.isLoyal() || mob.getTarget() != null) return false;
            owner = mob.getOwner();
            return owner != null && mob.distanceToSqr(owner) > 36;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && owner.isAlive() && mob.getTarget() == null && mob.distanceToSqr(owner) > 9;
        }

        @Override
        public void tick() {
            mob.getLookControl().setLookAt(owner, 10, mob.getMaxHeadXRot());
            if (mob.distanceToSqr(owner) > 900) {
                mob.moveTo(owner.getX(), owner.getY(), owner.getZ(), mob.getYRot(), mob.getXRot());
                mob.getNavigation().stop();
            } else {
                mob.getNavigation().moveTo(owner, 1.2);
            }
        }

        @Override
        public void stop() {
            owner = null;
            mob.getNavigation().stop();
        }
    }

    protected static class DefendOwnerGoal extends TargetGoal {
        private final HangedManSummonEntity summon;
        private LivingEntity candidate;

        DefendOwnerGoal(HangedManSummonEntity summon) {
            super(summon, false);
            this.summon = summon;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!summon.isLoyal()) return false;
            LivingEntity owner = summon.getOwner();
            if (owner == null) return false;
            LivingEntity attacker = owner.getLastHurtByMob();
            LivingEntity victim = owner.getLastHurtMob();
            candidate = attacker != null && attacker.isAlive() ? attacker : victim;
            return candidate != null && candidate.isAlive() && canAttack(candidate, TargetingConditions.DEFAULT)
                    && summon.canAttack(candidate);
        }

        @Override
        public void start() {
            mob.setTarget(candidate);
            super.start();
        }
    }
}
