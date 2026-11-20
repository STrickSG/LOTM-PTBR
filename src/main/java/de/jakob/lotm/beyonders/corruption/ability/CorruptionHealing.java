package de.jakob.lotm.beyonders.corruption.ability;

import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class CorruptionHealing {

    private CorruptionHealing() {}
    public static int maxLevel(LivingEntity caster) {
        int survivable = CorruptionDeathHandler.getSurvivableTier(BeyonderData.getSequence(caster, false, true)).level();
        return Math.max(0, survivable - 1);
    }
    public static boolean lowerTiers(ServerPlayer target, int ceilingLevel, int steps, boolean skipSun) {
        boolean changed = false;
        for (Map.Entry<String, CorruptionTier> e : new ArrayList<>(CorruptionManager.get(target).getPermanent().entrySet())) {
            if (skipSun && e.getKey().equals("sun")) continue;
            if (e.getValue().level() > ceilingLevel) continue;
            for (int i = 0; i < steps; i++) {
                CorruptionTier before = CorruptionManager.get(target).getTier(e.getKey());
                if (before == CorruptionTier.NONE || CorruptionManager.reduceTier(target, e.getKey()) == before) break;
                changed = true;
            }
        }
        return changed;
    }
    public static boolean purify(LivingEntity caster, ServerPlayer target) {
        return lowerTiers(target, maxLevel(caster), 1, true);
    }
    public static boolean reboot(ServerPlayer target) {
        return lowerTiers(target, CorruptionTier.COMPLETE.level(), 2, false);
    }
    public static void lowerMeter(ServerPlayer target, float percent) {
        CorruptionManager.reduceTemporary(target, null, percent);
    }
    public static boolean soulSuture(LivingEntity caster, ServerPlayer target) {
        lowerMeter(target, 30f);
        boolean changed = lowerTiers(target, maxLevel(caster), 1, false);
        List<MobEffectInstance> harmful = target.getActiveEffects().stream()
                .filter(i -> i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).toList();
        harmful.forEach(i -> target.removeEffect(i.getEffect()));
        return changed || !harmful.isEmpty();
    }
}