package de.jakob.lotm.beyonders.corruption;

import org.jetbrains.annotations.Nullable;

import java.util.OptionalInt;


public interface CorruptionSource {
    float getBaseAmount();
    CorruptionTarget getTargetMode();
    @Nullable
    default String getSpecificPathway() {
        return null;
    }
    @Nullable
    default String getSourcePathway() {
        return null;
    }
    default OptionalInt getSourceSequence() {
        return OptionalInt.empty();
    }
}