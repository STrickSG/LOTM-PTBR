package de.jakob.lotm.dimension.forsaken_land.worldgen;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites;
import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame;
import de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt;
import de.jakob.lotm.structure.ForcedStructureStart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jetbrains.annotations.Nullable;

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
public class CityOfSilverStructure extends Structure implements ForcedStructureStart {

    public static final MapCodec<CityOfSilverStructure> CODEC = simpleCodec(CityOfSilverStructure::new);

    public static final int TILE = 48;
    public static final int TILES = 4;
    public static final int SIZE = TILE * TILES;
    public static final int STREET_LAYER = 16;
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
    private static final long FORCED_SEARCH_NANOS = 1_500_000_000L;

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

        // cheap check first: the sampling below is expensive
        Holder<Biome> biome = ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(centerX), QuartPos.fromBlock(gen.getSeaLevel()),
                QuartPos.fromBlock(centerZ), state.sampler());
        if (!ctx.validBiome().test(biome)) return Optional.empty();

        Site site = sample(gen, height, state, centerX, centerZ);
        if (site.wet > site.total * MAX_WET || site.relief > MAX_RELIEF) return Optional.empty();

        int street = site.street;
        if (street + HEIGHT > height.getMaxBuildHeight()) return Optional.empty();
        return Optional.of(stub(ctx.structureTemplateManager(), centerX, centerZ, street));
    }

    private static GenerationStub stub(StructureTemplateManager templates, int centerX, int centerZ, int street) {
        BlockPos origin = new BlockPos(centerX - SIZE / 2, street - STREET_LAYER, centerZ - SIZE / 2);
        return new GenerationStub(new BlockPos(centerX, street, centerZ), builder -> {
            builder.addPiece(new CityOfSilverFoundationPiece(origin, street));
            for (int tx = 0; tx < TILES; tx++) {
                for (int tz = 0; tz < TILES; tz++) {
                    builder.addPiece(new CityOfSilverTilePiece(templates, tx, tz,
                            origin.offset(tx * TILE, 0, tz * TILE)));
                }
            }
        });
    }

    private static Site sample(ChunkGenerator gen, LevelHeightAccessor height, RandomState state, int centerX, int centerZ) {
        int x0 = centerX - SIZE / 2;
        int z0 = centerZ - SIZE / 2;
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
                    wet++;
                    waterTop = Math.max(waterTop, surface);
                } else {
                    dry[nDry++] = floor;
                }
            }
        }
        if (nDry == 0) return new Site(0, wet, total, Math.max(gen.getSeaLevel() + 1, waterTop + ABOVE_WATER));
        Arrays.sort(dry, 0, nDry);
        int trim = nDry / 20;
        int relief = dry[nDry - 1 - trim] - dry[trim];

        // never below the water around it: the streets lie at least two blocks above the sea and every pond nearby
        int street = Math.max(Math.max(dry[nDry / 2], gen.getSeaLevel() + 1), wet > 0 ? waterTop + ABOVE_WATER : Integer.MIN_VALUE);
        return new Site(relief, wet, total, street);
    }

    private static boolean excluded(RandomState state, int x, int z) {
        CourtFrame court = ForsakenCourt.frameFor(state);
        if (court != null && court.distance(x, z) < 260) return true;
        return ChernobylSites.isFor(state) && ChernobylSites.near(x, z) != null;
    }

    @Override
    public @Nullable StructureStart forcedStart(ServerLevel level, BlockPos near) {
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState state = level.getChunkSource().randomState();
        long deadline = System.nanoTime() + FORCED_SEARCH_NANOS;
        int step = 64;
        int bestX = near.getX(), bestZ = near.getZ();
        double bestScore = Double.MAX_VALUE;
        search:
        for (int ring = 0; ring <= 6; ring++) {
            int count = ring == 0 ? 1 : ring * 8;
            for (int i = 0; i < count; i++) {
                if (System.nanoTime() > deadline && bestScore < Double.MAX_VALUE) break search;
                double a = ring == 0 ? 0.0 : Math.PI * 2 * i / count;
                int x = near.getX() + (int) Math.round(Math.cos(a) * ring * step);
                int z = near.getZ() + (int) Math.round(Math.sin(a) * ring * step);
                ChunkPos c = new ChunkPos(new BlockPos(x, 0, z));
                if (excluded(state, c.getMiddleBlockX(), c.getMiddleBlockZ())) continue;
                Site site = sample(gen, level, state, c.getMiddleBlockX(), c.getMiddleBlockZ());
                if (site.street + HEIGHT > level.getMaxBuildHeight()) continue;
                double score = site.relief + 200.0 * site.wet / site.total + ring * 3;
                if (score < bestScore) {
                    bestScore = score;
                    bestX = c.getMiddleBlockX();
                    bestZ = c.getMiddleBlockZ();
                }
                if (site.relief <= 16 && site.wet == 0) break search;
            }
        }

        ChunkPos chunk = new ChunkPos(new BlockPos(bestX, 0, bestZ));
        Site site = sample(gen, level, state, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ());
        int street = Math.min(site.street, level.getMaxBuildHeight() - HEIGHT - 1);
        GenerationStub stub = stub(level.getStructureManager(), chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), street);
        return new StructureStart(this, chunk, 0, stub.getPiecesBuilder().build());
    }

    @Override
    public StructureType<?> type() {
        return ForsakenLandRegistries.CITY_OF_SILVER_TYPE.get();
    }

    private record Site(int relief, int wet, int total, int street) {
    }
}
