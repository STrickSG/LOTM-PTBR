package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

/** Shared settings/utilities extracted from BloodSpikeEntity and BloodClawGeometry so the effect is standalone. */
public final class BloodShared {
    private BloodShared() {}

    /** Splash without "waves" (fan-shaped sheets of blood): drops, mist and splats remain. */
    static final BloodSprayEffect.Settings NO_WAVES = createNoWaves();

    private static BloodSprayEffect.Settings createNoWaves() {
        BloodSprayEffect.Settings s = new BloodSprayEffect.Settings();
        s.reach = 1.0;
        s.coneAngleDeg = 55.0;
        s.sheets = 0;
        s.coreSheets = 0;
        s.sheetHeight = 0.6;
        s.upward = 0.8;
        s.drops = 60;
        s.mist = 8;
        s.splats = 30;
        s.splatDistance = 4.0;
        return s;
    }

    public static float hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0F;
    }
}
