package de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities;

import net.minecraft.util.Mth;

public final class QuakeProfile {

    public static final float WAVE_SPEED = 0.85f;
    public static final int WAVE_INTERVAL = 18;

    private static final float FORESHOCK_END = 0.12f;
    private static final float MAIN_END = 0.55f;

    private QuakeProfile() {
    }

    public static float intensity(float tick, int duration, long seed) {
        if (duration <= 0 || tick < 0 || tick > duration) return 0;
        float t = tick / duration;
        if (t < FORESHOCK_END) {
            float flicker = 0.5f + 0.5f * Mth.sin(tick * 0.9f + seed % 7);
            return 0.12f + 0.18f * (t / FORESHOCK_END) * flicker;
        }
        if (t < MAIN_END) {
            float ramp = Mth.clamp((t - FORESHOCK_END) / 0.05f, 0f, 1f);
            float surge = 0.85f + 0.15f * Mth.sin(tick * 0.31f + seed % 13);
            return Mth.lerp(ramp, 0.3f, 1f) * surge;
        }
        float decay = 1f - (t - MAIN_END) / (1f - MAIN_END);
        float base = 0.55f * decay * decay;
        float aftershock = 0;
        for (int i = 0; i < 3; i++) {
            float at = MAIN_END + (1f - MAIN_END) * (0.2f + 0.25f * i + ((seed >> (i * 5)) & 7) * 0.01f);
            float distance = Math.abs(t - at) * 30f;
            aftershock = Math.max(aftershock, (0.55f - i * 0.12f) * Math.max(0, 1 - distance));
        }
        return Math.min(1f, base + aftershock);
    }

    public static boolean emitsWaves(float tick, int duration) {
        float t = tick / Math.max(1, duration);
        return t >= FORESHOCK_END && t < 0.85f;
    }

    public static int mainShockStart(int duration) {
        return (int) (duration * FORESHOCK_END);
    }

    public static float feltRadius(float radius) {
        return radius * 2.2f + 16;
    }

    public static float falloff(double distance, float radius) {
        if (distance <= radius) return 1f - 0.35f * (float) (distance / Math.max(1, radius));
        float felt = feltRadius(radius);
        if (distance >= felt) return 0;
        return 0.65f * (1f - (float) ((distance - radius) / (felt - radius)));
    }
}
