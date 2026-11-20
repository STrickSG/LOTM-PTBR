package de.jakob.lotm.beyonders.corruption.source;

import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionSource;
import de.jakob.lotm.beyonders.corruption.CorruptionTarget;
import de.jakob.lotm.beyonders.corruption.handlers.CorruptionExposureHandler;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;

import java.util.OptionalInt;

public record ArtifactCorruptionSource(String artifactPathway, int artifactSequence, float multiplier) implements CorruptionSource {

    public static final float BASE_PER_SECOND = 1.0f;

    @Override public float getBaseAmount() { return BASE_PER_SECOND * multiplier; }
    @Override public CorruptionTarget getTargetMode() { return CorruptionTarget.SPECIFIC_PATHWAY; }
    @Override public String getSpecificPathway() { return artifactPathway; }
    @Override public String getSourcePathway() { return artifactPathway; }
    @Override public OptionalInt getSourceSequence() { return OptionalInt.of(artifactSequence); }

    public static void apply(ServerPlayer player, String pathway, int sequence, float multiplier) {
        if (!BeyonderData.isBeyonder(player)) return;
        if (!CorruptionExposureHandler.shouldCorrupt(sequence, BeyonderData.getSequence(player, false, true))) return;
        CorruptionManager.applyCorruption(player, new ArtifactCorruptionSource(pathway, sequence, multiplier), false);
    }
}
