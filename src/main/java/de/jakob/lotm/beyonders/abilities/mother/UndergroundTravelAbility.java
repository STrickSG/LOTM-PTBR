package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.mother.earth.EarthTravel;
import de.jakob.lotm.beyonders.abilities.mother.earth.EarthTravelToggle;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public class UndergroundTravelAbility extends EarthTravelToggle {

    public UndergroundTravelAbility(String id) {
        super(id, EarthTravel.Mode.UNDERGROUND);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 5;
    }

    @Override
    protected boolean canBegin(Player player) {
        if (!player.onGround()) {
            MotherUtil.warn(player, "ability.lotmcraft.underground_travel_ability.not_on_ground");
            return false;
        }
        if (!EarthTravel.canBurrow(player)) {
            MotherUtil.warn(player, "ability.lotmcraft.underground_travel_ability.no_soil");
            return false;
        }
        return true;
    }

    @Override
    protected float emergeDamage(LivingEntity entity) {
        return 10f * multiplier(entity);
    }
}
