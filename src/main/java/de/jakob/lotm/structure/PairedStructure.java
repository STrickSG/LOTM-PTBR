package de.jakob.lotm.structure;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class PairedStructure extends Structure {

    private record Above(Holder<StructureTemplatePool> startPool,
                         Optional<ResourceLocation> startJigsawName,
                         int size,
                         HeightProvider startHeight,
                         Optional<Heightmap.Types> projectStartToHeightmap,
                         int maxDistanceFromCenter,
                         TerrainAdjustment terrainAdaptation,
                         Optional<Integer> groundLevel,
                         Optional<Integer> maxTerrainHeightDifference) {

        static final MapCodec<Above> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                StructureTemplatePool.CODEC.fieldOf("above_start_pool").forGetter(Above::startPool),
                ResourceLocation.CODEC.optionalFieldOf("above_start_jigsaw_name").forGetter(Above::startJigsawName),
                Codec.intRange(0, 30).fieldOf("above_size").forGetter(Above::size),
                HeightProvider.CODEC.fieldOf("above_start_height").forGetter(Above::startHeight),
                Heightmap.Types.CODEC.optionalFieldOf("above_project_start_to_heightmap").forGetter(Above::projectStartToHeightmap),
                Codec.intRange(1, 128).fieldOf("above_max_distance_from_center").forGetter(Above::maxDistanceFromCenter),
                TerrainAdjustment.CODEC.optionalFieldOf("above_terrain_adaptation", TerrainAdjustment.NONE).forGetter(Above::terrainAdaptation),
                Codec.intRange(0, 64).optionalFieldOf("above_ground_level").forGetter(Above::groundLevel),
                Codec.intRange(0, 384).optionalFieldOf("above_max_terrain_height_difference").forGetter(Above::maxTerrainHeightDifference)
        ).apply(instance, Above::new));
    }

    public static final MapCodec<PairedStructure> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    StructureSettings.CODEC.forGetter(s -> s.modifiableStructureInfo().getOriginalStructureInfo().structureSettings()),

                    // Above-ground pool config
                    Above.CODEC.forGetter(s -> s.above),

                    // Below-ground pool config
                    StructureTemplatePool.CODEC.fieldOf("below_start_pool").forGetter(s -> s.belowStartPool),
                    ResourceLocation.CODEC.optionalFieldOf("below_start_jigsaw_name").forGetter(s -> s.belowStartJigsawName),
                    Codec.intRange(0, 30).fieldOf("below_size").forGetter(s -> s.belowSize),
                    HeightProvider.CODEC.fieldOf("below_start_height").forGetter(s -> s.belowStartHeight),
                    Codec.intRange(1, 128).fieldOf("below_max_distance_from_center").forGetter(s -> s.belowMaxDistanceFromCenter),
                    TerrainAdjustment.CODEC.optionalFieldOf("below_terrain_adaptation", TerrainAdjustment.NONE).forGetter(s -> s.belowTerrainAdaptation),

                    // Shared settings
                    DimensionPadding.CODEC.optionalFieldOf("dimension_padding", JigsawStructure.DEFAULT_DIMENSION_PADDING).forGetter(s -> s.dimensionPadding),
                    LiquidSettings.CODEC.optionalFieldOf("liquid_settings", JigsawStructure.DEFAULT_LIQUID_SETTINGS).forGetter(s -> s.liquidSettings)

            ).apply(instance, PairedStructure::new));

    // Above ground
    private final Above above;

    // Below ground
    private final Holder<StructureTemplatePool> belowStartPool;
    private final Optional<ResourceLocation> belowStartJigsawName;
    private final int belowSize;
    private final HeightProvider belowStartHeight;
    private final int belowMaxDistanceFromCenter;
    private final TerrainAdjustment belowTerrainAdaptation;

    // Shared
    private final DimensionPadding dimensionPadding;
    private final LiquidSettings liquidSettings;

    private PairedStructure(
            StructureSettings config,
            Above above,
            Holder<StructureTemplatePool> belowStartPool,
            Optional<ResourceLocation> belowStartJigsawName,
            int belowSize,
            HeightProvider belowStartHeight,
            int belowMaxDistanceFromCenter,
            TerrainAdjustment belowTerrainAdaptation,
            DimensionPadding dimensionPadding,
            LiquidSettings liquidSettings)
    {
        super(config);
        this.above = above;
        this.belowStartPool = belowStartPool;
        this.belowStartJigsawName = belowStartJigsawName;
        this.belowSize = belowSize;
        this.belowStartHeight = belowStartHeight;
        this.belowMaxDistanceFromCenter = belowMaxDistanceFromCenter;
        this.belowTerrainAdaptation = belowTerrainAdaptation;
        this.dimensionPadding = dimensionPadding;
        this.liquidSettings = liquidSettings;
    }

    @Override
    public @NotNull TerrainAdjustment terrainAdaptation() {
        // The above-ground structure drives terrain adaptation for the pair.
        // The below-ground one typically wants NONE to avoid carving underground.
        return this.above.terrainAdaptation();
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        WorldGenerationContext wgContext = new WorldGenerationContext(
                context.chunkGenerator(), context.heightAccessor());

        // --- Above-ground placement ---
        int aboveY = this.above.startHeight().sample(context.random(), wgContext);
        Optional<StructurePiecesBuilder> aboveBuilder;
        if (this.above.groundLevel().isPresent()) {
            TerrainFitting.Fit fit = new TerrainFitting.Fit(this.above.groundLevel().get(), aboveY,
                    this.above.projectStartToHeightmap().orElse(Heightmap.Types.WORLD_SURFACE_WG),
                    false, this.above.maxTerrainHeightDifference(), Optional.empty());
            aboveBuilder = TerrainFitting.layOut(context, this.above.startPool(), this.above.startJigsawName(),
                    this.above.size(), this.above.maxDistanceFromCenter(), this.dimensionPadding,
                    this.liquidSettings, fit);
        } else {
            BlockPos abovePos = new BlockPos(chunkPos.getMinBlockX(), aboveY, chunkPos.getMinBlockZ());
            aboveBuilder = JigsawPlacement.addPieces(
                    context,
                    this.above.startPool(),
                    this.above.startJigsawName(),
                    this.above.size(),
                    abovePos,
                    false,
                    this.above.projectStartToHeightmap(),
                    this.above.maxDistanceFromCenter(),
                    PoolAliasLookup.EMPTY,
                    this.dimensionPadding,
                    this.liquidSettings).map(GenerationStub::getPiecesBuilder);
        }

        // Bail out entirely if the above-ground structure couldn't place.
        // This means neither structure spawns, keeping them always in sync.
        if (aboveBuilder.isEmpty() || aboveBuilder.get().isEmpty()) {
            return Optional.empty();
        }
        StructurePiecesBuilder pieces = aboveBuilder.get();
        BlockPos position = TerrainFitting.startPosition(pieces);

        // --- Below-ground placement ---
        // Same X/Z as above, own Y from below_start_height, never projected to the surface
        int belowY = this.belowStartHeight.sample(context.random(), wgContext);
        BlockPos belowPos = new BlockPos(chunkPos.getMinBlockX(), belowY, chunkPos.getMinBlockZ());

        Optional<GenerationStub> belowStub = JigsawPlacement.addPieces(
                context,
                this.belowStartPool,
                this.belowStartJigsawName,
                this.belowSize,
                belowPos,
                false,
                Optional.empty(), // Never project below structure to heightmap
                this.belowMaxDistanceFromCenter,
                PoolAliasLookup.EMPTY,
                this.dimensionPadding,
                this.liquidSettings);

        // If below fails for some reason we still return above so it isn't wasted.
        belowStub.ifPresent(below -> below.getPiecesBuilder().build().pieces().forEach(pieces::addPiece));

        return Optional.of(new GenerationStub(position, Either.right(pieces)));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.PAIRED_STRUCTURE.get(); // Register this in ModStructures
    }
}
