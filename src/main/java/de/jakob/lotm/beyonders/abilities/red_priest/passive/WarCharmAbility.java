package de.jakob.lotm.beyonders.abilities.red_priest.passive;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class WarCharmAbility extends PassiveAbility {

    private static final int REFRESH = 100;

    public WarCharmAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 2));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || entity.tickCount % 40 != 0) return;
        MobEffectInstance current = entity.getEffect(MobEffects.HERO_OF_THE_VILLAGE);
        if (current != null && current.getDuration() > REFRESH) return;
        entity.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, REFRESH * 2, 0, true, false, true));
    }
}
