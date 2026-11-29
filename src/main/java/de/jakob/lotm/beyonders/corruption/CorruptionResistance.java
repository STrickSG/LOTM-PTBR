
package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.util.AuthorityResistanceManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.world.entity.LivingEntity;

public final class CorruptionResistance {

    private CorruptionResistance() {}

    public static float multiplier(LivingEntity entity) {
        String pathway = BeyonderData.getPathway(entity, true);
        int sequence = BeyonderData.getSequence(entity, false, true);
        return AuthorityResistanceManager.getResistance(entity, ModDamageTypes.CORRUPTION, pathway, sequence);
    }
    public static boolean ignores(LivingEntity entity, String pathway) {
        return pathway.equals("abyss")
                && BeyonderData.getPathway(entity, true).equals("abyss")
                && BeyonderData.getSequence(entity, false, true) == 0;
    }
}
