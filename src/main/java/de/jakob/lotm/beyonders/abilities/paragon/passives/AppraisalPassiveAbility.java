package de.jakob.lotm.beyonders.abilities.paragon.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class AppraisalPassiveAbility extends PassiveAbility {
    private static final float BACKLASH_SKIP_CHANCE = 0.5f;
    private static final int MASTERY_SEQUENCE = 3;

    public AppraisalPassiveAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 7));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    private static boolean isAppraiser(LivingEntity entity) {
        return LOTMCraft.passiveAbilityHandler.getPassiveAbilitiesForEntity(entity).stream().anyMatch(ability -> ability instanceof AppraisalPassiveAbility);
    }

    public static boolean nullifiesArtifacts(LivingEntity entity) {
        return isAppraiser(entity) && BeyonderData.getSequence(entity) <= MASTERY_SEQUENCE;
    }

    public static boolean freeEnchanting(LivingEntity entity) {
        return nullifiesArtifacts(entity);
    }

    public static boolean avoidsBacklash(LivingEntity entity) {
        if (!isAppraiser(entity)) return false;
        return BeyonderData.getSequence(entity) <= MASTERY_SEQUENCE || entity.getRandom().nextFloat() < BACKLASH_SKIP_CHANCE;
    }
}
