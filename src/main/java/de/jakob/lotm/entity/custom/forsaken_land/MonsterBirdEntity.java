package de.jakob.lotm.entity.custom.forsaken_land;

import de.jakob.lotm.dimension.forsaken_land.ForsakenDarkness;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public class MonsterBirdEntity extends Monster {

    public MonsterBirdEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.xpReward = 4;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.7)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new CircleAndDiveGoal(this));
        this.goalSelector.addGoal(4, new FlyAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        setNoGravity(true);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living && random.nextFloat() < 0.2f) {
            living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0), this);
        }
        return hit;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount % 12 == 0 && random.nextInt(3) == 0) {
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.PARROT_FLY, getSoundSource(), 0.3f, 0.6f, false);
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.4f + random.nextFloat() * 0.15f;
    }

    static class CircleAndDiveGoal extends Goal {
        private final MonsterBirdEntity mob;
        private boolean diving;
        private int ticks;
        private float angle;
        private float radius;
        private float height;

        CircleAndDiveGoal(MonsterBirdEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mob.getTarget();
            return target != null && target.isAlive() && mob.canAttack(target);
        }

        @Override
        public void start() {
            angle = mob.getRandom().nextFloat() * Mth.TWO_PI;
            circle();
        }

        private void circle() {
            diving = false;
            ticks = 30 + mob.getRandom().nextInt(50);
            radius = 3.5f + mob.getRandom().nextFloat() * 3f;
            height = 3.5f + mob.getRandom().nextFloat() * 3f;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private boolean mayDive(LivingEntity target) {
            return !ForsakenDarkness.isLit(target) || mob.getLastHurtByMob() == target;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            mob.getLookControl().setLookAt(target, 30f, 30f);

            if (!diving) {
                angle += 0.11f;
                mob.getMoveControl().setWantedPosition(
                        target.getX() + Mth.cos(angle) * radius,
                        target.getY() + height,
                        target.getZ() + Mth.sin(angle) * radius, 1.0);
                if (--ticks <= 0 && mayDive(target) && mob.hasLineOfSight(target)) {
                    diving = true;
                    ticks = 40;
                    mob.playSound(SoundEvents.PHANTOM_SWOOP, 0.6f, 1.6f);
                }
                return;
            }

            Vec3 aim = target.getEyePosition().subtract(0, 0.3, 0);
            mob.getMoveControl().setWantedPosition(aim.x, aim.y, aim.z, 1.6);
            if (mob.getBoundingBox().inflate(0.3).intersects(target.getBoundingBox())) {
                mob.swing(InteractionHand.MAIN_HAND);
                mob.doHurtTarget(target);
                circle();
            } else if (--ticks <= 0) {
                circle();
            }
        }
    }

    /** Lazy flight a few blocks above the ground. */
    static class FlyAroundGoal extends Goal {
        private final MonsterBirdEntity mob;

        FlyAroundGoal(MonsterBirdEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.getTarget() == null && mob.getRandom().nextInt(15) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            var random = mob.getRandom();
            double x = mob.getX() + (random.nextDouble() - 0.5) * 24;
            double z = mob.getZ() + (random.nextDouble() - 0.5) * 24;
            int ground = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            mob.getMoveControl().setWantedPosition(x, ground + 4 + random.nextDouble() * 10, z, 0.7);
        }
    }
}
