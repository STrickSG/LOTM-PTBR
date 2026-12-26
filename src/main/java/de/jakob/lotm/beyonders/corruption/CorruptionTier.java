package de.jakob.lotm.beyonders.corruption;

import java.util.Locale;

public enum CorruptionTier {
    NONE(0),
    MINOR(1),
    NORMAL(2),
    MAJOR(3),
    COMPLETE(4);

    public static final float PENALTY_PER_TIER = 0.05f;

    private final int level;

    CorruptionTier(int level) {
        this.level = level;
    }

    public int level() {
        return level;
    }

    public CorruptionTier next() {
        return fromLevel(Math.min(COMPLETE.level, level + 1));
    }

    public CorruptionTier previous() {
        return fromLevel(Math.max(NONE.level, level - 1));
    }

    public boolean isAbove(CorruptionTier other) {
        return level > other.level;
    }

    public float advancementPenalty() {
        return level * PENALTY_PER_TIER;
    }

    public String translationKey() {
        return "lotm.corruption.tier." + name().toLowerCase(Locale.ROOT);
    }

    public static CorruptionTier fromLevel(int level) {
        for (CorruptionTier tier : values()) if (tier.level == level) return tier;
        return level <= 0 ? NONE : COMPLETE;
    }
}