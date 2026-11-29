package de.jakob.lotm.effect;

import de.jakob.lotm.beyonders.abilities.demoness.common.BlackFlame;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

public class FrostbiteEffect extends DemonessEffect {

    public FrostbiteEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return true;
        if (entity.isOnFire() || BlackFlame.isBurning(entity)) return false;
        if (amplifier >= 4) entity.setTicksFrozen(Math.max(entity.getTicksFrozen(), 130));
        return true;
    }
}
