package de.jakob.lotm.entity.custom.ability_entities.demoness_pathway;

import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.UUID;

public class DemonessSnakeEntity extends PathfinderMob {
    private static final int LIFETIME = 20 * 20;
    @Nullable
    private UUID owner;

    public DemonessSnakeEntity(EntityType<? extends DemonessSnakeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    public void setOwner(LivingEntity owner) {
        this.owner = owner.getUUID();
    }

    @Nullable
    public UUID getOwnerId() {
        return owner;
    }

    @Nullable
    public LivingEntity owner() {
        if (owner == null || !(level() instanceof ServerLevel level)) return null;
        return level.getEntity(owner) instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8));
    }

    @Override
    public boolean canAttack(@NotNull LivingEntity target) {
        if (owner != null && target.getUUID().equals(owner)) return false;
        if (target instanceof DemonessSnakeEntity) return false;
        LivingEntity master = owner();
        if (master != null && AllyUtil.areAllies(master, target)) return false;
        return super.canAttack(target);
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) living.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1), this);
        return hit;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        LivingEntity master = owner();
        if (tickCount > LIFETIME || master == null || !master.isAlive()) {
            discard();
            return;
        }
        if (getTarget() != null && (!getTarget().isAlive() || !canAttack(getTarget()))) setTarget(null);
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }
}
