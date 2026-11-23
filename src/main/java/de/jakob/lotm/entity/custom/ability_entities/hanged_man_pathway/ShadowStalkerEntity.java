package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.rendering.hanged_man.HangedManClientFx;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

public class ShadowStalkerEntity extends HangedManSummonEntity {

    public static final int LOYAL = 0;
    public static final int NEUTRAL = 1;
    public static final int RAVENOUS = 2;
    public static final int EMERGE_TICKS = 30;

    private static final EntityDataAccessor<Integer> DISPOSITION =
            SynchedEntityData.defineId(ShadowStalkerEntity.class, EntityDataSerializers.INT);

    private boolean fxStarted;

    public ShadowStalkerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DISPOSITION, LOYAL);
    }

    public int getDisposition() {
        return entityData.get(DISPOSITION);
    }

    public void setDisposition(int disposition) {
        entityData.set(DISPOSITION, disposition);
    }

    @Override
    protected boolean isLoyal() {
        return getDisposition() == LOYAL;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        targetSelector.addGoal(0, new FeedOnSummonerGoal(this));
    }

    public float getEmergeProgress(float partialTick) {
        return Math.min(1f, (tickCount + partialTick) / EMERGE_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (!fxStarted && tickCount > 1) fxStarted = HangedManClientFx.attachAtFeet(this, "shadow_body_wisps", 1.25);
            return;
        }
        if (tickCount < EMERGE_TICKS) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        if (!isLoyal() && tickCount % 20 == 0 && HangedManUtil.lightAt(level(), position().add(0, 1, 0)) >= 13) {
            hurt(damageSources().magic(), 2f);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (tickCount < EMERGE_TICKS || !(level() instanceof ServerLevel serverLevel) || !(target instanceof LivingEntity living)) return false;
        swing(InteractionHand.MAIN_HAND);
        LivingEntity owner = getOwner();
        LivingEntity source = isLoyal() && owner != null ? owner : this;
        boolean hurt = HangedManUtil.shadowHit(serverLevel, source, living, summonDamage);
        if (hurt) {
            playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 0.7f, 0.7f);
            if (getDisposition() == RAVENOUS && isOwnedBy(living) && living instanceof Player player) {
                player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.02f, player);
                heal(4f);
            }
        }
        return hurt;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return tickCount < EMERGE_TICKS / 2 || super.isInvulnerableTo(source);
    }

    @Override
    protected String dissipateEffect() {
        return "shadow_lurk_enter";
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WARDEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SCULK_SHRIEKER_SHRIEK;
    }

    @Override
    public float getVoicePitch() {
        return 0.6f + random.nextFloat() * 0.2f;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Disposition", getDisposition());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setDisposition(tag.getInt("Disposition"));
    }

    private static class FeedOnSummonerGoal extends TargetGoal {
        private final ShadowStalkerEntity stalker;

        FeedOnSummonerGoal(ShadowStalkerEntity stalker) {
            super(stalker, false);
            this.stalker = stalker;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (stalker.getDisposition() != RAVENOUS) return false;
            LivingEntity owner = stalker.getOwner();
            return owner != null && owner.isAlive() && !(owner instanceof Player player && (player.isCreative() || player.isSpectator()));
        }

        @Override
        public void start() {
            mob.setTarget(stalker.getOwner());
            super.start();
        }
    }
}
