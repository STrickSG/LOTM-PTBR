package de.jakob.lotm.dimension.forsaken_land.isle.court;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

public class GiantKingsCourtStructure extends Structure {

    public static final MapCodec<GiantKingsCourtStructure> CODEC = simpleCodec(GiantKingsCourtStructure::new);

    private static final Rotation[] ROTATIONS = {
            Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

    public GiantKingsCourtStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        CourtFrame frame = ForsakenCourt.frameFor(ctx.randomState());
        if (frame == null || !GiantKingsCourtPlacement.startChunk(frame).equals(ctx.chunkPos())) return Optional.empty();

        Rotation rotation = ROTATIONS[frame.quarter()];
        BlockPos middle = new BlockPos(frame.worldX(CourtFrame.LENGTH / 2, CourtFrame.WIDTH / 2), 100,
                frame.worldZ(CourtFrame.LENGTH / 2, CourtFrame.WIDTH / 2));
        return Optional.of(new GenerationStub(middle, builder -> {
            for (int tx = 0; tx * CourtFrame.TILE < CourtFrame.LENGTH; tx++) {
                for (int tz = 0; tz * CourtFrame.TILE < CourtFrame.WIDTH; tz++) {
                    BlockPos origin = new BlockPos(frame.worldX(tx * CourtFrame.TILE, tz * CourtFrame.TILE), CourtFrame.BASE_Y,
                            frame.worldZ(tx * CourtFrame.TILE, tz * CourtFrame.TILE));
                    builder.addPiece(new GiantKingsCourtPiece(ctx.structureTemplateManager(), tx, tz, origin, rotation));
                }
            }
        }));
    }

    @Override
    public Optional<GenerationStub> findValidGenerationPoint(GenerationContext ctx) {
        return findGenerationPoint(ctx);
    }

    @Override
    public StructureType<?> type() {
        return ForsakenLandRegistries.GIANT_KINGS_COURT_TYPE.get();
    }
}
