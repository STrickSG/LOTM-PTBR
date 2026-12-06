package de.jakob.lotm.beyonders.abilities.sun.notarization.contract;
import de.jakob.lotm.util.LotmText;


public final class ContractRules {
    private ContractRules() {}
    public static final double SELECT_RANGE = 16;
    /** 15 seconds to write "Yes". */
    public static final int CONFIRM_TICKS = 15 * 20;
    public static final double NEAR_RADIUS = 10;
    public static final double DROP_RADIUS = 6;
    public static final int NEAR_GRACE_TICKS = 100;
    /** How long an opened menu may be used to submit a contract. */
    public static final int MENU_TIMEOUT_TICKS = 20 * 120;
    public static final long MIN_SECONDS = 5;

    public static final int SEAL_SECONDS = 120;
    public static final int HOLY_SEAL_SECONDS = 300;

    public static float scaling(int notarySeq, int breakerSeq, boolean holy) {
        int above = notarySeq - breakerSeq;
        int reach = holy ? 2 : 1;
        if (above <= reach) return 1f;
        return Math.max(0f, 1f - (above - reach) / 3f);
    }

    public static String formatDuration(long s) {
        if (s >= 3600 && s % 3600 == 0) { long h = s / 3600; return h + (h == 1 ? " hour" : " hours"); }
        if (s >= 60 && s % 60 == 0) { long m = s / 60; return m + (m == 1 ? " minute" : " minutes"); }
        return s + (s == 1 ? " second" : " seconds");
    }
}
