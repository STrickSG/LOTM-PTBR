package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.Affliction;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class DiseaseAbility extends ToggleAbility {

    public static final String SLOT = "disease";

    public DiseaseAbility(String id) {
        super(id, "disease");
        tickRate = 20;
        optimalDistance = 12f;
        interactionRadius = 30;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 35;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        Affliction.startCloud(SLOT, new Affliction.Cloud(entity, Affliction.Type.DISEASE, null, sequence, multiplier(entity),
                30, 2.0, false, 0));
        DemonessUtil.msg(entity, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.disease.on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!level.isClientSide && Affliction.cloud(entity, SLOT) == null) start(level, entity);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        Affliction.stopCloud(entity, SLOT);
        DemonessUtil.msg(entity, DemonessUtil.PLAGUE_COLOR, "ability.lotmcraft.disease.off");
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 20) && !isActiveForEntity(entity);
    }
}
