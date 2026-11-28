package de.jakob.lotm.beyonders.corruption.ability;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.world.entity.LivingEntity;


public interface CorruptionImmunity {
    default boolean grantsCorruptionImmunity(LivingEntity holder) {
        return true;
    }
    static boolean hasImmunity(LivingEntity entity) {return LOTMCraft.passiveAbilityHandler.getPassiveAbilitiesForEntity(entity).stream().anyMatch(p -> p instanceof CorruptionImmunity immunity && immunity.grantsCorruptionImmunity(entity));}
}