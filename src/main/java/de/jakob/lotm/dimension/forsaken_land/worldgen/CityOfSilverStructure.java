package de.jakob.lotm.dimension.forsaken_land.worldgen;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
import java.util.Optional;

/**
 * The City of Silver: "Nearby in the darkness is a desolate moor. At the end of the moor was a pitch-black city
 * overgrown with weeds."
 * <p>
 * The city is centred on its start chunk (structure pieces are only generated within 8 chunks of the start) and is
 * placed as {@link #TILES}x{@link #TILES} templates of {@link #TILE} blocks ({@code structure/city_of_silver/tile_X_Z}).
 * The whole footprint plus a margin is sampled: the city is only built on fairly level moorland with at most a few
 * ponds or river arms, its streets always lie at least two blocks above the sea and above any water around it, and
 * {@link CityOfSilverFoundationPiece} shapes the terrain underneath and around it (filling in the water it stands in).
 */
public class CityOfSilverStructure extends Structure {

    public static final MapCodec<CityOfSilverStructure> CODEC = simpleCodec(CityOfSilverStructure::new);

    public static final int TILE = 48;
    public static final int TILES = 4;
    public static final int SIZE = TILE * TILES;
    /** Template layer of the streets; the two layers below are the template's own foundation. */
    public static final int STREET_LAYER = 2;
    /** Embankment around the walls that blends the plateau into the moor. */
    public static final int MARGIN = 12;
    /** Height of the tallest spire above the streets, plus some air. */
    public static final int HEIGHT = 112;

    private static final int SAMPLE_STEP = 24;
    /** Height difference allowed between the dry ground samples (ignoring the highest and lowest 5%). */
    private static final int MAX_RELIEF = 32;
    /** Fraction of samples that may be water: river arms and ponds the walls can stand in. */
    private static final float MAX_WET = 0.08f;
    /** Minimum height of the street surface above the highest water around the site. */
    private static final int ABOVE_WATER = 2;

    public CityOfSilverStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos chunk = ctx.chunkPos();
        var court = de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt.frameFor(ctx.randomState());
        if (court != null && court.distance(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()) < 260) return Optional.empty();
        if (de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites.isFor(ctx.randomState())
                && de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites.near(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()) != null) return Optional.empty();
        ChunkGenerator gen = ctx.chunkGenerator();
        LevelHeightAccessor height = ctx.heightAccessor();
        RandomState state = ctx.randomState();

        int centerX = chunk.getMiddleBlockX();
        int centerZ = chunk.getMiddleBlockZ();
        int x0 = centerX - SIZE / 2;
        int z0 = centerZ - SIZE / 2;

        // cheap check first: the sampling below is expensive
        Holder<Biome> biome = ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(centerX), QuartPos.fromBlock(gen.getSeaLevel()),
                QuartPos.fromBlock(centerZ), state.sampler());
        if (!ctx.validBiome().test(biome)) return Optional.empty();

        int span = SIZE + 2 * MARGIN;
        int samplesPerSide = span / SAMPLE_STEP + 1;
        int total = samplesPerSide * samplesPerSide;
        int[] dry = new int[total];
        int nDry = 0, wet = 0, waterTop = Integer.MIN_VALUE;
        for (int i = 0; i < samplesPerSide; i++) {
            for (int j = 0; j < samplesPerSide; j++) {
                int x = x0 - MARGIN + Math.min(i * SAMPLE_STEP, span);
                int z = z0 - MARGIN + Math.min(j * SAMPLE_STEP, span);
                int floor = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, state);
                int surface = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, height, state);
                if (surface > floor) {
                    if (++wet > total * MAX_WET) return Optional.empty();
                    waterTop = Math.max(waterTop, surface);
                } else {
                    dry[nDry++] = floor;
                }
            }
        }
        Arrays.sort(dry, 0, nDry);
        int trim = nDry / 20;
        if (dry[nDry - 1 - trim] - dry[trim] > MAX_RELIEF) return Optional.empty();

        // never below the water around it: the streets lie at least two blocks above the sea and every pond nearby
        int street = Math.max(Math.max(dry[nDry / 2], gen.getSeaLevel() + 1), wet > 0 ? waterTop + ABOVE_WATER : Integer.MIN_VALUE);
        if (street + HEIGHT > height.getMaxBuildHeight()) return Optional.empty();

        BlockPos origin = new BlockPos(x0, street - STREET_LAYER, z0);
        return Optional.of(new GenerationStub(new BlockPos(centerX, street, centerZ), builder -> {
            builder.addPiece(new CityOfSilverFoundationPiece(origin, street));
            for (int tx = 0; tx < TILES; tx++) {
                for (int tz = 0; tz < TILES; tz++) {
                    builder.addPiece(new CityOfSilverTilePiece(ctx.structureTemplateManager(), tx, tz,
                            origin.offset(tx * TILE, 0, tz * TILE)));
                }
            }
        }));
    }

    @Override
    public StructureType<?> type() {
        return ForsakenLandRegistries.CITY_OF_SILVER_TYPE.get();
    }
}
