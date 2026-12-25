package de.jakob.lotm.beyonders.abilities.hanged_man;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway.DarknessOceanEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class OceanOfDarknessAbility extends Ability {

    public OceanOfDarknessAbility(String id) {
        super(id, 45f, "darkness");
        optimalDistance = 10.0f;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HangedManUtil.PATHWAY, 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 3000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        DarknessOceanEntity ocean = new DarknessOceanEntity(ModEntities.DARKNESS_OCEAN.get(), serverLevel, entity);
        ocean.setPos(entity.position());
        serverLevel.addFreshEntity(ocean);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 25);
    }
}
