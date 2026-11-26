package de.jakob.lotm.beyonders.abilities.sun;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class SolarOathAbility extends SolarAuraAbility {

    public SolarOathAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("sun", 4);
    }

    @Override
    protected float getSpiritualityCost() {
        return 40;
    }

    @Override protected SunCombat.State state() { return SunCombat.State.SOLAR_OATH; }
    @Override protected Set<SunCombat.State> exclusive() { return Set.of(SunCombat.State.PRAISE_THE_SUN); }

    @Override
    protected List<Buff> selfBuffs() {
        return List.of(new Buff(MobEffects.DAMAGE_BOOST, 2), new Buff(MobEffects.MOVEMENT_SPEED, 2),
                new Buff(MobEffects.DAMAGE_RESISTANCE, 1), new Buff(MobEffects.HEALTH_BOOST, 8),
                new Buff(MobEffects.REGENERATION, 1), new Buff(MobEffects.NIGHT_VISION, 0), new Buff(MobEffects.FIRE_RESISTANCE, 0));
    }

    @Override
    protected List<Buff> allyBuffs() {
        return List.of(new Buff(MobEffects.DAMAGE_BOOST, 1), new Buff(MobEffects.MOVEMENT_SPEED, 1),
                new Buff(MobEffects.DAMAGE_RESISTANCE, 0), new Buff(MobEffects.REGENERATION, 0));
    }

    @Override protected double radius() { return SunCombat.SOLAR_OATH_RADIUS; }

    @Override
    protected float fieldDamage(LivingEntity caster) {
        return 2.5f * (float) multiplier(caster);
    }

    @Override protected String[] auraFx() { return new String[]{"solar_oath", "holy_oath", "solar_oath_field"}; }
}
