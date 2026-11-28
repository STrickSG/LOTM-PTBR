
package de.jakob.lotm.beyonders.corruption.source;

public final class CorruptionSequenceScaling {
    private static final float NONE = 0f;
    private static final float FIFTEEN_SECONDS = 100f / 15f;
    private static final float FIVE_SECONDS = 100f / 5f;
    private static final float INSTANT = 100f;
    private CorruptionSequenceScaling() {}
    public static float getMultiplier(int sourceSequence, int targetSequence) {
        if (sourceSequence < 1 || sourceSequence > 4) return NONE;

        return switch (targetSequence) {
            case 1, 2 -> NONE;
            case 3 -> switch (sourceSequence) {
                case 1 -> FIFTEEN_SECONDS;
                default -> NONE;
            };
            case 4 -> switch (sourceSequence) {
                case 1 -> FIVE_SECONDS;
                case 2 -> FIFTEEN_SECONDS;
                default -> NONE;
            };
            case 5 -> switch (sourceSequence) {
                case 1, 2 -> INSTANT;
                case 3 -> FIFTEEN_SECONDS;
                default -> NONE;
            };
            case 6 -> switch (sourceSequence) {
                case 1, 2 -> INSTANT;
                case 3 -> FIVE_SECONDS;
                case 4 -> FIFTEEN_SECONDS;
                default -> NONE;
            };
            case 7 -> switch (sourceSequence) {
                case 1, 2, 3 -> INSTANT;
                case 4 -> FIVE_SECONDS;
                default -> NONE;
            };
            default -> INSTANT;
        };
    }
    public static float getAbilityMultiplier(int sourceSequence, int targetSequence) {
        int difference = targetSequence - sourceSequence;
        if (difference == 0) return 1.0f;
        if (difference > 0) {
            return (float) Math.pow(2.0, difference);
        }
        return (float) Math.pow(0.25, -difference);
    }

}
