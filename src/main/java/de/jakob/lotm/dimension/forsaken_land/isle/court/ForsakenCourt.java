package de.jakob.lotm.dimension.forsaken_land.isle.court;

import com.mojang.logging.LogUtils;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import de.jakob.lotm.dimension.forsaken_land.isle.ForsakenIsle;
import de.jakob.lotm.util.mixin.RandomStateAccessor;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylTerrainAccess;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import de.jakob.lotm.dimension.forsaken_land.isle.IsleBiomeHost;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class ForsakenCourt {

    private ForsakenCourt() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final double SEA = -0.19;
    private static final double DEEP_SEA = -0.35;
    private static final double INLAND = -0.11;
    private static final int MAX_X = ForsakenLand.FOG_BARRIER_X - 1500;

    public record State(CourtFrame frame, RandomState randomState) {}

    private static volatile State state;

    private static volatile CourtFrame clientFrame;

    @Nullable
    public static State state() {
        return state;
    }

    @Nullable
    public static CourtFrame frame() {
        State s = state;
        return s == null ? null : s.frame;
    }

    @Nullable
    public static CourtFrame clientFrame() {
        return clientFrame;
    }

    public static void setClientFrame(@Nullable CourtFrame frame) {
        clientFrame = frame;
    }

    public static void reset() {
        state = null;
    }

    public static void install(ServerLevel level) {
        state = null;
        if (!(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator)) return;
        RandomState random = level.getChunkSource().randomState();
        NoiseRouter router = random.router();
        DensityFunction finalDensity = router.finalDensity();
        DensityFunction initialDensity = router.initialDensityWithoutJaggedness();
        if (finalDensity instanceof CourtTerrain t) finalDensity = t.vanilla();
        if (initialDensity instanceof CourtTerrain t) initialDensity = t.vanilla();
        finalDensity = ChernobylTerrainAccess.unwrap(finalDensity);
        initialDensity = ChernobylTerrainAccess.unwrap(initialDensity);

        Site site = level.getDataStorage().computeIfAbsent(Site.FACTORY, Site.NAME);
        if (site.frame == null) {
            site.frame = findSite(router.continents(), level.getSeed());
            site.setDirty();
        }
        CourtFrame frame = site.frame;
        LOGGER.info("Giant King's Court in the Forsaken Land at {} {}, facing {}",
                frame.worldX(CourtFrame.LENGTH / 2, CourtFrame.WIDTH / 2), frame.worldZ(CourtFrame.LENGTH / 2, CourtFrame.WIDTH / 2),
                frame.quarter());

        SimplexNoise rough = new SimplexNoise(RandomSource.create(level.getSeed() ^ 0x6C0A47L));
        ChernobylTerrainAccess.install(level, random, finalDensity, router.continents(), frame);
        SimplexNoise chernobylRough = new SimplexNoise(RandomSource.create(level.getSeed() ^ 0x1986L));
        initialDensity = ChernobylTerrainAccess.wrap(initialDensity, chernobylRough);
        finalDensity = ChernobylTerrainAccess.wrap(finalDensity, chernobylRough);
        ((RandomStateAccessor) (Object) random).lotm$setRouter(new NoiseRouter(
                router.barrierNoise(), router.fluidLevelFloodednessNoise(), router.fluidLevelSpreadNoise(), router.lavaNoise(),
                router.temperature(), router.vegetation(), router.continents(), router.erosion(), router.depth(), router.ridges(),
                new CourtTerrain(initialDensity, frame, rough),
                new CourtTerrain(finalDensity, frame, rough),
                router.veinToggle(), router.veinRidged(), router.veinGap()));
        state = new State(frame, random);

        Holder<Biome> court = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(ForsakenIsle.COURT);
        Holder<Biome> moor = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(ForsakenLand.FORSAKEN_PLAINS);
        if (level.getChunkSource().getGenerator().getBiomeSource() instanceof IsleBiomeHost host) {
            host.lotm$setBiomeOverride((qx, qz) -> {
                int x = QuartPos.toBlock(qx) + 2, z = QuartPos.toBlock(qz) + 2;
                if (CourtGround.near(frame.courtX(x, z), frame.courtZ(x, z), 6)) return court;
                return de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites.onHill(x, z) ? moor : null;
            });
        }
    }

    @Nullable
    public static CourtFrame frameFor(RandomState random) {
        State s = state;
        if (s != null && s.randomState == random) return s.frame;
        ForsakenIsle.State isle = ForsakenIsle.state();
        if (isle != null && isle.randomState() == random) return CourtFrame.of(isle.geometry());
        return null;
    }

    static CourtFrame findSite(DensityFunction continents, long seed) {
        RandomSource random = RandomSource.create(seed ^ 0x6C0A47C0A1L);
        double start = random.nextDouble() * Mth.TWO_PI;
        CourtFrame best = null;
        double bestScore = -1;
        for (int ring = 0; ring < 16; ring++) {
            double radius = 400 + ring * 300;
            int count = 12 + ring * 3;
            for (int i = 0; i < count; i++) {
                double angle = start + i * Mth.TWO_PI / count;
                int x = Mth.floor(Math.cos(angle) * radius), z = Mth.floor(Math.sin(angle) * radius);
                if (x > MAX_X) continue;
                for (int quarter = 0; quarter < 4; quarter++) {
                    CourtFrame frame = CourtFrame.around(x, z, quarter);
                    if (frame.worldX(CourtFrame.LENGTH + 600, CourtFrame.WIDTH / 2) > MAX_X) continue;
                    double score = score(continents, frame);
                    if (score >= 0.97) {
                        LOGGER.info("Giant King's Court: Forsaken Land site {}% fitting", Math.round(score * 100));
                        return frame;
                    }
                    if (score - ring * 0.01 > bestScore) {
                        bestScore = score - ring * 0.01;
                        best = frame;
                    }
                }
            }
        }
        LOGGER.info("Giant King's Court: no perfect coast in the Forsaken Land, using the best one found");
        return best;
    }

    static double score(DensityFunction continents, CourtFrame frame) {
        int seaN = 0, sea = 0, deep = 0, landN = 0, land = 0;
        for (int cx = 260; cx <= 900; cx += 80) {
            for (int cz = -120; cz <= CourtFrame.WIDTH + 120; cz += 50) {
                double c = sample(continents, frame, cx, cz);
                seaN++;
                if (c < SEA) sea++;
                if (cx >= 500 && c < DEEP_SEA) deep++;
            }
        }
        for (int cx = -160; cx <= 150; cx += 40) {
            for (int cz = 0; cz <= CourtFrame.WIDTH; cz += 40) {
                landN++;
                if (sample(continents, frame, cx, cz) > INLAND) land++;
            }
        }
        double deepN = seaN * 5.0 / 9.0;
        return 0.5 * sea / seaN + 0.15 * Math.min(1.0, deep / deepN) + 0.35 * land / landN;
    }

    private static double sample(DensityFunction continents, CourtFrame frame, int cx, int cz) {
        return continents.compute(new DensityFunction.SinglePointContext(frame.worldX(cx, cz), 0, frame.worldZ(cx, cz)));
    }

    @Nullable
    public static Vec3 arrival(ServerLevel level) {
        CourtFrame frame = frame();
        if (frame == null) return null;
        int x = frame.worldX(-28, CourtFrame.WIDTH / 2), z = frame.worldZ(-28, CourtFrame.WIDTH / 2);
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new Vec3(x + 0.5, y, z + 0.5);
    }

    static final class Site extends SavedData {
        static final String NAME = LOTMCraft.MOD_ID + "_giant_kings_court";
        static final SavedData.Factory<Site> FACTORY = new SavedData.Factory<>(Site::new, Site::load, null);

        CourtFrame frame;

        static Site load(CompoundTag tag, HolderLookup.Provider registries) {
            Site site = new Site();
            if (tag.contains("x")) site.frame = new CourtFrame(tag.getInt("x"), tag.getInt("z"), tag.getInt("quarter"));
            return site;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (frame != null) {
                tag.putInt("x", frame.centerX());
                tag.putInt("z", frame.centerZ());
                tag.putInt("quarter", frame.quarter());
            }
            return tag;
        }
    }
}
