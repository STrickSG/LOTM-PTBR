package de.jakob.lotm.beyonders.corruption.source;

import de.jakob.lotm.beyonders.corruption.CorruptionSource;
import de.jakob.lotm.beyonders.corruption.CorruptionTarget;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public record LowSanityCorruptionSource(float sanity, @Nullable String damagePathway) implements CorruptionSource {

    public static final float THRESHOLD = 0.2f;
    @Override
    public float getBaseAmount() {
        float severity = Mth.clamp(1f - sanity / THRESHOLD, 0f, 1f);
        return 0.5f + 1.5f * severity;
    }
    @Override
    public CorruptionTarget getTargetMode() {return damagePathway == null ? CorruptionTarget.CURRENT_PATHWAY : CorruptionTarget.SPECIFIC_PATHWAY;}
    @Override
    @Nullable
    public String getSpecificPathway() {
        return damagePathway;
    }
}