package de.jakob.lotm.entity.custom.forsaken_land;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public class SixWingedGargoyleEntity extends Monster {

    private static final EntityDataAccessor<Boolean> AWAKE =
            SynchedEntityData.defineId(SixWingedGargoyleEntity.class, EntityDataSerializers.BOOLEAN);

    private static final double WAKE_RANGE = 10.0;
    private static final int IDLE_BEFORE_LANDING = 600;

    private int idleTicks;

    public SixWingedGargoyleEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AWAKE, false);
    }

    public boolean isAwake() {
        return entityData.get(AWAKE);
    }

    public void setAwake(boolean awake) {
        entityData.set(AWAKE, awake);
        idleTicks = 0;
        if (!awake) {
            setTarget(null);
            getNavigation().stop();
        }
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
        this.goalSelector.addGoal(1, new SwoopGoal(this));
        this.goalSelector.addGoal(4, new WanderGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }
        });

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }
        });
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();

        if (!isAwake()) {
            setNoGravity(false);
            getNavigation().stop();
            if (tickCount % 10 == 0) {
                Player player = level().getNearestPlayer(this, WAKE_RANGE);
                if (player != null && !player.isCreative() && !player.isSpectator() && hasLineOfSight(player)) {
                    wake(player);
                }
            }
            return;
        }

        setNoGravity(true);
        if (getTarget() != null) {
            idleTicks = 0;
            return;
        }
        if (++idleTicks > IDLE_BEFORE_LANDING) {
            int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, getBlockX(), getBlockZ());
            getMoveControl().setWantedPosition(getX(), ground, getZ(), 0.7);
            if (onGround() || getY() - ground < 0.3) setAwake(false);
        }
    }

    private void wake(@Nullable LivingEntity cause) {
        if (isAwake()) return;
        setAwake(true);
        if (cause != null && canAttack(cause)) setTarget(cause);
        setDeltaMovement(getDeltaMovement().add(0, 0.5, 0));
        if (level() instanceof ServerLevel level) {
            level.playSound(null, blockPosition(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.2f, 0.5f);
            level.playSound(null, blockPosition(), SoundEvents.PHANTOM_AMBIENT, SoundSource.HOSTILE, 1.2f, 0.45f);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                    getX(), getY() + 1.0, getZ(), 30, 0.5, 0.8, 0.5, 0.1);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!isAwake()) {
            amount *= 0.5f;
            if (!level().isClientSide) wake(source.getEntity() instanceof LivingEntity living ? living : null);
        }
        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && isAwake() && !onGround() && tickCount % 16 == 0) {
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, getSoundSource(), 0.7f, 0.55f, false);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Awake", isAwake());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setAwake(tag.getBoolean("Awake"));
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return isAwake() ? SoundEvents.PHANTOM_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STONE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STONE_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.STONE_STEP, 0.3f, 0.6f);
    }

    @Override
    public float getVoicePitch() {
        return 0.45f + random.nextFloat() * 0.1f;
    }

    static class SwoopGoal extends Goal {
        private enum Phase { CIRCLE, SWOOP, CLIMB }

        private final SixWingedGargoyleEntity mob;
        private Phase phase = Phase.CIRCLE;
        private int phaseTicks;
        private float angle;
        private float radius;
        private float height;

        SwoopGoal(SixWingedGargoyleEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mob.getTarget();
            return mob.isAwake() && target != null && target.isAlive() && mob.canAttack(target);
        }

        @Override
        public void start() {
            circle();
            angle = mob.getRandom().nextFloat() * Mth.TWO_PI;
        }

        private void circle() {
            phase = Phase.CIRCLE;
            phaseTicks = 40 + mob.getRandom().nextInt(50);
            radius = 6f + mob.getRandom().nextFloat() * 3f;
            height = 5f + mob.getRandom().nextFloat() * 3f;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            mob.getLookControl().setLookAt(target, 30f, 30f);

            switch (phase) {
                case CIRCLE -> {
                    angle += 0.07f;
                    mob.getMoveControl().setWantedPosition(
                            target.getX() + Mth.cos(angle) * radius,
                            target.getY() + height,
                            target.getZ() + Mth.sin(angle) * radius, 1.0);
                    if (--phaseTicks <= 0 && mob.hasLineOfSight(target)) {
                        phase = Phase.SWOOP;
                        phaseTicks = 60;
                        mob.playSound(SoundEvents.PHANTOM_SWOOP, 1.5f, 0.55f);
                    }
                }
                case SWOOP -> {
                    Vec3 aim = target.position().add(0, target.getBbHeight() * 0.5, 0);
                    mob.getMoveControl().setWantedPosition(aim.x, aim.y, aim.z, 1.9);
                    if (mob.getBoundingBox().inflate(0.5).intersects(target.getBoundingBox())) {
                        mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                        mob.doHurtTarget(target);
                        phase = Phase.CLIMB;
                        phaseTicks = 25;
                    } else if (--phaseTicks <= 0) {
                        phase = Phase.CLIMB;
                        phaseTicks = 25;
                    }
                }
                case CLIMB -> {
                    mob.getMoveControl().setWantedPosition(target.getX(), target.getY() + height + 2, target.getZ(), 1.2);
                    if (--phaseTicks <= 0) circle();
                }
            }
        }
    }

    static class WanderGoal extends Goal {
        private final SixWingedGargoyleEntity mob;

        WanderGoal(SixWingedGargoyleEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.isAwake() && mob.getTarget() == null && mob.idleTicks < IDLE_BEFORE_LANDING
                    && mob.getRandom().nextInt(25) == 0;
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
            int ground = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            double y = ground + 3 + random.nextDouble() * 9;
            mob.getMoveControl().setWantedPosition(x, y, z, 0.8);
        }
    }
}
