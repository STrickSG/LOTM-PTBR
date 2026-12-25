package de.jakob.lotm.beyonders.abilities.sun.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SolarResistanceAbility extends PassiveAbility {

    private static SolarResistanceAbility instance;

    public SolarResistanceAbility(String id) {
        super(id);
        instance = this;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 2));
    }

    public static boolean has(LivingEntity e) {
        return instance != null && BeyonderData.isBeyonder(e) && instance.shouldApplyTo(e);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || entity.tickCount % 20 != 0) return;
        SunPurity.purify(entity, entity, 60);
        entity.setTicksFrozen(0);
        entity.removeEffect(MobEffects.BLINDNESS);
        entity.removeEffect(MobEffects.DARKNESS);
        entity.removeEffect(MobEffects.WITHER);
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        LivingEntity e = event.getEntity();
        if (!has(e)) return;
        var effect = event.getEffectInstance().getEffect();
        boolean alwaysBlocked = effect.is(MobEffects.BLINDNESS) || effect.is(MobEffects.DARKNESS) || effect.is(MobEffects.WITHER);
        boolean evilSource = event.getEffectSource() instanceof LivingEntity src && SunPurity.isEvil(src)
                && effect.value().getCategory() == MobEffectCategory.HARMFUL;
        if (alwaysBlocked || evilSource) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }
}
