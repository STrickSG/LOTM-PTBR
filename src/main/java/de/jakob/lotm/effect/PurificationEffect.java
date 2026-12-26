package de.jakob.lotm.effect;

import de.jakob.lotm.beyonders.artifacts.ArtifactDurability;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class PurificationEffect extends MobEffect {

    private static final int PULSE = 10;
    private static final float DIGESTION_DRAIN = 0.001f;
    private static final float[] CAST_DAMAGE = {22.2f, 16.4f, 13.3f, 9.8f, 9.3f, 6.2f, 5.3f, 4.9f, 4.4f, 2.2f};
    private static final float PULSES_PER_CAST = 32f;

    protected PurificationEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
        if (livingEntity.level().isClientSide) return true;
        ArtifactDurability.purify(livingEntity, 1 + amplifier);
        if (SunPurity.isHostile(livingEntity)) {
            float damage = CAST_DAMAGE[Mth.clamp(SunPurity.purifierSequence(livingEntity), 0, 9)] * (amplifier + 1) / PULSES_PER_CAST;
            livingEntity.hurt(ModDamageTypes.source(livingEntity.level(), ModDamageTypes.PURIFICATION), damage);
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
