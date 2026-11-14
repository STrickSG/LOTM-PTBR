package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.rendering.hanged_man.HangedManClientFx;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

public class DepravedShadowEntity extends HangedManSummonEntity {

    private static final EntityDataAccessor<Optional<UUID>> SOURCE = SynchedEntityData.defineId(DepravedShadowEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    @Nullable
    private UUID forcedTarget;
    private boolean fxStarted;

    public DepravedShadowEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SOURCE, Optional.empty());
    }

    public void setSource(UUID source) {
        entityData.set(SOURCE, Optional.of(source));
    }

    public Optional<UUID> getSource() {
        return entityData.get(SOURCE);
    }

    public void setForcedTarget(LivingEntity target) {
        forcedTarget = target.getUUID();
        setTarget(target);
    }

    @Override
    protected boolean isLoyal() {
        return false;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::wouldHunt));
    }

    private boolean wouldHunt(LivingEntity candidate) {
        if (candidate instanceof DepravedShadowEntity) return false;
        if (candidate instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        if (forcedTarget != null) return candidate.getUUID().equals(forcedTarget);
        LivingEntity owner = getOwner();
        return owner == null || (!isOwnedBy(candidate) && AbilityUtil.mayTarget(owner, candidate));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return wouldHunt(target) && super.canAttack(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && !fxStarted && tickCount > 1) {
            fxStarted = HangedManClientFx.attachAtFeet(this, "shadow_body_wisps", 1.0);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!(level() instanceof ServerLevel serverLevel) || !(target instanceof LivingEntity living)) return false;
        swing(InteractionHand.MAIN_HAND);
        boolean hurt = HangedManUtil.shadowHit(serverLevel, this, living, summonDamage);
        if (hurt) HangedManUtil.addDepravity(serverLevel, living, 8f);
        return hurt;
    }

    @Override
    protected String dissipateEffect() {
        return "shadow_lurk_enter";
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WARDEN_HURT;
    }

    @Override
    public float getVoicePitch() {
        return 1.6f;
    }
}
