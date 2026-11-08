package de.jakob.lotm.entity.custom.forsaken_land;

import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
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
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public class StormRemnantEntity extends Monster {

    private static final EntityDataAccessor<Boolean> CHARGING =
            SynchedEntityData.defineId(StormRemnantEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int CHARGE_TICKS = 30;

    public StormRemnantEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 10, true);
        this.setNoGravity(true);
        this.xpReward = 14;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 0.45)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    public static boolean checkStormSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level,
                                               MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (!Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random)) return false;
        float day = ForsakenLand.dayFactor(level.getLevel().getDayTime());
        return random.nextFloat() < 0.25f + 0.75f * day;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHARGING, false);
    }

    public boolean isCharging() {
        return entityData.get(CHARGING);
    }

    private void setCharging(boolean charging) {
        entityData.set(CHARGING, charging);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new StormAttackGoal(this));
        this.goalSelector.addGoal(4, new DriftGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        setNoGravity(true);
        if (level().isClientSide) {
            int chance = isCharging() ? 1 : 6;
            if (random.nextInt(chance) == 0) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, getRandomX(0.6), getRandomY(), getRandomZ(0.6),
                        (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2);
            }
        }
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        heal(4.0f);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.BREEZE_IDLE_AIR;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BREEZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BREEZE_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5f + random.nextFloat() * 0.15f;
    }

    static class StormAttackGoal extends Goal {
        private final StormRemnantEntity mob;
        private int cooldown;
        private int charge;
        private int shockCooldown;
        private Vec3 strikeAt;

        StormAttackGoal(StormRemnantEntity mob) {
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
            cooldown = 40 + mob.getRandom().nextInt(40);
            charge = 0;
        }

        @Override
        public void stop() {
            mob.setCharging(false);
            charge = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null || !(mob.level() instanceof ServerLevel level)) return;
            mob.getLookControl().setLookAt(target, 30f, 30f);

            Vec3 offset = mob.position().subtract(target.position()).multiply(1, 0, 1);
            double dist = offset.length();
            if (dist < 1.0E-3) offset = new Vec3(1, 0, 0);
            Vec3 dir = offset.normalize();
            double wanted = dist < 8 ? 11 : dist > 14 ? 11 : dist;
            Vec3 goal = target.position().add(dir.scale(wanted)).add(0, 4.5 + Mth.sin(mob.tickCount * 0.05f), 0);
            mob.getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, 1.0);

            if (shockCooldown > 0) shockCooldown--;
            if (shockCooldown <= 0 && mob.distanceToSqr(target) < 6.25) {
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHTNING, mob), 3.0f);
                target.knockback(0.6, mob.getX() - target.getX(), mob.getZ() - target.getZ());
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1, target.getZ(), 25, 0.4, 0.6, 0.4, 0.3);
                mob.playSound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.0f, 1.4f);
                shockCooldown = 30;
            }

            if (charge > 0) {
                charge--;
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strikeAt.x, strikeAt.y + 0.1, strikeAt.z, 4, 0.8, 0.05, 0.8, 0.05);
                if (charge == 0) strike(level);
                return;
            }

            if (--cooldown <= 0 && mob.hasLineOfSight(target)) {
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, target.getBlockX(), target.getBlockZ());
                strikeAt = new Vec3(target.getX(), Math.min(target.getY(), ground), target.getZ());
                charge = CHARGE_TICKS;
                mob.setCharging(true);
                level.playSound(null, BlockPos.containing(strikeAt), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0f, 1.8f);
                mob.playSound(SoundEvents.BREEZE_IDLE_AIR, 1.5f, 0.5f);
            }
        }

        private void strike(ServerLevel level) {
            mob.setCharging(false);
            cooldown = 90 + mob.getRandom().nextInt(50);

            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(strikeAt);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
            float damage = (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
            for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class,
                    new net.minecraft.world.phys.AABB(strikeAt, strikeAt).inflate(2.5, 3.0, 2.5),
                    e -> e != mob && e.isAlive() && !(e instanceof StormRemnantEntity))) {
                hit.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHTNING, mob), damage);
                hit.igniteForSeconds(2);
            }
        }
    }

    static class DriftGoal extends Goal {
        private final StormRemnantEntity mob;

        DriftGoal(StormRemnantEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.getTarget() == null && mob.getRandom().nextInt(30) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            var random = mob.getRandom();
            double x = mob.getX() + (random.nextDouble() - 0.5) * 20;
            double z = mob.getZ() + (random.nextDouble() - 0.5) * 20;
            int ground = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            double y = ground + 4 + random.nextDouble() * 8;
            mob.getMoveControl().setWantedPosition(x, y, z, 0.6);
        }
    }
}
