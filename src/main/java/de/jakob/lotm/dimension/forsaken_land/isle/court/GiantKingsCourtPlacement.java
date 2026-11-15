package de.jakob.lotm.dimension.forsaken_land.isle.court;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import de.jakob.lotm.dimension.forsaken_land.isle.ForsakenIsle;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

public class GiantKingsCourtPlacement extends StructurePlacement {

    public static final MapCodec<GiantKingsCourtPlacement> CODEC = RecordCodecBuilder.mapCodec(
            instance -> placementCodec(instance).apply(instance, GiantKingsCourtPlacement::new));

    public GiantKingsCourtPlacement() {
        this(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0f, 1352_0006, Optional.empty());
    }

    protected GiantKingsCourtPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt,
                                       Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone);
    }

    public static ChunkPos startChunk(CourtFrame frame) {
        return new ChunkPos(frame.worldX(CourtFrame.LENGTH / 2, CourtFrame.WIDTH / 2) >> 4,
                frame.worldZ(CourtFrame.LENGTH / 2, CourtFrame.WIDTH / 2) >> 4);
    }

    public static ChunkPos startChunk() {
        ForsakenIsle.State state = ForsakenIsle.state();
        return state == null ? null : startChunk(CourtFrame.of(state.geometry()));
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState structureState, int x, int z) {
        CourtFrame frame = ForsakenCourt.frameFor(structureState.randomState());
        if (frame == null) return false;
        ChunkPos start = startChunk(frame);
        return start.x == x && start.z == z;
    }

    @Override
    public StructurePlacementType<?> type() {
        return ForsakenLandRegistries.GIANT_KINGS_COURT_PLACEMENT.get();
    }
}
