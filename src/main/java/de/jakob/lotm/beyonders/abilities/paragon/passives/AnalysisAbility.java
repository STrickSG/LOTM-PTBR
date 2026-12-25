package de.jakob.lotm.beyonders.abilities.paragon.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class AnalysisAbility extends PassiveAbility {
    public AnalysisAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 0));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    public static boolean immune(LivingEntity entity) {
        return entity != null && LOTMCraft.passiveAbilityHandler.getPassiveAbilitiesForEntity(entity).stream().anyMatch(ability -> ability instanceof AnalysisAbility);
    }
}
