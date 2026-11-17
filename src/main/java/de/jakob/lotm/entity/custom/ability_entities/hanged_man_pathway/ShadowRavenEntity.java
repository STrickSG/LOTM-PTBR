package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import de.jakob.lotm.rendering.hanged_man.HangedManClientFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ShadowRavenEntity extends HangedManSummonEntity {

    private boolean fxStarted;
    private int attackCooldown;
    private float divePitch;
    private float divePitchO;
    private double orbitAngle;

    public ShadowRavenEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        orbitAngle = random.nextDouble() * Math.PI * 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14)
                .add(Attributes.MOVEMENT_SPEED, 0.4)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new DefendOwnerGoal(this));
        targetSelector.addGoal(2, new HurtByTargetGoal(this));
    }

    public float getDivePitch() {
        return Mth.lerp(0.5f, divePitchO, divePitch);
    }

    @Override
    public void tick() {
        super.tick();
        divePitchO = divePitch;
        if (level().isClientSide) {
            if (!fxStarted && tickCount > 1) fxStarted = HangedManClientFx.attachAtFeet(this, "shadow_body_wisps", 0.45);
            Vec3 motion = getDeltaMovement();
            divePitch = Mth.clamp((float) -motion.y * 1.5f, -0.6f, 0.9f);
            return;
        }
        if (attackCooldown > 0) attackCooldown--;
        LivingEntity target = getTarget();
        if (target != null && (!target.isAlive() || !canAttack(target))) {
            setTarget(null);
            target = null;
        }
        Vec3 goal;
        double speed;
        if (target != null) {
            Vec3 aim = target.position().add(0, target.getBbHeight() * 0.6, 0);
            if (attackCooldown > 12) {
                orbitAngle += 0.12;
                goal = aim.add(Math.cos(orbitAngle) * 4, 2.5, Math.sin(orbitAngle) * 4);
                speed = 0.45;
            } else {
                goal = aim;
                speed = 0.75;
            }
            if (attackCooldown == 0 && distanceToSqr(aim) < 2.2 && level() instanceof ServerLevel serverLevel) {
                LivingEntity owner = getOwner();
                HangedManUtil.shadowHit(serverLevel, owner != null ? owner : this, target, summonDamage);
                playSound(SoundEvents.PHANTOM_BITE, 0.8f, 0.6f);
                attackCooldown = 30;
            }
        } else {
            LivingEntity owner = getOwner();
            if (owner == null) {
                goal = position();
                speed = 0.1;
            } else {
                orbitAngle += 0.06;
                goal = owner.position().add(Math.cos(orbitAngle) * 2.4, owner.getBbHeight() + 1.2 + Math.sin(tickCount * 0.1) * 0.3, Math.sin(orbitAngle) * 2.4);
                speed = 0.35;
            }
        }
        Vec3 diff = goal.subtract(position());
        Vec3 desired = diff.lengthSqr() > 1.0E-4 ? diff.normalize().scale(Math.min(speed, diff.length() * 0.5)) : Vec3.ZERO;
        Vec3 motion = getDeltaMovement().lerp(desired, 0.2);
        setDeltaMovement(motion);
        if (motion.horizontalDistanceSqr() > 1.0E-4) {
            float yaw = (float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90f;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
        }
    }

    @Override
    public void travel(Vec3 input) {
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 1.6f;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }
}
