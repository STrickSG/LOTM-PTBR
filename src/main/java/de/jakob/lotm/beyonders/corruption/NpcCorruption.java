package de.jakob.lotm.beyonders.corruption;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public final class NpcCorruption {
    private static final float CHANCE_OF_CORRUPTION = 0.25f;
    private NpcCorruption() {}
    public static void roll(BeyonderNPCEntity npc) {
        if (!CorruptedCharacteristics.enabled(npc.level())) return;
        int sequence = BeyonderData.getSequence(npc);
        CorruptionTier survivable = CorruptionDeathHandler.getSurvivableTier(sequence);
        if (survivable == CorruptionTier.NONE) return;
        RandomSource random = npc.getRandom();
        if (random.nextFloat() >= CHANCE_OF_CORRUPTION) return;
        int max = survivable.level();
        int totalWeight = (1 << max) - 1;
        int pick = random.nextInt(totalWeight);
        int tierLevel = 1;
        for (int level = 1; level <= max; level++) {
            int weight = 1 << (max - level);
            if (pick < weight) { tierLevel = level; break; }
            pick -= weight;
        }
        String pathway = random.nextBoolean() ? BeyonderData.getPathway(npc, true) : BeyonderData.implementedPathways.get(random.nextInt(BeyonderData.implementedPathways.size()));
        npc.getData(ModAttachments.CORRUPTION_COMPONENT).setTier(pathway, CorruptionTier.fromLevel(tierLevel));
    }
    public static void attachToDrop(BeyonderNPCEntity npc, ItemStack characteristic) {
        CorruptionComponent component = npc.getData(ModAttachments.CORRUPTION_COMPONENT);
        String best = null;
        int bestLevel = 0;
        for (Map.Entry<String, CorruptionTier> entry : component.getPermanent().entrySet()) {
            if (entry.getValue().level() > bestLevel) {
                bestLevel = entry.getValue().level();
                best = entry.getKey();
            }
        }
        if (best != null && CorruptedCharacteristics.enabled(npc.level())) {
            CorruptedCharacteristics.attach(characteristic, best, CorruptionTier.fromLevel(bestLevel));
        } else {
            CorruptedCharacteristics.stamp(characteristic);
        }
    }
}