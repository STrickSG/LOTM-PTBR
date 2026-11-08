package de.jakob.lotm.entity.custom.forsaken_land;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public class BlackHuntingGiantLizardEntity extends Monster {

    private static final EntityDataAccessor<Integer> TAIL_SWEEP =
            SynchedEntityData.defineId(BlackHuntingGiantLizardEntity.class, EntityDataSerializers.INT);

    public static final int TAIL_SWEEP_TICKS = 10;

    private int sweepCooldown = 60;

    public BlackHuntingGiantLizardEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 16;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 50.0)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TAIL_SWEEP, 0);
    }

    public float getTailSweep(float partialTick) {
        int t = entityData.get(TAIL_SWEEP);
        if (t <= 0) return 0f;
        return 1f - (t - partialTick) / TAIL_SWEEP_TICKS;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new DashGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7, 0.001f) {
            {
                setInterval(400);
            }
        });
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 14.0f));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        int sweep = entityData.get(TAIL_SWEEP);
        if (sweep > 0) entityData.set(TAIL_SWEEP, sweep - 1);
        if (!(level() instanceof ServerLevel level)) return;

        if (sweepCooldown > 0) sweepCooldown--;
        LivingEntity target = getTarget();
        if (target != null && sweepCooldown <= 0 && distanceToSqr(target) < 14 && random.nextInt(15) == 0) {
            tailSweep(level);
        }
    }

    private void tailSweep(ServerLevel level) {
        sweepCooldown = 80 + random.nextInt(40);
        entityData.set(TAIL_SWEEP, TAIL_SWEEP_TICKS);
        level.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2f, 0.5f);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 0.5, getZ(), 6, 1.5, 0.2, 1.5, 0);
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.7f;
        for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.5, 0.5, 3.5),
                e -> e != this && e.isAlive() && !(e instanceof BlackHuntingGiantLizardEntity))) {
            hit.hurt(damageSources().mobAttack(this), damage);
            hit.knockback(1.2, getX() - hit.getX(), getZ() - hit.getZ());
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), this);
        }
        return hit;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return getTarget() != null ? SoundEvents.CAT_HISS : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SNIFFER_STEP, 0.4f, 1.3f);
    }

    @Override
    public float getVoicePitch() {
        return 0.4f + random.nextFloat() * 0.1f;
    }

    static class DashGoal extends Goal {
        private final BlackHuntingGiantLizardEntity mob;
        private int ticks;
        private int cooldown = 40;

        DashGoal(BlackHuntingGiantLizardEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            LivingEntity target = mob.getTarget();
            if (target == null || !target.isAlive() || !mob.onGround()) return false;
            double dist = mob.distanceToSqr(target);
            return dist > 16 && dist < 196 && mob.hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = mob.getTarget();
            return ticks > 0 && target != null && target.isAlive() && mob.distanceToSqr(target) > 4;
        }

        @Override
        public void start() {
            ticks = 25;
            mob.playSound(SoundEvents.CAT_HISS, 1.5f, 0.45f);
            LivingEntity target = mob.getTarget();
            if (target != null) mob.getNavigation().moveTo(target, 2.2);
        }

        @Override
        public void stop() {
            cooldown = 100 + mob.getRandom().nextInt(60);
        }

        @Override
        public void tick() {
            ticks--;
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            mob.getLookControl().setLookAt(target, 30f, 30f);
            if (ticks % 5 == 0) mob.getNavigation().moveTo(target, 2.2);
        }
    }

    public boolean isLurking() {
        return getTarget() == null && getDeltaMovement().horizontalDistanceSqr() < 1.0E-4;
    }

    public float headLower(float partialTick) {
        return isLurking() ? 0.25f + 0.03f * Mth.sin((tickCount + partialTick) * 0.05f) : 0f;
    }
}
