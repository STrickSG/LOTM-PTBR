package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.goals.NPCAI;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class LifeDeprivationAbility extends SelectableAbility {

    public LifeDeprivationAbility(String id) {
        super(id, 0.5f);
        hasOptimalDistance = false;
        canBeShared = false;
        canBeCopied = false;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.life_deprivation.trial_of_death", "ability.lotmcraft.life_deprivation.trial_of_losing_control"};
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return sequence <= 2 ? getAllAbilityNames() : new String[]{getAllAbilityNames()[0]};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        TrialToggleAbility trial = TrialToggleAbility.get(abilityIndex == 1 ? TrialToggleAbility.MADNESS_ID : TrialToggleAbility.DEATH_ID);
        if (trial != null) trial.toggle(serverLevel, entity);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity) || TrialToggleAbility.activeTrial(entity) != null) return -1;
        return npcPick(entity, 0, 1);
    }
}
