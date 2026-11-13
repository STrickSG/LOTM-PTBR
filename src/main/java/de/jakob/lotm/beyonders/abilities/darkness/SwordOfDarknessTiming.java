package de.jakob.lotm.beyonders.abilities.darkness;

public final class SwordOfDarknessTiming {
    private SwordOfDarknessTiming() {}

    public static final int CHARGE_TICKS = 30;

    public static final int AIM_TICKS = 40;
    public static final int FIRE_AT = CHARGE_TICKS + AIM_TICKS;

    public static final double SLASH_SPEED = 1.5;
    public static final double SLASH_RANGE = 90;
    public static final double SLASH_HALF_HEIGHT = 8;

    public static final int PHASE_CHARGE = 0;
    public static final int PHASE_FIRE = 1;
}
