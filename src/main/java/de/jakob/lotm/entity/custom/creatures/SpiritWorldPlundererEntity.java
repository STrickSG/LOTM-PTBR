package de.jakob.lotm.entity.custom.creatures;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class SpiritWorldPlundererEntity extends BeyonderCreatureEntity {
    public SpiritWorldPlundererEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 11;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return creatureAttributes(45.0, 7.0, 0.3, 2.0);
    }

    @Override
    protected Movement movement() {
        return Movement.FLYING;
    }

    @Override
    protected void registerGoals() {
        addMovementGoals();
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void onHit(@NotNull LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0), this);
    }
}
