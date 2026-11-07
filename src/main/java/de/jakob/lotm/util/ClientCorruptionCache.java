package de.jakob.lotm.util;

import de.jakob.lotm.beyonders.corruption.CorruptionAdvancementPenalty;
import de.jakob.lotm.beyonders.corruption.CorruptionDeathHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ClientCorruptionCache {

    private record Data(Map<String, CorruptionTier> permanent, Map<String, Float> temporary, String beneficialPathway, boolean immune) {  static final Data EMPTY = new Data(Map.of(), Map.of(), "", false);}

    private static volatile Data data = Data.EMPTY;

    private ClientCorruptionCache() {}

    public static void update(Map<String, Integer> permanent, Map<String, Float> temporary, String beneficialPathway, boolean immune) {
        Map<String, CorruptionTier> tiers = new LinkedHashMap<>();
        permanent.forEach((pathway, level) -> {
            CorruptionTier tier = CorruptionTier.fromLevel(level);
            if (tier != CorruptionTier.NONE) tiers.put(pathway, tier);
        });
        data = new Data(
                Collections.unmodifiableMap(tiers),
                Collections.unmodifiableMap(new LinkedHashMap<>(temporary)),
                beneficialPathway == null ? "" : beneficialPathway,
                immune);
    }

    public static void clear() { data = Data.EMPTY;}

    //permanent (Corruption Tab)

    public static Map<String, CorruptionTier> getPermanent() {
        return data.permanent();
    }

    public static CorruptionTier getTier(String pathway) {
        return data.permanent().getOrDefault(pathway, CorruptionTier.NONE);
    }

    //temporary (Corruption Meter)

    public static Map<String, Float> getTemporary() {
        return data.temporary();
    }

    public static float getTemporary(String pathway) {
        return data.temporary().getOrDefault(pathway, 0f);
    }

    /** Must stay in sync with CorruptionComponent.getMeterValue(). */
    public static float getMeterValue() {
        float total = 0f;
        for (float v : data.temporary().values()) total += v;
        return total;
    }

    //derived info for the UI
    public static String getBeneficialPathway() {
        return data.beneficialPathway();
    }
    public static boolean isImmune() {
        return data.immune();
    }
    public static float getAdvancementPenalty() {
        return CorruptionAdvancementPenalty.getTotalPenalty(data.permanent().values());
    }
    public static CorruptionTier getSurvivableTier(int sequence) {
        return CorruptionDeathHandler.getSurvivableTier(sequence);
    }
}