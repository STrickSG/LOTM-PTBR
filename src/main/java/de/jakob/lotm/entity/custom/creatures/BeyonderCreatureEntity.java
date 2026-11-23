package de.jakob.lotm.entity.custom.creatures;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TryFindWaterGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.NotNull;

public abstract class BeyonderCreatureEntity extends Monster {
    public enum Movement {GROUND, FLYING, SWIMMING}

    protected BeyonderCreatureEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        if (movement() == Movement.FLYING) {
            this.moveControl = new FlyingMoveControl(this, 20, true);
        }
        else if (movement() == Movement.SWIMMING) {
            this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.03f, 0.1f, true);
            this.lookControl = new SmoothSwimmingLookControl(this, 10);
        }
    }

    protected abstract Movement movement();

    protected void onHit(@NotNull LivingEntity target) {
    }

    protected static AttributeSupplier.Builder creatureAttributes(double health, double damage, double speed, double armor) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FLYING_SPEED, speed * 1.5)
                .add(Attributes.ARMOR, armor)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    public static boolean checkHostileSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }

    public static boolean checkNeutralSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && Mob.checkMobSpawnRules(type, level, spawnType, pos, random);
    }

    public static boolean checkWaterSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.below()).is(FluidTags.WATER);
    }

    protected void addMovementGoals() {
        switch (movement()) {
            case SWIMMING -> {
                this.goalSelector.addGoal(0, new TryFindWaterGoal(this));
                this.goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 20));
            }
            case FLYING -> {
                this.goalSelector.addGoal(0, new FloatGoal(this));
                this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0));
            }
            case GROUND -> {
                this.goalSelector.addGoal(0, new FloatGoal(this));
                this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
            }
        }
    }

    @Override
    protected @NotNull PathNavigation createNavigation(@NotNull Level level) {
        if (movement() == Movement.FLYING) {
            FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
            navigation.setCanOpenDoors(false);
            navigation.setCanFloat(true);
            navigation.setCanPassDoors(true);
            return navigation;
        }
        if (movement() == Movement.SWIMMING) return new WaterBoundPathNavigation(this, level);
        return super.createNavigation(level);
    }

    @Override
    public boolean canDrownInFluidType(@NotNull FluidType type) {
        return movement() != Movement.SWIMMING && super.canDrownInFluidType(type);
    }

    @Override
    public boolean isPushedByFluid() {
        return movement() != Movement.SWIMMING;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, @NotNull DamageSource source) {
        if (movement() == Movement.FLYING) return false;
        return super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, @NotNull BlockState state, @NotNull BlockPos pos) {
        if (movement() != Movement.FLYING) super.checkFallDamage(y, onGround, state, pos);
    }

    @Override
    public void travel(@NotNull Vec3 input) {
        if (movement() == Movement.SWIMMING && isControlledByLocalInstance() && isInWater()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            if (getTarget() == null) setDeltaMovement(getDeltaMovement().add(0.0, -0.005, 0.0));
            return;
        }
        super.travel(input);
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity living) onHit(living);
        return hurt;
    }
}
