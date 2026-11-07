package de.jakob.lotm.beyonders.corruption;


public final class CorruptionSequenceScaling {
    public static final float DIFF_GROWTH = 2.1f;
    public static final float MIN_MULTIPLIER = 0.05f;
    public static final float MAX_MULTIPLIER = 133.33f;
    private CorruptionSequenceScaling() {}
    public static float getMultiplier(int sourceSequence, int targetSequence) {
        int difference = targetSequence - sourceSequence;   // > 0: the source outranks the target
        double multiplier = rankWeight(sourceSequence) * Math.pow(DIFF_GROWTH, difference);
        return (float) Math.clamp(multiplier, MIN_MULTIPLIER, MAX_MULTIPLIER);
    }
    public static float rankWeight(int sequence) {
        return switch (sequence) {
            case 0 -> 16.0f;
            case 1 -> 8.0f;
            case 2 -> 4.0f;
            case 3 -> 2.0f;
            case 4 -> 1.0f;
            case 5 -> 0.5f;
            case 6 -> 0.3f;
            case 7 -> 0.2f;
            case 8 -> 0.15f;
            case 9 -> 0.1f;
            default -> 0.1f;
        };
    }
}