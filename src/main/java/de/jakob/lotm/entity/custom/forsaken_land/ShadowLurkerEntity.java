package de.jakob.lotm.entity.custom.forsaken_land;

import de.jakob.lotm.dimension.forsaken_land.ForsakenDarkness;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public class ShadowLurkerEntity extends Monster {

    private static final int BURNING_LIGHT = 10;

    private int shadowStepCooldown = 100;

    public ShadowLurkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new AvoidLightGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            if (random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.SMOKE, getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0.01, 0);
            }
            return;
        }

        if (tickCount % 20 == 0 && ForsakenDarkness.blockLight(level, blockPosition()) >= BURNING_LIGHT) {
            hurt(damageSources().magic(), 2.0f);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.2, getZ(), 8, 0.25, 0.6, 0.25, 0.01);
        }

        LivingEntity target = getTarget();
        if (shadowStepCooldown > 0) shadowStepCooldown--;
        if (target != null && shadowStepCooldown <= 0 && distanceToSqr(target) > 36 && !ForsakenDarkness.isLit(target)) {
            if (shadowStep(level, target)) shadowStepCooldown = 160 + random.nextInt(80);
            else shadowStepCooldown = 20;
        }
    }

    private boolean shadowStep(ServerLevel level, LivingEntity target) {
        Vec3 look = target.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1.0E-4) look = new Vec3(1, 0, 0);
        look = look.normalize();

        for (int attempt = 0; attempt < 6; attempt++) {
            double dist = 2.0 + random.nextDouble() * 1.5;
            double sideways = (random.nextDouble() - 0.5) * 2.0;
            double x = target.getX() - look.x * dist - look.z * sideways;
            double z = target.getZ() - look.z * dist + look.x * sideways;
            BlockPos pos = BlockPos.containing(x, target.getY(), z);
            if (ForsakenDarkness.blockLight(level, pos) > ForsakenDarkness.SPAWN_DARKNESS) continue;

            Vec3 from = position();
            if (randomTeleport(x, target.getY(), z, false)) {
                level.sendParticles(ParticleTypes.SQUID_INK, from.x, from.y + 1.2, from.z, 20, 0.3, 0.8, 0.3, 0.02);
                level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.2, getZ(), 20, 0.3, 0.8, 0.3, 0.02);
                level.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6f, 0.4f);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living && !ForsakenDarkness.isLit(living)) {
            living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), this);
            living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0), this);
        }
        return hit;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.SOUL_ESCAPE.value();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    public float getVoicePitch() {
        return 0.45f + random.nextFloat() * 0.15f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    static class AvoidLightGoal extends Goal {
        private final ShadowLurkerEntity mob;
        private Vec3 destination;

        AvoidLightGoal(ShadowLurkerEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (ForsakenDarkness.blockLight(mob.level(), mob.blockPosition()) < BURNING_LIGHT - 2) return false;
            for (int i = 0; i < 10; i++) {
                Vec3 pos = LandRandomPos.getPos(mob, 12, 5);
                if (pos != null && ForsakenDarkness.blockLight(mob.level(), BlockPos.containing(pos)) <= ForsakenDarkness.SPAWN_DARKNESS) {
                    destination = pos;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(destination.x, destination.y, destination.z, 1.3);
        }
    }

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    public float flicker(float partialTick) {
        float t = tickCount + partialTick;
        return 0.82f + 0.12f * Mth.sin(t * 0.17f) + 0.06f * Mth.sin(t * 0.53f + getId());
    }
}
