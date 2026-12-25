package de.jakob.lotm.beyonders.abilities.hanged_man.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hanged_man.HangedManUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class DepravedDependentsAbility extends PassiveAbility {

    public DepravedDependentsAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 1));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }
}
