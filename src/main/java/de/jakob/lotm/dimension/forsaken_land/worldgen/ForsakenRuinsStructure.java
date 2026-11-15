package de.jakob.lotm.dimension.forsaken_land.worldgen;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Small, weathered ruins of the lost civilisations of the Forsaken Land. Also found sunken in the Sea of Ruins.
 */
public class ForsakenRuinsStructure extends Structure {

    public static final MapCodec<ForsakenRuinsStructure> CODEC = simpleCodec(ForsakenRuinsStructure::new);

    private static final int MAX_SLOPE = 7;
    private static final int MAX_WATER_DEPTH = 24;

    public ForsakenRuinsStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos chunk = ctx.chunkPos();
        var court = de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt.frameFor(ctx.randomState());
        if (court != null && court.distance(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()) < 260) return Optional.empty();
        if (de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites.isFor(ctx.randomState())
                && de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites.near(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()) != null) return Optional.empty();
        WorldgenRandom random = ctx.random();
        ChunkGenerator gen = ctx.chunkGenerator();
        LevelHeightAccessor height = ctx.heightAccessor();
        RandomState state = ctx.randomState();

        int x = chunk.getBlockX(4 + random.nextInt(8));
        int z = chunk.getBlockZ(4 + random.nextInt(8));
        int ground = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, state);

        int min = ground, max = ground;
        for (int[] o : new int[][]{{-5, -5}, {5, -5}, {-5, 5}, {5, 5}}) {
            int oy = gen.getFirstOccupiedHeight(x + o[0], z + o[1], Heightmap.Types.OCEAN_FLOOR_WG, height, state);
            min = Math.min(min, oy);
            max = Math.max(max, oy);
        }
        if (max - min > MAX_SLOPE) return Optional.empty();

        int surface = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, height, state);
        if (surface - ground > MAX_WATER_DEPTH) return Optional.empty();
        if (ground <= height.getMinBuildHeight() + 8) return Optional.empty();

        int variant = random.nextInt(ForsakenRuinsPiece.VARIANTS);
        Rotation rotation = Rotation.getRandom(random);
        long seed = random.nextLong();
        BlockPos anchor = new BlockPos(x, ground, z);

        return Optional.of(new GenerationStub(anchor,
                builder -> builder.addPiece(new ForsakenRuinsPiece(anchor, variant, rotation, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ForsakenLandRegistries.RUINS_TYPE.get();
    }
}
