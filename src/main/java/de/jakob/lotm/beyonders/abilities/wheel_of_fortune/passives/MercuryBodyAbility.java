package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class MercuryBodyAbility extends PassiveAbility {
    public MercuryBodyAbility(String id) {
        super(id);
    }

    public static int bonus(LivingEntity entity) {
        PassiveAbility ability = PassiveAbilityHandler.getById("mercury_body_ability");
        if (ability == null || !ability.shouldApplyTo(entity)) return 0;
        return 6 + Math.max(0, 4 - BeyonderData.getSequence(entity));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 4));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
