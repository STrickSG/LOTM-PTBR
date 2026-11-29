package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collection;

public final class CorruptionAdvancementPenalty {

    private CorruptionAdvancementPenalty() {}
    public static float getTotalPenalty(LivingEntity entity) {
        if (entity.level().isClientSide()) return 0f;
        return getTotalPenalty(entity.getData(ModAttachments.CORRUPTION_COMPONENT));
    }
    public static float getTotalPenalty(CorruptionComponent component) {return getTotalPenalty(component.getPermanent().values());}

    public static float getTotalPenalty(Collection<CorruptionTier> tiers) {
        float total = 0f;
        for (CorruptionTier tier : tiers) total += tier.advancementPenalty();
        return total;
    }
}