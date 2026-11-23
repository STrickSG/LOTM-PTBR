package de.jakob.lotm.dimension;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class RiverOfFateChunkGenerator extends ChunkGenerator {

    public static final MapCodec<RiverOfFateChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
            ).apply(instance, RiverOfFateChunkGenerator::new)
    );

    static final int FLOOR = 64;
    static final int EDGE = 100;

    public RiverOfFateChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
        BlockState fill = Blocks.CALCITE.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        int minY = chunk.getMinBuildHeight();
        int maxY = chunk.getMaxBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = chunk.getPos().getMinBlockX() + x;
                int worldZ = chunk.getPos().getMinBlockZ() + z;
                if (walled(worldX, worldZ)) {
                    for (int y = minY; y < maxY; y++) chunk.setBlockState(pos.set(worldX, y, worldZ), barrier, false);
                    continue;
                }
                for (int y = Math.max(minY, FLOOR - 3); y <= FLOOR; y++) {
                    BlockState state = y == FLOOR ? air : y == FLOOR - 1 ? water : fill;
                    chunk.setBlockState(pos.set(worldX, y, worldZ), state, false);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState, ChunkAccess chunk) {
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types heightmapType, LevelHeightAccessor level, RandomState randomState) {
        if (walled(x, z)) return level.getMaxBuildHeight() - 1;
        return FLOOR - 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight();
        BlockState[] states = new BlockState[maxY - minY];
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState fill = Blocks.CALCITE.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        boolean wall = walled(x, z);
        for (int y = minY; y < maxY; y++) {
            if (wall) states[y - minY] = barrier;
            else if (y == FLOOR - 1) states[y - minY] = water;
            else if (y < FLOOR && y >= FLOOR - 3) states[y - minY] = fill;
            else states[y - minY] = air;
        }
        return new NoiseColumn(minY, states);
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState randomState, BiomeManager biomeManager, StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving carving) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
    }

    static void open(LevelChunk chunk) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState fill = Blocks.CALCITE.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minY = chunk.getMinBuildHeight();
        int maxY = chunk.getMaxBuildHeight();
        int x0 = chunk.getPos().getMinBlockX();
        int z0 = chunk.getPos().getMinBlockZ();
        boolean changed = false;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int wx = x0 + x;
                int wz = z0 + z;
                BlockState top = chunk.getBlockState(pos.set(wx, FLOOR, wz));
                if (walled(wx, wz)) {
                    if (top.is(Blocks.BARRIER)) continue;
                    for (int y = minY; y < maxY; y++) chunk.setBlockState(pos.set(wx, y, wz), barrier, false);
                    changed = true;
                    continue;
                }
                BlockState surface = chunk.getBlockState(pos.set(wx, FLOOR - 1, wz));
                if (top.isAir() && surface.is(Blocks.WATER)) continue;
                if (top.is(Blocks.BARRIER) || surface.is(Blocks.BARRIER)) {
                    for (int y = minY; y < maxY; y++) chunk.setBlockState(pos.set(wx, y, wz), air, false);
                }
                chunk.setBlockState(pos.set(wx, FLOOR - 3, wz), fill, false);
                chunk.setBlockState(pos.set(wx, FLOOR - 2, wz), fill, false);
                chunk.setBlockState(pos.set(wx, FLOOR - 1, wz), water, false);
                chunk.setBlockState(pos.set(wx, FLOOR, wz), air, false);
                changed = true;
            }
        }
        if (changed) chunk.setUnsaved(true);
    }

    static boolean walled(int x, int z) {
        long dx = x;
        long dz = z;
        return dx * dx + dz * dz >= (long) EDGE * EDGE;
    }

    @Override
    public int getMinY() {
        return -64;
    }

    @Override
    public int getGenDepth() {
        return 384;
    }

    @Override
    public int getSeaLevel() {
        return 63;
    }

    @Override
    public void addDebugScreenInfo(List<String> list, RandomState randomState, BlockPos blockPos) {
        list.add("River of Fate");
    }
}
