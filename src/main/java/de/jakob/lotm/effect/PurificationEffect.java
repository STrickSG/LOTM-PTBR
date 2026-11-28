package de.jakob.lotm.effect;

import de.jakob.lotm.beyonders.artifacts.ArtifactDurability;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class PurificationEffect extends MobEffect {

    private static final int PULSE = 10;
    private static final float DIGESTION_DRAIN = 0.001f;

    protected PurificationEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
        if (livingEntity.level().isClientSide) return true;
        ArtifactDurability.purify(livingEntity, 1 + amplifier);
        if (SunPurity.isHostile(livingEntity)) {
            livingEntity.hurt(ModDamageTypes.source(livingEntity.level(), ModDamageTypes.PURIFICATION), (amplifier + 1) * 2.5f);
            SunPurity.drainDigestion(livingEntity, DIGESTION_DRAIN * (amplifier + 1));
            return true;
        }
        SunPurity.cleanse(livingEntity, null, SunPurity.purifierSequence(livingEntity));
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % PULSE == 0;
    }
}
