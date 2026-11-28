package de.jakob.lotm.beyonders.abilities.mother.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

/** Applied from {@code MotherPathwayEvents}. */
public class PoisonousBodyAbility extends PassiveAbility {
    private static PoisonousBodyAbility instance;

    public PoisonousBodyAbility(String id) {
        super(id);
        instance = this;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 6));
    }

    public static boolean has(LivingEntity entity) {
        return instance != null && BeyonderData.isBeyonder(entity) && instance.shouldApplyTo(entity);
    }

    public static int amplifier(int seq) {
        if (seq >= 6) return 0;
        if (seq >= 4) return 1;
        if (seq >= 2) return 2;
        return seq == 1 ? 3 : 4;
    }

    public static void poison(LivingEntity mother, LivingEntity victim) {
        if (victim == mother || !victim.isAlive()) return;
        int seq = BeyonderData.getSequence(mother);
        int ticks = 20 * (4 + Math.max(0, 6 - seq));
        MobEffectInstance current = victim.getEffect(MobEffects.POISON);
        int amp = amplifier(seq);
        if (current != null && current.getAmplifier() > amp) return;
        victim.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, amp), mother);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
