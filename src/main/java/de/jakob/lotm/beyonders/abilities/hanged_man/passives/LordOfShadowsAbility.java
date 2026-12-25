package de.jakob.lotm.beyonders.abilities.hanged_man.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class LordOfShadowsAbility extends PassiveAbility {

    public LordOfShadowsAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 0));
    }

    public static boolean concealed(LivingEntity entity) {
        return entity != null && PassiveAbilityHandler.getById("lord_of_shadows_ability") instanceof LordOfShadowsAbility lord && lord.shouldApplyTo(entity);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
