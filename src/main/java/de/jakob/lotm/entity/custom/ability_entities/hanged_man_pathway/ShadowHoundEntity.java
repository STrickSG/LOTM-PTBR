package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.rendering.hanged_man.HangedManClientFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public class ShadowHoundEntity extends HangedManSummonEntity {

    private boolean fxStarted;

    public ShadowHoundEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && !fxStarted && tickCount > 1) {
            fxStarted = HangedManClientFx.attachAtFeet(this, "shadow_body_wisps", 0.8);
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        if (!(level() instanceof ServerLevel serverLevel) || !(target instanceof LivingEntity living)) return super.doHurtTarget(target);
        LivingEntity owner = getOwner();
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        boolean hurt = HangedManUtil.shadowHit(serverLevel, owner != null ? owner : this, living, summonDamage);
        if (hurt) {
            living.knockback(0.4, getX() - living.getX(), getZ() - living.getZ());
            playSound(SoundEvents.WOLF_GROWL, 0.8f, 0.5f);
        }
        return hurt;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WOLF_GROWL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    public float getVoicePitch() {
        return 0.45f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }
}
