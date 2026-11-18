package de.jakob.lotm.beyonders.abilities.paragon.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import de.jakob.lotm.beyonders.abilities.error.DecryptionAbility;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public class AppraisalPassiveAbility extends PassiveAbility {
    private static final int MASTERY_SEQUENCE = 3;
    private static final float NEGATIVE_REDUCTION = 0.5f;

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

    public static boolean immuneTo(LivingEntity entity, int artifactSequence) {
        if (!isAppraiser(entity)) return false;
        return BeyonderData.getSequence(entity) <= MASTERY_SEQUENCE || entity.getRandom().nextFloat() < NEGATIVE_REDUCTION;
    }

    public static boolean foresees(Player player, int artifactSequence) {
        if (!BeyonderData.isBeyonder(player) || BeyonderData.getSequence(player) > artifactSequence) return false;
        return isAppraiser(player) || DecryptionAbility.isDecrypting(player);
    }

    public static boolean freeEnchanting(LivingEntity entity) {
        return isAppraiser(entity) && BeyonderData.getSequence(entity) <= MASTERY_SEQUENCE;
    }
}
