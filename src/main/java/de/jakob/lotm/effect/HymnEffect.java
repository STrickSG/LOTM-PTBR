package de.jakob.lotm.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class HymnEffect extends MobEffect {

    public HymnEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }
}
