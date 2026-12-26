package de.jakob.lotm.beyonders.abilities.sun;

import java.util.HashMap;
import java.util.Map;

public class SolarEnvoyAbility extends SolarFormAbility {

    public SolarEnvoyAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    protected float getSpiritualityCost() {
        return 150;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 2));
    }

    @Override protected SolarRadiance.Tier tier() { return SolarRadiance.Tier.ENVOY; }
    @Override protected SunCombat.State state() { return SunCombat.State.SOLAR_ENVOY; }
    @Override protected double meltRadius() { return 25; }
}
