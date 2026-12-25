package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.DevouringDarknessEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class DevouringDarknessAbility extends Ability {

    public DevouringDarknessAbility(String id) {
        super(id, 90f, "darkness");
        hasOptimalDistance = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 4000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        DevouringDarknessEntity darkness = new DevouringDarknessEntity(ModEntities.DEVOURING_DARKNESS.get(), serverLevel, entity);
        darkness.setPos(entity.position());
        serverLevel.addFreshEntity(darkness);
    }
}
