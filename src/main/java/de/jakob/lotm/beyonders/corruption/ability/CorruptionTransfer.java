package de.jakob.lotm.beyonders.corruption.ability;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.util.BeyonderData;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public final class CorruptionTransfer {
    private static final float[] STEAL = {75, 65, 50, 35, 25, 15, 10, 0, 0, 0};
    private static final float[] GIFT = {3, 2.75f, 2.5f, 2, 1.5f, 1, 1, 0, 0, 0};
    private CorruptionTransfer() {}

    private static boolean roll(ServerPlayer caster, float[] table) {
        int sequence = BeyonderData.getSequence(caster, false, true);
        return sequence <= 9 && caster.getRandom().nextFloat() * 100f < table[sequence];
    }

    private static String highest(CorruptionComponent component) {
        String best = null;
        int level = 0;
        for (Map.Entry<String, CorruptionTier> e : component.getPermanent().entrySet()) if (e.getValue().level() > level) { level = e.getValue().level(); best = e.getKey(); }
        return best;
    }
    private static void merge(LivingEntity receiver, String pathway, CorruptionTier incoming) {
        CorruptionTier existing = CorruptionManager.get(receiver).getTier(pathway);
        CorruptionTier result = existing == incoming ? incoming.next() : (incoming.isAbove(existing) ? incoming : existing);
        CorruptionManager.setPermanentTier(receiver, pathway, result);
    }
    public static boolean steal(ServerPlayer caster, ServerPlayer target) {
        if (!roll(caster, STEAL)) return false;
        String pathway = stealablePathway(caster, target);
        if (pathway == null) return false;
        int taken = lowerToFloor(target, pathway);
        if (taken <= 0) return false;
        merge(caster, pathway, CorruptionTier.fromLevel(taken));
        return true;
    }
    @Nullable
    private static String lowerablePathway(ServerPlayer holder, int max) {
        CorruptionComponent component = CorruptionManager.get(holder);
        String best = null;
        int bestLevel = 0;
        for (Map.Entry<String, CorruptionTier> e : component.getPermanent().entrySet()) {
            int level = e.getValue().level();
            if (level <= max && component.canLower(e.getKey()) && level > bestLevel) {
                bestLevel = level;
                best = e.getKey();
            }
        }
        return best;
    }
    private static int lowerToFloor(ServerPlayer holder, String pathway) {
        int start = CorruptionManager.get(holder).getTier(pathway).level();
        CorruptionComponent component;
        CorruptionTier before;
        do {
            component = CorruptionManager.get(holder);
            before = component.getTier(pathway);
        } while (before.isAbove(component.lockedFloor(pathway)) && CorruptionManager.reduceTier(holder, pathway) != before);
        return start - CorruptionManager.get(holder).getTier(pathway).level();
    }
    public static boolean steal(ServerPlayer caster, ItemStack stack) {
        if (!roll(caster, STEAL)) return false;
        CorruptedCharacteristics.Corruption corruption = CorruptedCharacteristics.read(stack);
        if (corruption == null || corruption.tier().level() > CorruptionHealing.maxLevel(caster)) return false;
        CorruptedCharacteristics.attach(stack, "", CorruptionTier.NONE);
        merge(caster, corruption.pathway(), corruption.tier());
        return true;
    }
    @Nullable
    public static String giftablePathway(ServerPlayer caster) {
        return lowerablePathway(caster, CorruptionHealing.maxLevel(caster));
    }
    @Nullable
    public static String stealablePathway(ServerPlayer caster, ServerPlayer target) {
        return lowerablePathway(target, CorruptionHealing.maxLevel(caster));
    }
    public static boolean gift(ServerPlayer caster, @Nullable LivingEntity target) {
        if (target == null || !roll(caster, GIFT)) return false;
        String pathway = giftablePathway(caster);
        if (pathway == null) return false;
        int given = lowerToFloor(caster, pathway);
        if (given <= 0) return false;
        merge(target, pathway, CorruptionTier.fromLevel(given));
        return true;
    }
}