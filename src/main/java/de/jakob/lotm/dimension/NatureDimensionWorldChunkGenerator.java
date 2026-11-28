package de.jakob.lotm.dimension;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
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
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class NatureDimensionWorldChunkGenerator extends ChunkGenerator {

    public static final MapCodec<NatureDimensionWorldChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
            ).apply(instance, NatureDimensionWorldChunkGenerator::new)
    );

    private static final int BASE_HEIGHT = 65, SEA_LEVEL = 63, WATER_TOP = 62;
    private static final int POCKET_SPACING = 10000, CLEARING_RADIUS = 16;

    private final PerlinSimplexNoise hills;
    private final PerlinSimplexNoise detail;
    private final PerlinSimplexNoise streams;
    private final PerlinSimplexNoise ponds;
    private final PerlinSimplexNoise groves;
    private final PerlinSimplexNoise patches;

    public NatureDimensionWorldChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
        this.hills = new PerlinSimplexNoise(RandomSource.create(12345L), List.of(0, 1, 2, 3));
        this.detail = new PerlinSimplexNoise(RandomSource.create(67890L), List.of(0, 1));
        this.streams = new PerlinSimplexNoise(RandomSource.create(24680L), List.of(0, 1));
        this.ponds = new PerlinSimplexNoise(RandomSource.create(13579L), List.of(0));
        this.groves = new PerlinSimplexNoise(RandomSource.create(97531L), List.of(0, 1));
        this.patches = new PerlinSimplexNoise(RandomSource.create(86420L), List.of(0, 1));
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    private static double clearing(int x, int z) {
        int dx = Math.floorMod(x + POCKET_SPACING / 2, POCKET_SPACING) - POCKET_SPACING / 2;
        int dz = Math.floorMod(z + POCKET_SPACING / 2, POCKET_SPACING) - POCKET_SPACING / 2;
        double d = Math.sqrt(dx * dx + dz * dz);
        return d >= CLEARING_RADIUS ? 0 : 1 - smooth(d / CLEARING_RADIUS);
    }

    private static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private int height(int x, int z) {
        double h = BASE_HEIGHT
                + hills.getValue(x * 0.006, z * 0.006, false) * 8
                + detail.getValue(x * 0.035, z * 0.035, false) * 1.2;
        double river = Math.abs(streams.getValue(x * 0.0035, z * 0.0035, false));
        if (river < 0.06) h = Mth.lerp(smooth(1 - river / 0.06), h, 59);
        double pond = ponds.getValue(x * 0.012, z * 0.012, false);
        if (pond > 0.5) h = Mth.lerp(smooth((pond - 0.5) / 0.2), h, 58);
        double c = clearing(x, z);
        if (c > 0) h = Mth.lerp(c, h, BASE_HEIGHT);
        return (int) Math.round(h);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
        return CompletableFuture.completedFuture(this.generateTerrain(chunk));
    }

    private ChunkAccess generateTerrain(ChunkAccess chunk) {
        int minY = chunk.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = chunk.getPos().getMinBlockX() + x;
                int worldZ = chunk.getPos().getMinBlockZ() + z;
                int top = height(worldX, worldZ);
                BlockState[] column = column(worldX, worldZ, top);
                for (int y = minY; y <= Math.max(top, WATER_TOP); y++) {
                    BlockState state = state(column, y, top, minY);
                    if (!state.isAir()) chunk.setBlockState(pos.set(worldX, y, worldZ), state, false);
                }
            }
        }
        return chunk;
    }

    private BlockState[] column(int x, int z, int top) {
        double patch = patches.getValue(x * 0.05, z * 0.05, false);
        if (top < WATER_TOP) {
            BlockState bed = patch > 0.35 ? Blocks.CLAY.defaultBlockState() : patch < -0.4 ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
            return new BlockState[]{bed, Blocks.SAND.defaultBlockState()};
        }
        if (top <= SEA_LEVEL) return new BlockState[]{Blocks.SAND.defaultBlockState(), Blocks.SAND.defaultBlockState()};
        if (patch > 0.55 && clearing(x, z) == 0) return new BlockState[]{Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState()};
        return new BlockState[]{Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState()};
    }

    private static BlockState state(BlockState[] column, int y, int top, int minY) {
        if (y == minY) return Blocks.BEDROCK.defaultBlockState();
        if (y == top) return column[0];
        if (y < top) {
            if (y >= top - 4) return column[1];
            return y < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }
        return y <= WATER_TOP ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState, ChunkAccess chunk) {
    }

    private enum Zone { WOODS, CHERRY_GROVE, AZALEA_GLADE, MEADOW }

    private Zone zone(int x, int z) {
        double g = groves.getValue(x * 0.004, z * 0.004, false);
        double h = groves.getValue(x * 0.004 + 500, z * 0.004 - 500, false);
        if (g > 0.22) return Zone.WOODS;
        if (h > 0.35) return Zone.CHERRY_GROVE;
        if (h < -0.4) return Zone.AZALEA_GLADE;
        return Zone.MEADOW;
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        ChunkPos chunkPos = chunk.getPos();
        RandomSource random = RandomSource.create(chunkPos.toLong() * 341873128712L + 132897987541L);
        Registry<ConfiguredFeature<?, ?>> features = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        Zone zone = zone(chunkPos.getMiddleBlockX(), chunkPos.getMiddleBlockZ());

        int trees = switch (zone) {
            case WOODS -> 5 + random.nextInt(4);
            case CHERRY_GROVE -> 2 + random.nextInt(2);
            case AZALEA_GLADE -> 2 + random.nextInt(3);
            case MEADOW -> random.nextInt(5) == 0 ? 1 : 0;
        };
        for (int i = 0; i < trees; i++) {
            ResourceKey<ConfiguredFeature<?, ?>> tree = switch (zone) {
                case WOODS -> {
                    float roll = random.nextFloat();
                    yield roll < 0.35f ? TreeFeatures.OAK : roll < 0.6f ? TreeFeatures.BIRCH : roll < 0.9f ? TreeFeatures.FANCY_OAK : TreeFeatures.FANCY_OAK_BEES_005;
                }
                case CHERRY_GROVE -> TreeFeatures.CHERRY;
                case AZALEA_GLADE -> random.nextInt(3) == 0 ? TreeFeatures.OAK : TreeFeatures.AZALEA_TREE;
                case MEADOW -> random.nextBoolean() ? TreeFeatures.FANCY_OAK_BEES_005 : TreeFeatures.BIRCH;
            };
            placeOnGround(level, features, tree, chunkPos, random, 3, true);
        }

        for (int i = 0; i < 3; i++) placeOnGround(level, features, VegetationFeatures.PATCH_GRASS, chunkPos, random, 1, false);
        placeOnGround(level, features, VegetationFeatures.PATCH_TALL_GRASS, chunkPos, random, 1, false);
        switch (zone) {
            case WOODS -> {
                placeOnGround(level, features, VegetationFeatures.FLOWER_DEFAULT, chunkPos, random, 1, false);
                if (random.nextInt(3) == 0) placeOnGround(level, features, VegetationFeatures.PATCH_LARGE_FERN, chunkPos, random, 1, false);
                if (random.nextInt(6) == 0) placeOnGround(level, features, VegetationFeatures.PATCH_BERRY_BUSH, chunkPos, random, 1, false);
            }
            case CHERRY_GROVE -> {
                for (int i = 0; i < 3; i++) placeOnGround(level, features, VegetationFeatures.FLOWER_CHERRY, chunkPos, random, 1, false);
            }
            case AZALEA_GLADE -> {
                placeOnGround(level, features, VegetationFeatures.FLOWER_FLOWER_FOREST, chunkPos, random, 1, false);
                if (random.nextInt(2) == 0) placeOnGround(level, features, VegetationFeatures.PATCH_LARGE_FERN, chunkPos, random, 1, false);
            }
            case MEADOW -> {
                for (int i = 0; i < 3; i++)
                    placeOnGround(level, features, random.nextBoolean() ? VegetationFeatures.FLOWER_MEADOW : VegetationFeatures.FLOWER_FLOWER_FOREST, chunkPos, random, 1, false);
                if (random.nextInt(14) == 0) placeOnGround(level, features, VegetationFeatures.PATCH_PUMPKIN, chunkPos, random, 1, false);
            }
        }
        if (zone != Zone.MEADOW && random.nextInt(7) == 0) placeOnGround(level, features, MiscOverworldFeatures.FOREST_ROCK, chunkPos, random, 2, true);

        for (int i = 0; i < 2; i++) placeOnGround(level, features, VegetationFeatures.PATCH_SUGAR_CANE, chunkPos, random, 1, false);
        placeOnWater(level, features, chunkPos, random);
    }

    private void placeOnGround(WorldGenLevel level, Registry<ConfiguredFeature<?, ?>> features, ResourceKey<ConfiguredFeature<?, ?>> key,
                               ChunkPos chunkPos, RandomSource random, int margin, boolean needsDryLand) {
        ConfiguredFeature<?, ?> feature = features.get(key);
        if (feature == null) return;
        int x = chunkPos.getMinBlockX() + margin + random.nextInt(16 - margin * 2);
        int z = chunkPos.getMinBlockZ() + margin + random.nextInt(16 - margin * 2);
        if (needsDryLand && clearing(x, z) > 0) return;
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        BlockState ground = level.getBlockState(pos.below());
        if (needsDryLand && !(ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.MOSS_BLOCK))) return;
        if (!level.getFluidState(pos.below()).isEmpty() && key != VegetationFeatures.PATCH_SUGAR_CANE) return;
        feature.place(level, this, random, pos);
    }

    private void placeOnWater(WorldGenLevel level, Registry<ConfiguredFeature<?, ?>> features, ChunkPos chunkPos, RandomSource random) {
        ConfiguredFeature<?, ?> lilies = features.get(VegetationFeatures.PATCH_WATERLILY);
        if (lilies == null) return;
        int x = chunkPos.getMinBlockX() + 1 + random.nextInt(14);
        int z = chunkPos.getMinBlockZ() + 1 + random.nextInt(14);
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        if (level.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.WATER)) lilies.place(level, this, random, new BlockPos(x, y, z));
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState randomState, BiomeManager biomeManager, StructureManager structureManager,
                             ChunkAccess chunk, GenerationStep.Carving carving) {
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types heightmapType, LevelHeightAccessor level, RandomState randomState) {
        int top = height(x, z);
        boolean countsWater = heightmapType != Heightmap.Types.OCEAN_FLOOR && heightmapType != Heightmap.Types.OCEAN_FLOOR_WG;
        return Math.max(top, countsWater ? WATER_TOP : top) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        int top = height(x, z);
        int minY = level.getMinBuildHeight();
        BlockState[] column = column(x, z, top);
        BlockState[] states = new BlockState[level.getMaxBuildHeight() - minY];
        for (int y = minY; y < level.getMaxBuildHeight(); y++) states[y - minY] = state(column, y, top, minY);
        return new NoiseColumn(minY, states);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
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
        return SEA_LEVEL;
    }

    @Override
    public void addDebugScreenInfo(List<String> list, RandomState randomState, BlockPos blockPos) {
        list.add("Nature World Generator: " + zone(blockPos.getX(), blockPos.getZ()));
        list.add("Terrain Height: " + height(blockPos.getX(), blockPos.getZ()));
    }
}
