package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.beyonders.abilities.demoness.DisasterManifestationAbility;

import java.util.HashMap;
import java.util.Map;

public class RedPriestDisasterAuthorityAbility extends DisasterManifestationAbility {

    public RedPriestDisasterAuthorityAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 0));
    }
}
