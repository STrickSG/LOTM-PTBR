package de.jakob.lotm.beyonders.abilities.sun;

import java.util.HashMap;
import java.util.Map;

public class SunEmbodimentAbility extends SolarFormAbility {

    public SunEmbodimentAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    protected float getSpiritualityCost() {
        return 400;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 0));
    }

    @Override protected SolarRadiance.Tier tier() { return SolarRadiance.Tier.EMBODIMENT; }
    @Override protected SunCombat.State state() { return SunCombat.State.SUN_EMBODIMENT; }
    @Override protected double meltRadius() { return 40; }
    @Override protected boolean setsDay() { return true; }
    @Override protected String formName() { return "embodiment"; }
    @Override protected boolean ignitesDimension() { return true; }
}
