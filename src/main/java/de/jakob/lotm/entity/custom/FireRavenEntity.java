package de.jakob.lotm.entity.custom;

import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.helper.FxHandler;
import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class FireRavenEntity extends Animal {

    public final AnimationState IDLE_ANIMATION = new AnimationState();
    public final AnimationState FLY_ANIMATION = new AnimationState();
    private int idleAnimationTimeout = 0;
    private int trackingStartDelay = 22;

    private boolean hasTarget = false;

    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> VARIANT =
            net.minecraft.network.syncher.SynchedEntityData.defineId(FireRavenEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    private boolean trailStarted = false;

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, -1);
    }

    public de.jakob.lotm.util.data.PriestFlameVariants getVariant() {
        int id = this.entityData.get(VARIANT);
        return id < 0 ? de.jakob.lotm.util.data.PriestFlameVariants.DEFAULT : de.jakob.lotm.util.data.PriestFlameVariants.byId(id);
    }

    public void setVariant(de.jakob.lotm.util.data.PriestFlameVariants variant) {
        this.entityData.set(VARIANT, variant.getId());
    }

    public String variantName() {
        return getVariant().name().toLowerCase(java.util.Locale.ROOT);
    }
    private boolean isTrackingEntity = false;
    private Vec3 targetPosition;
    private LivingEntity targetEntity;
    private LivingEntity sourceEntity;
    private double damage;
    private boolean griefing;

    public FireRavenEntity(EntityType<? extends Animal> entityType, Level level) {
        super(entityType, level);

        // Enable flying movement
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.navigation = new FlyingPathNavigation(this, level);
    }

    public FireRavenEntity(Level level, LivingEntity target, LivingEntity source, double damage, boolean griefing) {
        super(ModEntities.FIRE_RAVEN.get(), level);

        hasTarget = true;
        isTrackingEntity = true;
        targetEntity = target;
        sourceEntity = source;
        if (source != null) setVariant(de.jakob.lotm.util.data.PriestFlameVariants.byId(de.jakob.lotm.util.BeyonderData.getSequence(source)));
        this.damage = damage;
        this.griefing = griefing;

        // Enable flying movement
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.navigation = new FlyingPathNavigation(this, level);

        this.goalSelector.removeAllGoals(goal -> true);

    }

    public FireRavenEntity(Level level, Vec3 target, LivingEntity source, double damage, boolean griefing) {
        super(ModEntities.FIRE_RAVEN.get(), level);

        hasTarget = true;
        isTrackingEntity = false;
        targetPosition = target;
        sourceEntity = source;
        if (source != null) setVariant(de.jakob.lotm.util.data.PriestFlameVariants.byId(de.jakob.lotm.util.BeyonderData.getSequence(source)));
        this.damage = damage;
        this.griefing = griefing;

        // Enable flying movement
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.navigation = new FlyingPathNavigation(this, level);

        this.goalSelector.removeAllGoals(goal -> true);

    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 2.0));

        // Flying-specific goals
        this.goalSelector.addGoal(2, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        this.goalSelector.addGoal(3, new FollowParentGoal(this, 1.25));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 2)
                .add(Attributes.SCALE, 1.35);
    }

    @Override
    public boolean isFood(@NotNull ItemStack itemStack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
        return null;
    }

    // Essential methods for flying behavior
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource damageSource) {
        return false; // No fall damage
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // Prevent fall damage calculation
    }

    public boolean isFlying() {
        return !this.onGround();
    }
    // Make the entity prefer to fly at a certain height
    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation flyingNavigation = new FlyingPathNavigation(this, level);
        flyingNavigation.setCanOpenDoors(false);
        flyingNavigation.setCanFloat(false);
        flyingNavigation.setCanPassDoors(false);
        return flyingNavigation;
    }

    // Custom flying movement behavior
    @Override
    public void aiStep() {
        super.aiStep();

        // Add some upward movement when the entity is too low
        if (!this.level().isClientSide && this.isAlive()) {
            // Try to maintain altitude above ground
            BlockPos belowPos = this.blockPosition().below(3);
            if (!this.level().isEmptyBlock(belowPos) && this.getDeltaMovement().y < 0.1) {
                this.setDeltaMovement(this.getDeltaMovement().add(0, 0.02, 0));
            }
        }
    }

    // Prevent the entity from being affected by certain ground-based mechanics
    @Override
    public boolean onClimbable() {
        return false;
    }

    private void setupAnimationStates() {
        if (this.isFlying()) {
            this.IDLE_ANIMATION.stop();
            this.FLY_ANIMATION.startIfStopped(this.tickCount);
        } else {
            this.FLY_ANIMATION.stop();
            if(this.idleAnimationTimeout <= 0) {
                this.idleAnimationTimeout = 30;
                this.IDLE_ANIMATION.start(this.tickCount);
            } else {
                --this.idleAnimationTimeout;
            }
        }
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) {
            FxHandler.play((ServerLevel) level(), "fire_raven_burst_" + variantName(), position().add(0, .5, 0), 0.6);
        }
    }

    private void startTrail() {
        if (trailStarted || this.entityData.get(VARIANT) < 0 && tickCount < 3) return;
        trailStarted = true;
        FX fx = FXHelper.getFX(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "fire_raven_trail_" + variantName()));
        if (fx == null) return;
        EntityEffectExecutor executor = new EntityEffectExecutor(fx, level(), this, EntityEffectExecutor.AutoRotate.NONE);
        executor.setForcedDeath(true);
        executor.setOffset(0, 0.59 - getEyeHeight(), 0);
        try {
            executor.start();
        } catch (java.util.ConcurrentModificationException ignored) {
        }
    }

    private java.util.List<Vec3> detour;
    private int detourIndex;
    private int detourAge;
    private int detourRetry;

    private boolean flyAroundWalls(Vec3 target) {
        if (sourceEntity == null || !de.jakob.lotm.beyonders.abilities.red_priest.PrecisionAbility.isActive(sourceEntity)) return false;
        Vec3 eye = position().add(0, 0.3, 0);
        if (de.jakob.lotm.beyonders.abilities.red_priest.hunt.FlightPath.clear(level(), eye, target)) {
            detour = null;
            return false;
        }
        if (detour == null || detourAge++ > 20 || detourIndex >= detour.size()) {
            if (detourRetry > 0) {
                detourRetry--;
                return false;
            }
            detour = de.jakob.lotm.beyonders.abilities.red_priest.hunt.FlightPath.find(level(), eye, target);
            detourIndex = 0;
            detourAge = 0;
            if (detour == null) {
                detourRetry = 20;
                return false;
            }
        }
        Vec3 next = detour.get(detourIndex);
        if (next.distanceToSqr(eye) < 1.2) {
            detourIndex++;
            if (detourIndex >= detour.size()) return false;
            next = detour.get(detourIndex);
        }
        this.navigation.stop();
        this.setDeltaMovement(next.subtract(eye).normalize().scale(1.1));
        this.hasImpulse = true;
        return true;
    }

    @Override
    public void tick() {
        super.tick();

        Level level = this.level();

        if(level.isClientSide) {
            startTrail();
            this.setupAnimationStates();
        }
        else {
            if(tickCount > 20 * 30) {
                this.discard();
                return;
            }

            if(!hasTarget)
                return;


            Vec3 target = isTrackingEntity ?
                    targetEntity.position().add(0, .4, 0) :
                    targetPosition;

            if(trackingStartDelay == 22) {
                this.navigation.moveTo(target.x + random.nextInt(-20, 20), target.y + random.nextInt(2, 8), target.z + random.nextInt(-20, 20), 1.8);
            }

            if(trackingStartDelay > 1) {
                trackingStartDelay--;
                return;
            }

            if(!flyAroundWalls(target)) this.navigation.moveTo(target.x, target.y, target.z, 10);

            if(this.distanceToSqr(target) < 12) {

                Vec3 direction = target.subtract(this.position().add(0, .3, 0)).normalize();
                this.setDeltaMovement(direction.scale(3f));

                if(this.distanceToSqr(target) < 8) {
                    if(isTrackingEntity) {
                        if(targetEntity.isAlive()) {
                            if(sourceEntity != null) {
                                targetEntity.hurt(ModDamageTypes.source(level, ModDamageTypes.SOUL_FIRE, sourceEntity), (float) damage / 2);
                                targetEntity.hurt(ModDamageTypes.source(level, ModDamageTypes.FIRE, sourceEntity), (float) damage / 2);
                            }
                            else{
                                targetEntity.hurt(ModDamageTypes.source(level, ModDamageTypes.SOUL_FIRE), (float) damage/2);
                                targetEntity.hurt(ModDamageTypes.source(level, ModDamageTypes.FIRE), (float) damage/2);
                            }
                        }
                        if(sourceEntity != null)
                            NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, targetEntity.position(), sourceEntity, null, new String[]{"burning"}, 2, 10));
                    } else {
                        de.jakob.lotm.util.helper.FxHandler.play((ServerLevel) level, "fire_raven_burst_" + variantName(), target, 1.3);
                        level.explode(null, target.x, target.y, target.z, 2.2f, griefing, griefing ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
                        if(sourceEntity != null)
                            NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, new Vec3(target.x, target.y, target.z), sourceEntity, null, new String[]{"burning", "explosion"}, 2.2, 10));
                    }
                    this.discard();
                }
            }
        }
    }
}
