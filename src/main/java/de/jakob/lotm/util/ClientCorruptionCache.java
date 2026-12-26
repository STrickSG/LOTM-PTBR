package de.jakob.lotm.util;

import de.jakob.lotm.beyonders.corruption.CorruptionAdvancementPenalty;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionDeathHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ClientCorruptionCache {
    private record Data(Map<String, CorruptionTier> permanent, Map<String, Float> temporary, String beneficialPathway, boolean immune, boolean spiritVision, Map<String, Integer> nonAdjChars) { static final Data EMPTY = new Data(Map.of(), Map.of(), "", false, false, Map.of());}
    private static volatile Data data = Data.EMPTY;
    private static volatile long controlsInvertedUntilMs = 0;
    private static volatile long forcedInvertedUntilMs = 0;
    private static volatile long inputDelayedUntilMs = 0;

    private ClientCorruptionCache() {}

    public static void update(Map<String, Integer> permanent, Map<String, Float> temporary, String beneficialPathway, boolean immune, boolean spiritVision, Map<String, Integer> nonAdjChars) {
        Map<String, CorruptionTier> tiers = new LinkedHashMap<>();
        permanent.forEach((pathway, level) -> {
            CorruptionTier tier = CorruptionTier.fromLevel(level);
            if (tier != CorruptionTier.NONE) tiers.put(pathway, tier);
        });
        data = new Data(
                Collections.unmodifiableMap(tiers),
                Collections.unmodifiableMap(new LinkedHashMap<>(temporary)),
                beneficialPathway == null ? "" : beneficialPathway,
                immune,
                spiritVision,
                Collections.unmodifiableMap(new LinkedHashMap<>(nonAdjChars)));
    }
    public static void clear() {
        data = Data.EMPTY;
        controlsInvertedUntilMs = 0;
        inputDelayedUntilMs = 0;
    }
    //permanent (Corruption Tab)
    public static Map<String, CorruptionTier> getPermanent() {return data.permanent();}
    public static CorruptionTier getTier(String pathway) {return data.permanent().getOrDefault(pathway, CorruptionTier.NONE);}
    //temporary (Corruption Meter)
    public static Map<String, Float> getTemporary() {return data.temporary();}
    public static float getTemporary(String pathway) {return data.temporary().getOrDefault(pathway, 0f);}
    public static float getMeterValue() {
        float total = 0f;
        for (float v : data.temporary().values()) total += v;
        return total;
    }
    //derived info for the UI
    public static String getBeneficialPathway() {return data.beneficialPathway();}
    public static void invertControlsFor(int ticks) {controlsInvertedUntilMs = System.currentTimeMillis() + ticks * 50L;}
    public static void delayInputsFor(int ticks) {inputDelayedUntilMs = System.currentTimeMillis() + ticks * 50L;}
    public static boolean isInputDelayed() {return System.currentTimeMillis() < inputDelayedUntilMs;}
    public static boolean isControlsInverted() {return System.currentTimeMillis() < controlsInvertedUntilMs;}
    public static void invertControlsForced(int ticks) {forcedInvertedUntilMs = System.currentTimeMillis() + ticks * 50L;}
    public static boolean isControlsForcedInverted() {return System.currentTimeMillis() < forcedInvertedUntilMs;}
    public static Map<String, Integer> getNonAdjChars() {return data.nonAdjChars();}
    public static boolean isSpiritVisionActive() {return data.spiritVision();}
    public static boolean isImmune() {return data.immune();}
    public static float getAdvancementPenalty() {return CorruptionAdvancementPenalty.getTotalPenalty(data.permanent().values());}
    public static CorruptionTier getSurvivableTier(int sequence) {return CorruptionDeathHandler.getSurvivableTier(sequence);}
}