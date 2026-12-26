package de.jakob.lotm.beyonders.abilities.sun;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class PraiseTheSunAbility extends SolarAuraAbility {

    public PraiseTheSunAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("sun", 2);
    }

    @Override
    protected float getSpiritualityCost() {
        return 150;
    }

    @Override protected SunCombat.State state() { return SunCombat.State.PRAISE_THE_SUN; }
    @Override protected Set<SunCombat.State> exclusive() { return Set.of(SunCombat.State.SOLAR_OATH); }

    @Override
    protected List<Buff> selfBuffs() {
        return List.of(new Buff(MobEffects.HEALTH_BOOST, 19), new Buff(MobEffects.MOVEMENT_SPEED, 3),
                new Buff(MobEffects.DAMAGE_BOOST, 3), new Buff(MobEffects.DAMAGE_RESISTANCE, 1),
                new Buff(MobEffects.REGENERATION, 2), new Buff(MobEffects.NIGHT_VISION, 0), new Buff(MobEffects.FIRE_RESISTANCE, 0),
                new Buff(MobEffects.JUMP, 1));
    }

    @Override protected List<Buff> allyBuffs() { return List.of(); }
    @Override protected double radius() { return 0; }
    @Override protected float fieldDamage(LivingEntity caster) { return 0; }
    @Override protected String[] auraFx() { return new String[]{"praise_the_sun", "holy_oath"}; }
}
