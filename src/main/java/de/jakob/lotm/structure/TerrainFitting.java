package de.jakob.lotm.structure;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public final class TerrainFitting {

    private TerrainFitting() {}

    // groundLevel: number of template layers that are ground; that layer sits on the first air block above the terrain
    public record Fit(int groundLevel, int yOffset, Heightmap.Types heightmap, boolean requireDryLand,
                      Optional<Integer> maxHeightDifference, Optional<Integer> maxOceanDistance) {}

    public static Optional<Structure.GenerationStub> place(Structure.GenerationContext context,
                                                           Holder<StructureTemplatePool> startPool,
                                                           Optional<ResourceLocation> startJigsawName,
                                                           int size,
                                                           int maxDistanceFromCenter,
                                                           DimensionPadding dimensionPadding,
                                                           LiquidSettings liquidSettings,
                                                           Fit fit) {
        Optional<StructurePiecesBuilder> builder = layOut(context, startPool, startJigsawName, size,
                maxDistanceFromCenter, dimensionPadding, liquidSettings, fit);
        return builder.map(b -> new Structure.GenerationStub(startPosition(b), Either.right(b)));
    }

    public static Optional<StructurePiecesBuilder> layOut(Structure.GenerationContext context,
                                                         Holder<StructureTemplatePool> startPool,
                                                         Optional<ResourceLocation> startJigsawName,
                                                         int size,
                                                         int maxDistanceFromCenter,
                                                         DimensionPadding dimensionPadding,
                                                         LiquidSettings liquidSettings,
                                                         Fit fit) {
        ChunkPos chunkPos = context.chunkPos();
        ChunkGenerator generator = context.chunkGenerator();
        LevelHeightAccessor level = context.heightAccessor();
        RandomState randomState = context.randomState();

        // Rough first guess so the layout passes the world-height check; the real height is set below.
        int guess = generator.getBaseHeight(chunkPos.getMiddleBlockX(), chunkPos.getMiddleBlockZ(),
                fit.heightmap(), level, randomState);
        BlockPos startPos = new BlockPos(chunkPos.getMinBlockX(), guess, chunkPos.getMinBlockZ());

        Optional<Structure.GenerationStub> stub = JigsawPlacement.addPieces(context, startPool, startJigsawName,
                size, startPos, false, Optional.empty(), maxDistanceFromCenter, PoolAliasLookup.EMPTY,
                dimensionPadding, liquidSettings);
        if (stub.isEmpty()) {
            return Optional.empty();
        }

        StructurePiecesBuilder builder = stub.get().getPiecesBuilder();
        if (builder.isEmpty()) {
            return Optional.empty();
        }
        List<StructurePiece> pieces = new ArrayList<>(builder.build().pieces());
        StructurePiece start = pieces.get(0);
        BoundingBox startBox = start.getBoundingBox();

        Survey survey = Survey.of(generator, level, randomState, startBox, fit.heightmap(), fit.requireDryLand());
        if (!survey.passes(context, startBox, fit)) {
            return Optional.empty();
        }

        int dy = survey.medianSurface() + fit.yOffset() - (startBox.minY() + fit.groundLevel());
        BoundingBox all = builder.getBoundingBox();
        if (all.minY() + dy < level.getMinBuildHeight() || all.maxY() + dy >= level.getMaxBuildHeight()) {
            return Optional.empty();
        }

        builder.clear();
        for (StructurePiece piece : pieces) {
            if (piece == start && piece instanceof PoolElementStructurePiece pool
                    && pool.getGroundLevelDelta() != fit.groundLevel()) {
                // The beardifier smooths terrain towards minY + groundLevelDelta, so point it at the real ground.
                PoolElementStructurePiece grounded = new PoolElementStructurePiece(context.structureTemplateManager(),
                        pool.getElement(), pool.getPosition(), fit.groundLevel(), pool.getRotation(),
                        pool.getBoundingBox(), liquidSettings);
                pool.getJunctions().forEach(grounded::addJunction);
                piece = grounded;
            }
            piece.move(0, dy, 0);
            builder.addPiece(piece);
        }
        return Optional.of(builder);
    }

    public static BlockPos startPosition(StructurePiecesBuilder builder) {
        StructurePiece start = builder.build().pieces().get(0);
        BoundingBox box = start.getBoundingBox();
        int ground = start instanceof PoolElementStructurePiece pool ? pool.getGroundLevelDelta() : 0;
        return new BlockPos(box.getCenter().getX(), box.minY() + ground, box.getCenter().getZ());
    }

    private record Survey(int[] surface, int[] floor, int wet) {

        static Survey of(ChunkGenerator generator, LevelHeightAccessor level, RandomState randomState,
                         BoundingBox box, Heightmap.Types heightmap, boolean needWater) {
            int nx = Mth.clamp(box.getXSpan() / 12 + 2, 3, 8);
            int nz = Mth.clamp(box.getZSpan() / 12 + 2, 3, 8);
            int x0 = box.getXSpan() > 2 ? box.minX() + 1 : box.minX();
            int x1 = box.getXSpan() > 2 ? box.maxX() - 1 : box.maxX();
            int z0 = box.getZSpan() > 2 ? box.minZ() + 1 : box.minZ();
            int z1 = box.getZSpan() > 2 ? box.maxZ() - 1 : box.maxZ();
            boolean surfaceSeesWater = heightmap != Heightmap.Types.OCEAN_FLOOR_WG && heightmap != Heightmap.Types.OCEAN_FLOOR;

            int[] surface = new int[nx * nz];
            int[] floor = new int[nx * nz];
            int wet = 0;
            int i = 0;
            for (int ix = 0; ix < nx; ix++) {
                int x = x0 + (x1 - x0) * ix / (nx - 1);
                for (int iz = 0; iz < nz; iz++) {
                    int z = z0 + (z1 - z0) * iz / (nz - 1);
                    int ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                    int top = surfaceSeesWater
                            ? generator.getBaseHeight(x, z, heightmap, level, randomState)
                            : needWater ? generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, randomState) : ground;
                    floor[i] = ground;
                    surface[i] = surfaceSeesWater ? top : ground;
                    if (top > ground) {
                        wet++;
                    }
                    i++;
                }
            }
            return new Survey(surface, floor, wet);
        }

        int medianSurface() {
            int[] sorted = surface.clone();
            Arrays.sort(sorted);
            return sorted[sorted.length / 2];
        }

        int heightSpread() {
            int[] sorted = floor.clone();
            Arrays.sort(sorted);
            int trim = sorted.length / 20;
            return sorted[sorted.length - 1 - trim] - sorted[trim];
        }

        boolean passes(Structure.GenerationContext context, BoundingBox box, Fit fit) {
            if (fit.requireDryLand() && wet > surface.length / 16) {
                return false;
            }
            if (fit.maxHeightDifference().isPresent() && heightSpread() > fit.maxHeightDifference().get()) {
                return false;
            }
            if (fit.maxOceanDistance().isPresent()) {
                int lowest = Arrays.stream(floor).min().orElse(0);
                return isNearOcean(context, box, fit.maxOceanDistance().get(), lowest);
            }
            return true;
        }
    }

    static boolean isNearOcean(Structure.GenerationContext context, BoundingBox box, int distance, int y) {
        BiomeSource biomeSource = context.chunkGenerator().getBiomeSource();
        Climate.Sampler sampler = context.randomState().sampler();
        int midX = (box.minX() + box.maxX()) / 2;
        int midZ = (box.minZ() + box.maxZ()) / 2;

        for (int offset = 4; offset <= distance; offset += 8) {
            int west = box.minX() - offset, east = box.maxX() + offset;
            int north = box.minZ() - offset, south = box.maxZ() + offset;
            int[][] samples = {
                    {west, north}, {west, south}, {east, north}, {east, south},
                    {midX, north}, {midX, south}, {west, midZ}, {east, midZ}
            };
            for (int[] sample : samples) {
                Holder<Biome> biome = biomeSource.getNoiseBiome(QuartPos.fromBlock(sample[0]), QuartPos.fromBlock(y),
                        QuartPos.fromBlock(sample[1]), sampler);
                if (biome.is(BiomeTags.IS_OCEAN)) {
                    return true;
                }
            }
        }
        return false;
    }
}
