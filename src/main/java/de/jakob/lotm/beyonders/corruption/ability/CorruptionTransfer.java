package de.jakob.lotm.beyonders.corruption.ability;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.util.BeyonderData;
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
        CorruptionComponent component = CorruptionManager.get(target);
        String pathway = highest(component);
        if (pathway == null || component.getTier(pathway).level() > CorruptionHealing.maxLevel(caster) || !component.canLower(pathway)) return false;
        CorruptionTier tier = component.getTier(pathway);
        CorruptionManager.removePermanent(target, pathway);
        merge(caster, pathway, tier);
        return true;
    }
    public static boolean steal(ServerPlayer caster, ItemStack stack) {
        if (!roll(caster, STEAL)) return false;
        CorruptedCharacteristics.Corruption corruption = CorruptedCharacteristics.read(stack);
        if (corruption == null || corruption.tier().level() > CorruptionHealing.maxLevel(caster)) return false;
        CorruptedCharacteristics.attach(stack, "", CorruptionTier.NONE);
        merge(caster, corruption.pathway(), corruption.tier());
        return true;
    }
    public static boolean gift(ServerPlayer caster, LivingEntity target) {
        if (!roll(caster, GIFT)) return false;
        CorruptionComponent component = CorruptionManager.get(caster);
        String pathway = highest(component);
        if (pathway == null || component.getTier(pathway).level() > CorruptionHealing.maxLevel(caster) || !component.canLower(pathway)) return false;
        CorruptionTier tier = component.getTier(pathway);
        CorruptionManager.removePermanent(caster, pathway);
        merge(target, pathway, tier);
        return true;
    }
}