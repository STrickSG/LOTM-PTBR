package de.jakob.lotm.beyonders.corruption.characteristic;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.CorruptionComponent;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class PathwayPriorityResolver {

    private PathwayPriorityResolver() {}
    public static List<String> orderedPathways(LivingEntity entity) {
        String[] history = BeyonderData.getPathwayHistory(entity);
        Set<String> ordered = new LinkedHashSet<>();
        for (int i = history.length - 1; i >= 0; i--) {
            String p = history[i];
            if (p != null && !p.isEmpty() && !p.equals(LOTMCraft.NON_BEYONDER_PATHWAY)) ordered.add(p);
        }
        String current = BeyonderData.getPathway(entity, true);
        if (BeyonderData.isBeyonder(entity) && !current.isEmpty() && !current.equals(LOTMCraft.NON_BEYONDER_PATHWAY)) {
            ordered.add(current);
        }
        if (entity instanceof net.minecraft.server.level.ServerPlayer sp) ordered.addAll(CorruptionManager.get(sp).getHeldPathways());
        return new ArrayList<>(ordered);
    }
    @Nullable
    public static String getBeneficialPathway(LivingEntity entity, CorruptionComponent component) {
        List<String> candidates = new ArrayList<>();
        for (String pathway : orderedPathways(entity)) {
            if (component.getTier(pathway) != CorruptionTier.NONE) candidates.add(pathway);
        }
        return pickByPriority(entity, candidates, component);
    }
    @Nullable
    public static String pickTierRecipient(LivingEntity entity, List<String> tied, CorruptionComponent component) {
        return pickByPriority(entity, tied, component);
    }
    @Nullable
    private static String pickByPriority(LivingEntity entity, List<String> candidates, CorruptionComponent component) {
        if (candidates.isEmpty()) return null;
        if (candidates.size() == 1) return candidates.get(0);
        String[] history = BeyonderData.getPathwayHistory(entity);
        Comparator<String> byPriority = Comparator
                .<String>comparingInt(p -> -ageIndex(history, p))
                .thenComparingInt(p -> component.getTier(p).level())
                .thenComparing(Comparator.naturalOrder());
        return candidates.stream().min(byPriority).orElse(null);
    }
    private static int ageIndex(String[] history, String pathway) {
        for (int i = history.length - 1; i >= 0; i--) {
            if (pathway.equals(history[i])) return i;
        }
        return -1;
    }
}