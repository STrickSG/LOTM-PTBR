package de.jakob.lotm.beyonders.abilities.sun;

import java.util.HashMap;
import java.util.Map;

public class SunAbility extends SolarFormAbility {

    public SunAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    protected float getSpiritualityCost() {
        return 100;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 1));
    }

    @Override protected SolarRadiance.Tier tier() { return SolarRadiance.Tier.SUN; }
    @Override protected SunCombat.State state() { return SunCombat.State.SUN; }
    @Override protected double meltRadius() { return 32; }
    @Override protected boolean setsDay() { return true; }
    @Override protected String formName() { return "sun"; }
}
