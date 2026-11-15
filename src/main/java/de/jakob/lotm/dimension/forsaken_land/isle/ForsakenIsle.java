package de.jakob.lotm.dimension.forsaken_land.isle;

import com.mojang.logging.LogUtils;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.mixin.RandomStateAccessor;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class ForsakenIsle {

    private ForsakenIsle() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final ResourceKey<Biome> ISLE = ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "forsaken_isle"));
    public static final ResourceKey<Biome> BERSERK_SEA = ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "berserk_sea"));
    public static final ResourceKey<Biome> COURT = ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "giant_kings_court"));

    private static final int MIN_DISTANCE = 3000;
    private static final int RING_STEP = 300;
    private static final int RINGS = 12;
    private static final double GOOD_SITE = 0.85;
    private static final double DISTANCE_PENALTY = 0.03;
    private static final double OCEAN = -0.19;

    public record State(IsleShape shape, Holder<Biome> isle, Holder<Biome> sea, Holder<Biome> court, RandomState randomState) {
        public IsleGeometry geometry() {
            return shape.geometry();
        }
    }

    private static volatile State state;

    private static volatile IsleGeometry clientGeometry;

    @Nullable
    public static State state() {
        return state;
    }

    @Nullable
    public static IsleGeometry clientGeometry() {
        return clientGeometry;
    }

    public static void setClientGeometry(@Nullable IsleGeometry geometry) {
        clientGeometry = geometry;
    }

    public static void reset() {
        state = null;
    }

    /** Called when the overworld is loaded, before its first chunk is generated. */
    public static void install(ServerLevel overworld) {
        state = null;
        ChunkGenerator generator = overworld.getChunkSource().getGenerator();
        if (!(generator instanceof NoiseBasedChunkGenerator)) {
            LOGGER.info("Forsaken Isle: the overworld has no noise terrain, so there is no isle in this world");
            return;
        }
        RandomState random = overworld.getChunkSource().randomState();
        NoiseRouter router = random.router();
        DensityFunction finalDensity = router.finalDensity();
        DensityFunction initialDensity = router.initialDensityWithoutJaggedness();
        if (finalDensity instanceof IsleTerrain t) finalDensity = t.vanilla();
        if (initialDensity instanceof IsleTerrain t) initialDensity = t.vanilla();

        Site site = overworld.getDataStorage().computeIfAbsent(Site.FACTORY, Site.NAME);
        if (site.geometry == null) {
            site.geometry = findSite(router, overworld.getSeed());
            site.setDirty();
            LOGGER.info("Forsaken Isle placed at {} {}", site.geometry.centerX(), site.geometry.centerZ());
        }
        // sites chosen before the Giant King's Court existed may have their gap at any angle
        float snapped = IsleGeometry.snap(site.geometry.gapAngle());
        if (snapped != site.geometry.gapAngle()) {
            site.geometry = new IsleGeometry(site.geometry.centerX(), site.geometry.centerZ(), snapped);
            site.setDirty();
        }

        IsleShape shape = new IsleShape(site.geometry, overworld.getSeed());
        ((RandomStateAccessor) (Object) random).lotm$setRouter(new NoiseRouter(
                router.barrierNoise(),
                router.fluidLevelFloodednessNoise(),
                router.fluidLevelSpreadNoise(),
                router.lavaNoise(),
                router.temperature(),
                router.vegetation(),
                router.continents(),
                router.erosion(),
                router.depth(),
                router.ridges(),
                new IsleTerrain(initialDensity, shape, 0),
                new IsleTerrain(finalDensity, shape, 0),
                router.veinToggle(),
                router.veinRidged(),
                router.veinGap()));

        Registry<Biome> biomes = overworld.registryAccess().registryOrThrow(Registries.BIOME);
        state = new State(shape, biomes.getHolderOrThrow(ISLE), biomes.getHolderOrThrow(BERSERK_SEA), biomes.getHolderOrThrow(COURT), random);
        if (generator.getBiomeSource() instanceof IsleBiomeHost host) {
            host.lotm$setBiomeOverride(ForsakenIsle::biomeAt);
        } else {
            LOGGER.warn("Forsaken Isle: the overworld's biomes are not multi-noise, the isle keeps the overworld's biomes");
        }
    }

    @Nullable
    public static Holder<Biome> biomeAt(int quartX, int quartZ) {
        State s = state;
        if (s == null) return null;
        IsleShape.Kind kind = s.shape.kind(QuartPos.toBlock(quartX) + 2, QuartPos.toBlock(quartZ) + 2);
        if (kind == null) return null;
        return kind == IsleShape.Kind.ISLE ? s.isle : kind == IsleShape.Kind.COURT ? s.court : s.sea;
    }

    static IsleGeometry findSite(NoiseRouter router, long seed) {
        RandomSource random = RandomSource.create(seed ^ 0x1F0C5EED2L);
        double start = random.nextDouble() * Mth.TWO_PI;
        float gap = random.nextInt(4) * Mth.HALF_PI;

        IsleGeometry best = null;
        double bestScore = -1;
        for (int ring = 0; ring < RINGS; ring++) {
            double radius = MIN_DISTANCE + ring * RING_STEP;
            int count = 16 + ring * 2;
            for (int i = 0; i < count; i++) {
                double angle = start + i * Mth.TWO_PI / count;
                int x = Mth.floor(Math.cos(angle) * radius);
                int z = Mth.floor(Math.sin(angle) * radius);
                double score = oceanScore(router.continents(), x, z);
                if (score >= GOOD_SITE) {
                    LOGGER.info("Forsaken Isle: site {}% open sea", Math.round(score * 100));
                    return new IsleGeometry(x, z, gap);
                }
                if (score - ring * DISTANCE_PENALTY > bestScore) {
                    bestScore = score - ring * DISTANCE_PENALTY;
                    best = new IsleGeometry(x, z, gap);
                }
            }
        }
        LOGGER.info("Forsaken Isle: no fully open sea nearby, the Berserk Sea will meet the coast in places");
        return best;
    }

    static double oceanScore(DensityFunction continents, int cx, int cz) {
        int reach = IsleGeometry.BLEND_END + 50;
        int edgeFrom = IsleGeometry.BLEND_START - 100;
        int inner = 0, innerOcean = 0, edge = 0, edgeOcean = 0;
        for (int dx = -reach; dx <= reach; dx += 120) {
            for (int dz = -reach; dz <= reach; dz += 120) {
                int d2 = dx * dx + dz * dz;
                if (d2 > reach * reach) continue;
                boolean ocean = continents.compute(new DensityFunction.SinglePointContext(cx + dx, 0, cz + dz)) < OCEAN;
                if (d2 >= edgeFrom * edgeFrom) {
                    edge++;
                    if (ocean) edgeOcean++;
                } else {
                    inner++;
                    if (ocean) innerOcean++;
                }
            }
        }
        return 0.75 * edgeOcean / edge + 0.25 * innerOcean / inner;
    }

    static final class Site extends SavedData {
        static final String NAME = LOTMCraft.MOD_ID + "_forsaken_isle";
        static final SavedData.Factory<Site> FACTORY = new SavedData.Factory<>(Site::new, Site::load, null);

        IsleGeometry geometry;

        static Site load(CompoundTag tag, HolderLookup.Provider registries) {
            Site site = new Site();
            if (tag.contains("x")) {
                site.geometry = new IsleGeometry(tag.getInt("x"), tag.getInt("z"), tag.getFloat("gap"));
            }
            return site;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (geometry != null) {
                tag.putInt("x", geometry.centerX());
                tag.putInt("z", geometry.centerZ());
                tag.putFloat("gap", geometry.gapAngle());
            }
            return tag;
        }
    }
}
