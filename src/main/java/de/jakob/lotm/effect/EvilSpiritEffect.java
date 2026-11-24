package de.jakob.lotm.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

public class EvilSpiritEffect extends MobEffect {

    public EvilSpiritEffect(int color) {
        super(MobEffectCategory.NEUTRAL, color);
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide) {
            if (entity.isOnFire() && !entity.isInLava()) entity.clearFire();
            entity.fallDistance = 0;
        }
        if (entity.getDeltaMovement().y < -0.12) {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0.6, 1));
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
