package de.jakob.lotm.entity.custom.forsaken_land;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SwampGiantEntity extends Monster {

    private static final EntityDataAccessor<Integer> SLAM =
            SynchedEntityData.defineId(SwampGiantEntity.class, EntityDataSerializers.INT);

    public static final int SLAM_TICKS = 24;
    private static final int SLAM_IMPACT = 10;

    private int slamCooldown = 80;

    public SwampGiantEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 120.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ARMOR_TOUGHNESS, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SLAM, 0);
    }

    public float getSlam(float partialTick) {
        int t = entityData.get(SLAM);
        if (t <= 0) return 0f;
        return 1f - (t - partialTick) / SLAM_TICKS;
    }

    private boolean isSlamming() {
        return entityData.get(SLAM) > 0;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override
            public boolean canUse() {
                return !isSlamming() && super.canUse();
            }
        });
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        int slam = entityData.get(SLAM);
        if (slam > 0) entityData.set(SLAM, slam - 1);
        if (!(level() instanceof ServerLevel level)) return;

        if (slam > 0) {
            getNavigation().stop();
            if (slam - 1 == SLAM_IMPACT) impact(level);
            return;
        }

        if (slamCooldown > 0) slamCooldown--;
        LivingEntity target = getTarget();
        if (target != null && slamCooldown <= 0 && onGround() && distanceToSqr(target) < 36 && random.nextInt(20) == 0) {
            entityData.set(SLAM, SLAM_TICKS);
            slamCooldown = 140 + random.nextInt(60);
            level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.5f, 0.5f);
        }
    }

    private void impact(ServerLevel level) {
        Vec3 center = position().add(getLookAngle().multiply(1.5, 0, 1.5));
        level.playSound(null, blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 2.0f, 0.6f);
        level.playSound(null, blockPosition(), SoundEvents.MUD_BREAK, SoundSource.HOSTILE, 2.0f, 0.5f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()),
                center.x, center.y + 0.2, center.z, 80, 2.5, 0.2, 2.5, 0.15);

        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6f;
        for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(center, center).inflate(5.0, 2.0, 5.0),
                e -> e != this && e.isAlive() && !(e instanceof SwampGiantEntity))) {
            if (!hit.onGround()) continue;
            hit.hurt(damageSources().mobAttack(this), damage);
            Vec3 away = hit.position().subtract(center).multiply(1, 0, 1);
            if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
            away = away.normalize();
            hit.setDeltaMovement(hit.getDeltaMovement().add(away.x * 0.8, 0.6, away.z * 0.8));
            hit.hurtMarked = true;
            hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.MUD_STEP, 1.2f, 0.5f);
    }

    @Override
    public float getVoicePitch() {
        return 0.45f + random.nextFloat() * 0.1f;
    }

    @Override
    public int getMaxHeadYRot() {
        return 30;
    }
}
