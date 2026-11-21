package de.jakob.lotm.beyonders.permanentWounds;

import java.util.Locale;

public enum InjuryType {
    CUT(false, 0.6f, 1.0f, true),
    BRUISE(false, 0.3f, 0.5f, false),
    LACERATION(false, 0.8f, 1.2f, true),
    PUNCTURE(false, 0.7f, 1.0f, true),
    FRACTURE(false, 1.2f, 2.0f, false),
    SPRAIN(false, 0.5f, 0.7f, false),
    BURN(false, 0.8f, 1.5f, false),
    FROSTBITE(false, 0.6f, 1.2f, false),
    SEVERED(false, 0f, 3.0f, false),
    CONCUSSION(true, 0.4f, 1.0f, false),
    INTERNAL_BLEEDING(true, 0.6f, 1.5f, true),
    ORGAN_PUNCTURE(true, 0.8f, 1.5f, true),
    ORGAN_RUPTURE(true, 1.0f, 2.0f, false);

    private static final float[] SEVERITY_LOSS = {0.05f, 0.1f, 0.2f, 0.3f, 0.45f};
    private static final int[] HEAL_MINUTES = {3, 8, 20, 45, 90};

    public final boolean internal;
    public final float lossFactor;
    public final float healFactor;
    public final boolean bleeds;

    InjuryType(boolean internal, float lossFactor, float healFactor, boolean bleeds) {
        this.internal = internal;
        this.lossFactor = lossFactor;
        this.healFactor = healFactor;
        this.bleeds = bleeds;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static InjuryType byId(String id) {
        for (InjuryType type : values()) {
            if (type.id().equals(id)) return type;
        }
        return null;
    }

    public float capacityLoss(WoundData.Severity severity) {
        if (this == SEVERED) return 1f;
        return lossFactor * SEVERITY_LOSS[severity.ordinal()];
    }

    public int healTicks(WoundData.Severity severity) {
        return Math.round(HEAL_MINUTES[severity.ordinal()] * 1200 * healFactor);
    }

    public boolean healsNaturally(WoundData.Severity severity) {
        if (this == SEVERED) return false;
        return this != ORGAN_RUPTURE || severity.ordinal() < WoundData.Severity.DANGEROUS.ordinal();
    }
}
