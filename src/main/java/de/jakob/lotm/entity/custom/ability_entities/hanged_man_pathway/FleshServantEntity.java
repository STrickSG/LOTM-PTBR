package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public class FleshServantEntity extends HangedManSummonEntity {

    private static final int FUSE = 24;
    private static final EntityDataAccessor<Integer> SWELL = SynchedEntityData.defineId(FleshServantEntity.class, EntityDataSerializers.INT);

    private int swellO;
    private boolean detonated;

    public FleshServantEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 90)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.ATTACK_DAMAGE, 12)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SWELL, -1);
    }

    public float getSwell(float partialTick) {
        int swell = entityData.get(SWELL);
        if (swell < 0) return 0f;
        return Mth.clamp(Mth.lerp(partialTick, swellO, swell) / FUSE, 0f, 1f);
    }

    public void ignite() {
        if (entityData.get(SWELL) < 0) {
            entityData.set(SWELL, 0);
            playSound(SoundEvents.SLIME_SQUISH, 1.5f, 0.4f);
        }
    }

    @Override
    public void tick() {
        int swell = entityData.get(SWELL);
        swellO = Math.max(0, swell);
        super.tick();
        if (level().isClientSide || swell < 0) return;
        getNavigation().stop();
        entityData.set(SWELL, swell + 1);
        if (swell + 1 >= FUSE) explode();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!(level() instanceof ServerLevel serverLevel) || !(target instanceof LivingEntity living)) return false;
        swing(InteractionHand.MAIN_HAND);
        LivingEntity owner = getOwner();
        boolean hurt = HangedManUtil.fleshHit(serverLevel, owner != null ? owner : this, living, summonDamage);
        if (hurt) {
            living.knockback(0.9, getX() - living.getX(), getZ() - living.getZ());
            living.push(0, 0.25, 0);
            playSound(SoundEvents.RAVAGER_ATTACK, 0.9f, 0.7f);
        }
        return hurt;
    }

    private void explode() {
        if (detonated || !(level() instanceof ServerLevel serverLevel)) return;
        detonated = true;
        LivingEntity owner = getOwner();
        FleshBombEntity.detonate(serverLevel, owner, position().add(0, 0.6, 0), summonDamage * 1.6f);
        FxHandler.play(serverLevel, "flesh_bomb_explode", position(), 1.6);
        discard();
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !detonated) {
            explode();
            return;
        }
        super.die(source);
    }

    @Override
    protected String dissipateEffect() {
        return "blood_melt";
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.55f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }
}
