package de.jakob.lotm.beyonders.corruption.source;

import de.jakob.lotm.beyonders.corruption.CorruptionSource;
import de.jakob.lotm.beyonders.corruption.CorruptionTarget;

import java.util.OptionalInt;

public record HermitPryingSource(String pathway, int sequence, float scale) implements CorruptionSource {

    public static final float BASE_PER_SECOND = 4.0f;

    @Override public float getBaseAmount() { return BASE_PER_SECOND * scale; }
    @Override public CorruptionTarget getTargetMode() { return CorruptionTarget.SPECIFIC_PATHWAY; }
    @Override public String getSpecificPathway() { return pathway; }
    @Override public String getSourcePathway() { return pathway; }
    @Override public OptionalInt getSourceSequence() { return OptionalInt.of(sequence); }
}
