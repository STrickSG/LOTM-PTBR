package de.jakob.lotm.beyonders.abilities.red_priest.passive;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.effect.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CourageAbility extends PassiveAbility {

    public static final float RESISTANCE = 0.5f;

    private static CourageAbility instance;
    private static boolean reapplying;

    public CourageAbility(String id) {
        super(id);
        instance = this;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 4));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    public static boolean has(LivingEntity entity) {
        return instance != null && instance.shouldApplyTo(entity);
    }

    /** Factor for sanity losses (SanityComponent multiplies negative changes by it). */
    public static float sanityFactor(LivingEntity entity) {
        return has(entity) ? RESISTANCE : 1f;
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide || !event.getSource().is(ModDamageTypes.MIND)) return;
        if (has(event.getEntity())) event.setAmount(event.getAmount() * RESISTANCE);
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (reapplying || event.getEntity().level().isClientSide) return;
        MobEffectInstance effect = event.getEffectInstance();
        if (effect == null || !effect.is(ModEffects.FEAR) || effect.isInfiniteDuration() || effect.getDuration() < 2) return;
        LivingEntity entity = event.getEntity();
        if (!has(entity)) return;

        event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        reapplying = true;
        try {
            entity.addEffect(new MobEffectInstance(effect.getEffect(), Math.max(1, Math.round(effect.getDuration() * RESISTANCE)),
                    effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
        } finally {
            reapplying = false;
        }
    }
}
