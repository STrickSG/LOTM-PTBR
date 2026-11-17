package de.jakob.lotm.beyonders.corruption.source;

import de.jakob.lotm.beyonders.corruption.handlers.CorruptionExposureHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionSource;
import de.jakob.lotm.beyonders.corruption.CorruptionTarget;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.OptionalInt;

public record BeyonderObservationSource(String observedPathway, int observedSequence) implements CorruptionSource {

    public static final float BASE_PER_SECOND = 4.0f;

    @Override public float getBaseAmount() { return BASE_PER_SECOND; }
    @Override public CorruptionTarget getTargetMode() { return CorruptionTarget.SPECIFIC_PATHWAY; }
    @Override public String getSpecificPathway() { return observedPathway; }
    @Override public String getSourcePathway() { return observedPathway; }
    @Override public OptionalInt getSourceSequence() { return OptionalInt.of(observedSequence); }

    public static void observe(ServerPlayer observer, LivingEntity observed) {
        if (observer.tickCount % 20 != 0) return;
        if (observed == observer || !BeyonderData.isBeyonder(observed)) return;

        int observedSeq = BeyonderData.getSequence(observed, false, true);
        int observerSeq = BeyonderData.getSequence(observer, false, true);
        if (!CorruptionExposureHandler.shouldCorrupt(observedSeq, observerSeq)) return;
        CorruptionManager.applyCorruption(observer, new BeyonderObservationSource(BeyonderData.getPathway(observed, true), observedSeq),false);
    }
}