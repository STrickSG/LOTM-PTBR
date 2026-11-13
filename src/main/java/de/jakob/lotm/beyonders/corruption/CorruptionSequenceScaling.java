
package de.jakob.lotm.beyonders.corruption;

public final class CorruptionSequenceScaling {
    private static final float DIFF_GROWTH = 4.0f;
    private static final float MAX_MULTIPLIER = 100f;
    private CorruptionSequenceScaling() {}
    public static float getMultiplier(int sourceSequence, int targetSequence) {
        if (sourceSequence < 1 || sourceSequence > 4) return 0f;
        float multiplier = rankWeight(sourceSequence) * (float) Math.pow(DIFF_GROWTH, targetSequence - 5);
        return Math.min(multiplier, MAX_MULTIPLIER);
    }
    public static float rankWeight(int sequence) {
        return switch (sequence) {
            case 1 -> 100f;
            case 2 -> 1f;
            case 3 -> 0.25f;
            case 4 -> 0.0625f;
            default -> 0.0f;
        };
    }
    public static float getAbilityMultiplier(int sourceSequence, int targetSequence) {
        int difference = targetSequence - sourceSequence;
        if (difference == 0) return 1.0f;
        if (difference > 0) {
            return (float) Math.pow(4.0, difference);
        }

        return (float) Math.pow(0.5, -difference);
    }

}
