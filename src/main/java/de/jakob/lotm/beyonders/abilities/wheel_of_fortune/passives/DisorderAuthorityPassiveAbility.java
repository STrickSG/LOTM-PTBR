package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class DisorderAuthorityPassiveAbility extends PassiveAbility {
    public DisorderAuthorityPassiveAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 3));
    }

    public static boolean immune(LivingEntity entity) {
        return applies(entity);
    }

    public static boolean skipsAoe(LivingEntity entity) {
        return applies(entity);
    }

    private static boolean applies(LivingEntity entity) {
        PassiveAbility ability = PassiveAbilityHandler.getById("disorder_authority_passive_ability");
        return ability != null && ability.shouldApplyTo(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
