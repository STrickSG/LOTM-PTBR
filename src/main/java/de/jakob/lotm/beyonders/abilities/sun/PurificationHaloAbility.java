package de.jakob.lotm.beyonders.abilities.sun;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Map;

public class PurificationHaloAbility extends SolarAuraAbility {

    public PurificationHaloAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("sun", 5);
    }

    @Override
    protected float getSpiritualityCost() {
        return 20;
    }

    @Override protected SunCombat.State state() { return SunCombat.State.PURIFICATION_HALO; }

    @Override
    protected List<Buff> selfBuffs() {
        return List.of(new Buff(MobEffects.DAMAGE_BOOST, 1), new Buff(MobEffects.MOVEMENT_SPEED, 2),
                new Buff(MobEffects.DAMAGE_RESISTANCE, 0), new Buff(MobEffects.HEALTH_BOOST, 6),
                new Buff(MobEffects.REGENERATION, 1), new Buff(MobEffects.NIGHT_VISION, 0));
    }

    @Override
    protected List<Buff> allyBuffs() {
        return List.of(new Buff(MobEffects.DAMAGE_BOOST, 1), new Buff(MobEffects.MOVEMENT_SPEED, 1));
    }

    @Override protected double radius() { return 15; }

    @Override
    protected float fieldDamage(LivingEntity caster) {
        return 1.5f * (float) multiplier(caster);
    }

    @Override protected String[] auraFx() { return new String[]{"sun_halo", "holy_oath", "purification_halo_field"}; }
}
