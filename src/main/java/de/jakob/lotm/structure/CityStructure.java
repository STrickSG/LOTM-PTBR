package de.jakob.lotm.structure;

import com.mojang.datafixers.util.Either;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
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
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class CityStructure extends Structure {

    public static final MapCodec<CityStructure> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    StructureSettings.CODEC.forGetter(s -> s.modifiableStructureInfo().getOriginalStructureInfo().structureSettings()),
                    StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
                    ResourceLocation.CODEC.optionalFieldOf("start_jigsaw_name").forGetter(s -> s.startJigsawName),
                    Codec.intRange(0, 30).fieldOf("size").forGetter(s -> s.size),
                    HeightProvider.CODEC.fieldOf("start_height").forGetter(s -> s.startHeight),
                    Heightmap.Types.CODEC.optionalFieldOf("project_start_to_heightmap").forGetter(s -> s.projectStartToHeightmap),
                    Codec.intRange(1, 128).fieldOf("max_distance_from_center").forGetter(s -> s.maxDistanceFromCenter),
                    // Template layers below the top ground layer, which ends up level with the terrain surface
                    Codec.intRange(0, 64).fieldOf("foundation_depth").forGetter(s -> s.foundationDepth),
                    DimensionPadding.CODEC.optionalFieldOf("dimension_padding", JigsawStructure.DEFAULT_DIMENSION_PADDING).forGetter(s -> s.dimensionPadding),
                    LiquidSettings.CODEC.optionalFieldOf("liquid_settings", JigsawStructure.DEFAULT_LIQUID_SETTINGS).forGetter(s -> s.liquidSettings),
                    TerrainAdjustment.CODEC.optionalFieldOf("terrain_adaptation", TerrainAdjustment.NONE).forGetter(s -> s.terrainAdaptation),
                    Codec.intRange(0, 384).optionalFieldOf("max_terrain_height_difference").forGetter(s -> s.maxTerrainHeightDifference)
            ).apply(instance, CityStructure::new));

    private final Holder<StructureTemplatePool> startPool;
    private final Optional<ResourceLocation> startJigsawName;
    private final int size;
    private final HeightProvider startHeight;
    private final Optional<Heightmap.Types> projectStartToHeightmap;
    private final int maxDistanceFromCenter;
    private final int foundationDepth;
    private final DimensionPadding dimensionPadding;
    private final LiquidSettings liquidSettings;
    private final TerrainAdjustment terrainAdaptation;
    private final Optional<Integer> maxTerrainHeightDifference;

    public CityStructure(StructureSettings config,
                         Holder<StructureTemplatePool> startPool,
                         Optional<ResourceLocation> startJigsawName,
                         int size,
                         HeightProvider startHeight,
                         Optional<Heightmap.Types> projectStartToHeightmap,
                         int maxDistanceFromCenter,
                         int foundationDepth,
                         DimensionPadding dimensionPadding,
                         LiquidSettings liquidSettings,
                         TerrainAdjustment terrainAdaptation,
                         Optional<Integer> maxTerrainHeightDifference) {
        super(config);
        this.startPool = startPool;
        this.startJigsawName = startJigsawName;
        this.size = size;
        this.startHeight = startHeight;
        this.projectStartToHeightmap = projectStartToHeightmap;
        this.maxDistanceFromCenter = maxDistanceFromCenter;
        this.foundationDepth = foundationDepth;
        this.dimensionPadding = dimensionPadding;
        this.liquidSettings = liquidSettings;
        this.terrainAdaptation = terrainAdaptation;
        this.maxTerrainHeightDifference = maxTerrainHeightDifference;
    }

    @Override
    public @NotNull TerrainAdjustment terrainAdaptation() {
        return this.terrainAdaptation;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int yOffset = this.startHeight.sample(context.random(),
                new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor()));

        if (this.projectStartToHeightmap.isEmpty()) {
            ChunkPos chunkPos = context.chunkPos();
            BlockPos pos = new BlockPos(chunkPos.getMinBlockX(), yOffset - this.foundationDepth, chunkPos.getMinBlockZ());
            return JigsawPlacement.addPieces(context, this.startPool, this.startJigsawName, this.size, pos, false,
                    Optional.empty(), this.maxDistanceFromCenter, PoolAliasLookup.EMPTY, this.dimensionPadding,
                    this.liquidSettings);
        }

        TerrainFitting.Fit fit = new TerrainFitting.Fit(this.foundationDepth + 1, yOffset,
                this.projectStartToHeightmap.get(), true, this.maxTerrainHeightDifference, Optional.empty());
        return TerrainFitting.place(context, this.startPool, this.startJigsawName, this.size,
                this.maxDistanceFromCenter, this.dimensionPadding, this.liquidSettings, fit);
    }

    private static final int MAX_HEIGHT_DIFFERENCE = 8;

    @Override
    public StructureType<?> type() {
        return ModStructures.CITY_STRUCTURE.get();
    }
}
