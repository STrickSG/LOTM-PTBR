package de.jakob.lotm.dimension.forsaken_land.worldgen;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylStructure;
import de.jakob.lotm.entity.ModEntities;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BiomeDefaultFeatures;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.data.worldgen.placement.VegetationPlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SculkPatchConfiguration;
import net.minecraft.world.level.levelgen.placement.*;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.function.Consumer;

import com.mojang.datafixers.util.Pair;

/**
 * Datagen bootstraps for everything the Forsaken Land needs: features, biomes, noise settings, dimension type,
 * level stem, ruins structure and structure set. Called from {@link de.jakob.lotm.datagen.DimensionProvider}.
 */
public final class ForsakenLandWorldgen {

    private ForsakenLandWorldgen() {}

    // =========================================================================
    // Feature keys
    // =========================================================================

    private static final ResourceKey<ConfiguredFeature<?, ?>> CF_DEAD_SPRUCE   = configured("forsaken_dead_spruce");
    private static final ResourceKey<ConfiguredFeature<?, ?>> CF_DEAD_DARK_OAK = configured("forsaken_dead_dark_oak");
    private static final ResourceKey<ConfiguredFeature<?, ?>> CF_DEAD_MANGROVE = configured("forsaken_dead_mangrove");
    private static final ResourceKey<ConfiguredFeature<?, ?>> CF_DEAD_BLEACHED = configured("forsaken_dead_bleached");
    private static final ResourceKey<ConfiguredFeature<?, ?>> CF_BLACKSTONE_ROCK = configured("forsaken_blackstone_rock");
    private static final ResourceKey<ConfiguredFeature<?, ?>> CF_DEEPSLATE_ROCK  = configured("forsaken_deepslate_rock");
    private static final ResourceKey<ConfiguredFeature<?, ?>> CF_SCULK_PATCH     = configured("forsaken_sculk_patch");

    private static final ResourceKey<PlacedFeature> PF_PLAINS_TREES     = placed("forsaken_plains_trees");
    private static final ResourceKey<PlacedFeature> PF_FOREST_TREES     = placed("forsaken_forest_trees");
    private static final ResourceKey<PlacedFeature> PF_FOREST_SPRUCES   = placed("forsaken_forest_spruces");
    private static final ResourceKey<PlacedFeature> PF_HIGHLAND_TREES   = placed("forsaken_highland_trees");
    private static final ResourceKey<PlacedFeature> PF_MIRE_TREES       = placed("forsaken_mire_trees");
    private static final ResourceKey<PlacedFeature> PF_BARRENS_TREES    = placed("forsaken_barrens_trees");
    private static final ResourceKey<PlacedFeature> PF_HUGE_BROWN_SHROOM = placed("forsaken_huge_brown_mushroom");
    private static final ResourceKey<PlacedFeature> PF_HUGE_RED_SHROOM   = placed("forsaken_huge_red_mushroom");
    private static final ResourceKey<PlacedFeature> PF_BLACKSTONE_ROCKS = placed("forsaken_blackstone_rocks");
    private static final ResourceKey<PlacedFeature> PF_DEEPSLATE_ROCKS  = placed("forsaken_deepslate_rocks");
    private static final ResourceKey<PlacedFeature> PF_SCULK_PATCH      = placed("forsaken_sculk_patch");

    // =========================================================================
    // Configured / placed features
    // =========================================================================

    public static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> ctx) {
        FeatureUtils.register(ctx, CF_DEAD_SPRUCE, ForsakenLandRegistries.DEAD_TREE.get(),
                new DeadTreeConfiguration(Blocks.SPRUCE_LOG.defaultBlockState(), 4, 8, 0.35f, 0.35f));
        FeatureUtils.register(ctx, CF_DEAD_DARK_OAK, ForsakenLandRegistries.DEAD_TREE.get(),
                new DeadTreeConfiguration(Blocks.DARK_OAK_LOG.defaultBlockState(), 5, 11, 0.45f, 0.25f));
        FeatureUtils.register(ctx, CF_DEAD_MANGROVE, ForsakenLandRegistries.DEAD_TREE.get(),
                new DeadTreeConfiguration(Blocks.MANGROVE_LOG.defaultBlockState(), 3, 7, 0.4f, 0.4f));
        FeatureUtils.register(ctx, CF_DEAD_BLEACHED, ForsakenLandRegistries.DEAD_TREE.get(),
                new DeadTreeConfiguration(Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), 3, 6, 0.3f, 0.5f));

        FeatureUtils.register(ctx, CF_BLACKSTONE_ROCK, Feature.FOREST_ROCK,
                new BlockStateConfiguration(Blocks.BLACKSTONE.defaultBlockState()));
        FeatureUtils.register(ctx, CF_DEEPSLATE_ROCK, Feature.FOREST_ROCK,
                new BlockStateConfiguration(Blocks.COBBLED_DEEPSLATE.defaultBlockState()));

        // like the deep dark patches, but without catalysts or shriekers
        FeatureUtils.register(ctx, CF_SCULK_PATCH, Feature.SCULK_PATCH,
                new SculkPatchConfiguration(8, 24, 48, 0, 1, ConstantInt.of(0), 0.0f));
    }

    public static void placedFeatures(BootstrapContext<PlacedFeature> ctx) {
        HolderGetter<ConfiguredFeature<?, ?>> cf = ctx.lookup(Registries.CONFIGURED_FEATURE);

        PlacementUtils.register(ctx, PF_PLAINS_TREES, cf.getOrThrow(CF_DEAD_SPRUCE),
                VegetationPlacements.treePlacement(PlacementUtils.countExtra(0, 0.25f, 1)));
        PlacementUtils.register(ctx, PF_FOREST_TREES, cf.getOrThrow(CF_DEAD_DARK_OAK),
                VegetationPlacements.treePlacement(PlacementUtils.countExtra(4, 0.5f, 2)));
        PlacementUtils.register(ctx, PF_FOREST_SPRUCES, cf.getOrThrow(CF_DEAD_SPRUCE),
                VegetationPlacements.treePlacement(PlacementUtils.countExtra(1, 0.5f, 1)));
        PlacementUtils.register(ctx, PF_HIGHLAND_TREES, cf.getOrThrow(CF_DEAD_SPRUCE),
                VegetationPlacements.treePlacement(PlacementUtils.countExtra(0, 0.25f, 1)));
        PlacementUtils.register(ctx, PF_MIRE_TREES, cf.getOrThrow(CF_DEAD_MANGROVE),
                VegetationPlacements.treePlacement(PlacementUtils.countExtra(1, 0.5f, 1)));
        PlacementUtils.register(ctx, PF_BARRENS_TREES, cf.getOrThrow(CF_DEAD_BLEACHED),
                VegetationPlacements.treePlacement(PlacementUtils.countExtra(0, 0.1f, 1)));

        PlacementUtils.register(ctx, PF_HUGE_BROWN_SHROOM, cf.getOrThrow(TreeFeatures.HUGE_BROWN_MUSHROOM),
                List.of(RarityFilter.onAverageOnceEvery(4), InSquarePlacement.spread(),
                        SurfaceWaterDepthFilter.forMaxDepth(0), PlacementUtils.HEIGHTMAP_OCEAN_FLOOR, BiomeFilter.biome()));
        PlacementUtils.register(ctx, PF_HUGE_RED_SHROOM, cf.getOrThrow(TreeFeatures.HUGE_RED_MUSHROOM),
                List.of(RarityFilter.onAverageOnceEvery(10), InSquarePlacement.spread(),
                        SurfaceWaterDepthFilter.forMaxDepth(0), PlacementUtils.HEIGHTMAP_OCEAN_FLOOR, BiomeFilter.biome()));

        PlacementUtils.register(ctx, PF_BLACKSTONE_ROCKS, cf.getOrThrow(CF_BLACKSTONE_ROCK),
                List.of(RarityFilter.onAverageOnceEvery(2), InSquarePlacement.spread(),
                        PlacementUtils.HEIGHTMAP, BiomeFilter.biome()));
        PlacementUtils.register(ctx, PF_DEEPSLATE_ROCKS, cf.getOrThrow(CF_DEEPSLATE_ROCK),
                List.of(RarityFilter.onAverageOnceEvery(3), InSquarePlacement.spread(),
                        PlacementUtils.HEIGHTMAP, BiomeFilter.biome()));
        PlacementUtils.register(ctx, PF_SCULK_PATCH, cf.getOrThrow(CF_SCULK_PATCH),
                List.of(RarityFilter.onAverageOnceEvery(3), InSquarePlacement.spread(),
                        PlacementUtils.HEIGHTMAP, BiomeFilter.biome()));
    }

    // =========================================================================
    // Biomes
    // =========================================================================

    /** Biome look &amp; feel. Sky and fog are fully replaced by the custom dimension effects. */
    private record Look(float temperature, int grass, int foliage, int water, int waterFog,
                        ParticleOptions particle, float particleChance, boolean whispers) {}

    /** Vegetation flags. Features are always added in this fixed order to keep the feature order consistent. */
    private record Vegetation(ResourceKey<PlacedFeature> trees, ResourceKey<PlacedFeature> extraTrees,
                              boolean hugeMushrooms, boolean deadBushes, ResourceKey<PlacedFeature> grass,
                              boolean mushrooms, boolean swampMushrooms, ResourceKey<PlacedFeature> rocks,
                              boolean sculk, boolean underground) {}

    public static void biomes(BootstrapContext<Biome> ctx) {
        ctx.register(ForsakenLand.FORSAKEN_PLAINS, biome(ctx,
                new Look(0.5f, 0x6E6B4F, 0x5F5B45, 0x26323F, 0x060A10, ParticleTypes.ASH, 0.0025f, false),
                new Vegetation(PF_PLAINS_TREES, null, false, true, VegetationPlacements.PATCH_GRASS_BADLANDS,
                        true, false, null, false, true),
                spawns -> spawns
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEGENERATE.get(), 70, 1, 3))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEGENERATED_BEAST.get(), 50, 2, 4))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SHADOW_LURKER.get(), 45, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.STORM_REMNANT.get(), 15, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SIX_WINGED_GARGOYLE.get(), 8, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.MONSTER_BIRD.get(), 30, 3, 5))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.ANCIENT_WRAITH.get(), 25, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.BLACK_HUNTING_GIANT_LIZARD.get(), 10, 1, 1))));

        ctx.register(ForsakenLand.WITHERED_FOREST, biome(ctx,
                new Look(0.45f, 0x55523F, 0x4A4636, 0x232E38, 0x050910, ParticleTypes.MYCELIUM, 0.006f, true),
                new Vegetation(PF_FOREST_TREES, PF_FOREST_SPRUCES, true, false, VegetationPlacements.PATCH_GRASS_FOREST,
                        true, true, null, false, true),
                spawns -> spawns
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SHADOW_LURKER.get(), 70, 1, 2))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEGENERATE.get(), 50, 1, 3))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEGENERATED_BEAST.get(), 40, 2, 3))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.STORM_REMNANT.get(), 10, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.MONSTER_BIRD.get(), 35, 3, 5))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.ANCIENT_WRAITH.get(), 30, 1, 1))));

        ctx.register(ForsakenLand.SHADOWED_HIGHLANDS, biome(ctx,
                new Look(0.25f, 0x5E6158, 0x51544B, 0x22303C, 0x050A10, ParticleTypes.ASH, 0.004f, false),
                new Vegetation(PF_HIGHLAND_TREES, null, false, true, null,
                        false, false, PF_DEEPSLATE_ROCKS, false, true),
                spawns -> spawns
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SIX_WINGED_GARGOYLE.get(), 55, 1, 2))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.STORM_REMNANT.get(), 40, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SHADOW_LURKER.get(), 30, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEGENERATED_BEAST.get(), 25, 2, 3))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.BLACK_HUNTING_GIANT_LIZARD.get(), 35, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.MONSTER_BIRD.get(), 25, 3, 5))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.ANCIENT_WRAITH.get(), 20, 1, 1))));

        ctx.register(ForsakenLand.DEGENERATE_MIRE, biome(ctx,
                new Look(0.6f, 0x4D5A3E, 0x434E36, 0x2D3526, 0x0B0F09, ParticleTypes.SPORE_BLOSSOM_AIR, 0.004f, true),
                new Vegetation(PF_MIRE_TREES, null, false, true, null,
                        true, true, null, true, true),
                spawns -> spawns
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEGENERATE.get(), 85, 2, 4))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SHADOW_LURKER.get(), 35, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEGENERATED_BEAST.get(), 30, 2, 3))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SWAMP_GIANT.get(), 8, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.MONSTER_BIRD.get(), 15, 3, 4))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEEP_SEA_NAGA.get(), 10, 1, 1))));

        ctx.register(ForsakenLand.ASHEN_BARRENS, biome(ctx,
                new Look(0.9f, 0x7C7058, 0x6A604C, 0x2A2F35, 0x07090C, ParticleTypes.WHITE_ASH, 0.012f, false),
                new Vegetation(PF_BARRENS_TREES, null, false, true, null,
                        false, false, PF_BLACKSTONE_ROCKS, false, true),
                spawns -> spawns
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.STORM_REMNANT.get(), 55, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SIX_WINGED_GARGOYLE.get(), 35, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEGENERATE.get(), 30, 1, 2))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SHADOW_LURKER.get(), 20, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.BLACK_HUNTING_GIANT_LIZARD.get(), 45, 1, 2))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.ANCIENT_WRAITH.get(), 15, 1, 1))));

        ctx.register(ForsakenLand.BLACKWATER_RIVER, biome(ctx,
                new Look(0.5f, 0x5F5E4A, 0x55533F, 0x1B2530, 0x04070B, null, 0f, false),
                new Vegetation(null, null, false, false, null, false, false, null, false, true),
                spawns -> spawns
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.SHADOW_LURKER.get(), 20, 1, 1))
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEEP_SEA_NAGA.get(), 25, 1, 2))));

        ctx.register(ForsakenLand.SEA_OF_RUINS, biome(ctx,
                new Look(0.5f, 0x5F5E4A, 0x55533F, 0x16202B, 0x030508, null, 0f, false),
                new Vegetation(null, null, false, false, null, false, false, null, false, true),
                spawns -> spawns
                        .addSpawn(MobCategory.MONSTER, data(ModEntities.DEEP_SEA_NAGA.get(), 60, 1, 3))));
    }

    private static MobSpawnSettings.SpawnerData data(EntityType<?> type, int weight, int min, int max) {
        return new MobSpawnSettings.SpawnerData(type, weight, min, max);
    }

    private static Biome biome(BootstrapContext<Biome> ctx, Look look, Vegetation veg,
                               Consumer<MobSpawnSettings.Builder> spawns) {
        var placed = ctx.lookup(Registries.PLACED_FEATURE);
        var carvers = ctx.lookup(Registries.CONFIGURED_CARVER);
        BiomeGenerationSettings.Builder gen = new BiomeGenerationSettings.Builder(placed, carvers);

        // shared features, always in vanilla order
        BiomeDefaultFeatures.addDefaultCarversAndLakes(gen);
        BiomeDefaultFeatures.addDefaultCrystalFormations(gen);
        if (veg.underground()) BiomeDefaultFeatures.addDefaultUndergroundVariety(gen);
        BiomeDefaultFeatures.addDefaultSprings(gen);
        BiomeDefaultFeatures.addDefaultOres(gen);
        BiomeDefaultFeatures.addDefaultSoftDisks(gen);

        if (veg.rocks() != null) gen.addFeature(GenerationStep.Decoration.LOCAL_MODIFICATIONS, veg.rocks());

        // vegetation, fixed order
        if (veg.trees() != null) gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, veg.trees());
        if (veg.extraTrees() != null) gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, veg.extraTrees());
        if (veg.hugeMushrooms()) {
            gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, PF_HUGE_BROWN_SHROOM);
            gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, PF_HUGE_RED_SHROOM);
        }
        if (veg.deadBushes()) gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, VegetationPlacements.PATCH_DEAD_BUSH);
        if (veg.grass() != null) gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, veg.grass());
        if (veg.mushrooms()) {
            gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, VegetationPlacements.BROWN_MUSHROOM_NORMAL);
            gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, VegetationPlacements.RED_MUSHROOM_NORMAL);
        }
        if (veg.swampMushrooms()) gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, VegetationPlacements.BROWN_MUSHROOM_SWAMP);
        if (veg.sculk()) gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, PF_SCULK_PATCH);

        BiomeSpecialEffects.Builder fx = new BiomeSpecialEffects.Builder()
                .skyColor(0x05060A)
                .fogColor(0x0A0C12)
                .waterColor(look.water())
                .waterFogColor(look.waterFog())
                .grassColorOverride(look.grass())
                .foliageColorOverride(look.foliage())
                .ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
                .backgroundMusic(Musics.createGameMusic(SoundEvents.MUSIC_BIOME_DEEP_DARK));
        if (look.particle() != null) fx.ambientParticle(new AmbientParticleSettings(look.particle(), look.particleChance()));
        if (look.whispers()) fx.ambientAdditionsSound(new AmbientAdditionsSettings(SoundEvents.AMBIENT_SOUL_SAND_VALLEY_ADDITIONS, 0.0025));

        MobSpawnSettings.Builder mobs = new MobSpawnSettings.Builder();
        spawns.accept(mobs);

        return new Biome.BiomeBuilder()
                .hasPrecipitation(false)
                .temperature(look.temperature())
                .downfall(0.0f)
                .specialEffects(fx.build())
                .mobSpawnSettings(mobs.build())
                .generationSettings(gen.build())
                .build();
    }

    // =========================================================================
    // Terrain
    // =========================================================================

    /** Vanilla overworld terrain shaping, with the land's own surface. */
    public static void noiseSettings(BootstrapContext<NoiseGeneratorSettings> ctx) {
        NoiseGeneratorSettings base = NoiseGeneratorSettings.overworld(ctx, false, false);
        ctx.register(ForsakenLand.NOISE_SETTINGS, new NoiseGeneratorSettings(
                base.noiseSettings(),
                Blocks.STONE.defaultBlockState(),
                Blocks.WATER.defaultBlockState(),
                base.noiseRouter(),
                ForsakenLandSurfaceRules.build(),
                base.spawnTarget(),
                63,
                false,
                true,
                true,
                false));
    }

    /**
     * Biome layout on top of the overworld climate noises:
     * oceans become the Sea of Ruins, valleys become rivers, low erosion becomes the highlands and the rest is split by
     * temperature and humidity.
     */
    private static List<Pair<Climate.ParameterPoint, Holder<Biome>>> climate(HolderGetter<Biome> biomes) {
        Climate.Parameter full = Climate.Parameter.span(-1.0f, 1.0f);
        Climate.Parameter depth = Climate.Parameter.span(-1.0f, 1.0f);
        Climate.Parameter land = Climate.Parameter.span(-0.19f, 1.0f);
        Climate.Parameter inland = Climate.Parameter.span(-0.11f, 1.0f);
        Climate.Parameter lowErosion = Climate.Parameter.span(-1.0f, -0.375f);
        Climate.Parameter flatErosion = Climate.Parameter.span(-0.375f, 1.0f);
        Climate.Parameter valley = Climate.Parameter.span(-0.05f, 0.05f);
        Climate.Parameter dry = Climate.Parameter.span(-1.0f, 0.1f);
        Climate.Parameter humid = Climate.Parameter.span(0.1f, 1.0f);

        List<Pair<Climate.ParameterPoint, Holder<Biome>>> list = new ArrayList<>();
        Holder<Biome> sea = biomes.getOrThrow(ForsakenLand.SEA_OF_RUINS);
        Holder<Biome> river = biomes.getOrThrow(ForsakenLand.BLACKWATER_RIVER);
        Holder<Biome> highlands = biomes.getOrThrow(ForsakenLand.SHADOWED_HIGHLANDS);
        Holder<Biome> plains = biomes.getOrThrow(ForsakenLand.FORSAKEN_PLAINS);
        Holder<Biome> forest = biomes.getOrThrow(ForsakenLand.WITHERED_FOREST);
        Holder<Biome> mire = biomes.getOrThrow(ForsakenLand.DEGENERATE_MIRE);
        Holder<Biome> barrens = biomes.getOrThrow(ForsakenLand.ASHEN_BARRENS);

        list.add(Pair.of(Climate.parameters(full, full, Climate.Parameter.span(-1.2f, -0.19f), full, depth, full, 0f), sea));
        list.add(Pair.of(Climate.parameters(full, full, inland, flatErosion, depth, valley, 0f), river));
        list.add(Pair.of(Climate.parameters(full, full, inland, lowErosion, depth, full, 0f), highlands));

        for (Climate.Parameter weirdness : new Climate.Parameter[]{
                Climate.Parameter.span(-1.0f, -0.05f), Climate.Parameter.span(0.05f, 1.0f)}) {
            list.add(Pair.of(Climate.parameters(Climate.Parameter.span(0.2f, 1.0f), dry, land, flatErosion, depth, weirdness, 0f), barrens));
            list.add(Pair.of(Climate.parameters(Climate.Parameter.span(-1.0f, 0.2f), dry, land, flatErosion, depth, weirdness, 0f), plains));
            list.add(Pair.of(Climate.parameters(full, humid, land, Climate.Parameter.span(-0.375f, 0.45f), depth, weirdness, 0f), forest));
            list.add(Pair.of(Climate.parameters(full, humid, land, Climate.Parameter.span(0.45f, 1.0f), depth, weirdness, 0f), mire));
        }
        return list;
    }

    public static void dimensionType(BootstrapContext<DimensionType> ctx) {
        ctx.register(ForsakenLand.DIMENSION_TYPE, new DimensionType(
                OptionalLong.of(ForsakenLand.FIXED_TIME), // the sky is frozen in night
                true,   // sky light, so lightning can light up the land
                false,
                false,
                false,  // not natural: compasses and clocks spin, you cannot tell the time here
                1.0,
                true,
                false,
                -64, 384, 384,
                BlockTags.INFINIBURN_OVERWORLD,
                ForsakenLand.ID,
                0.0f,
                new DimensionType.MonsterSettings(false, false, UniformInt.of(0, 7), 0)));
    }

    public static void levelStem(BootstrapContext<LevelStem> ctx) {
        var biomes = ctx.lookup(Registries.BIOME);
        var types = ctx.lookup(Registries.DIMENSION_TYPE);
        var noise = ctx.lookup(Registries.NOISE_SETTINGS);

        ctx.register(ForsakenLand.LEVEL_STEM, new LevelStem(
                types.getOrThrow(ForsakenLand.DIMENSION_TYPE),
                new NoiseBasedChunkGenerator(
                        MultiNoiseBiomeSource.createFromList(new Climate.ParameterList<>(climate(biomes))),
                        noise.getOrThrow(ForsakenLand.NOISE_SETTINGS))));
    }

    // =========================================================================
    // Structures
    // =========================================================================

    public static void structures(BootstrapContext<Structure> ctx) {
        var biomes = ctx.lookup(Registries.BIOME);
        HolderSet<Biome> where = HolderSet.direct(
                biomes.getOrThrow(ForsakenLand.FORSAKEN_PLAINS),
                biomes.getOrThrow(ForsakenLand.WITHERED_FOREST),
                biomes.getOrThrow(ForsakenLand.SHADOWED_HIGHLANDS),
                biomes.getOrThrow(ForsakenLand.DEGENERATE_MIRE),
                biomes.getOrThrow(ForsakenLand.ASHEN_BARRENS),
                biomes.getOrThrow(ForsakenLand.SEA_OF_RUINS));

        // the ruins of the lost civilisations are haunted by their dead
        var haunted = new StructureSpawnOverride(StructureSpawnOverride.BoundingBoxType.PIECE, WeightedRandomList.create(
                data(ModEntities.ANCIENT_WRAITH.get(), 3, 1, 2),
                data(ModEntities.SHADOW_LURKER.get(), 1, 1, 1)));

        ctx.register(ForsakenLand.RUINS, new ForsakenRuinsStructure(new Structure.StructureSettings(
                where, Map.of(MobCategory.MONSTER, haunted), GenerationStep.Decoration.SURFACE_STRUCTURES, TerrainAdjustment.NONE)));

        // "Nearby in the darkness is a desolate moor. At the end of the moor was a pitch-black city overgrown with
        // weeds, the City of Silver." The city keeps its streets lit, so nothing crawls out of the dark inside it.
        var noMonsters = new StructureSpawnOverride(StructureSpawnOverride.BoundingBoxType.STRUCTURE,
                WeightedRandomList.create());
        // the city shapes its own terrain (CityOfSilverFoundationPiece), so no terrain adaptation here
        ctx.register(ForsakenLand.CHERNOBYL, new ChernobylStructure(new Structure.StructureSettings(
                HolderSet.direct(
                        biomes.getOrThrow(ForsakenLand.FORSAKEN_PLAINS), biomes.getOrThrow(ForsakenLand.WITHERED_FOREST),
                        biomes.getOrThrow(ForsakenLand.SHADOWED_HIGHLANDS), biomes.getOrThrow(ForsakenLand.DEGENERATE_MIRE),
                        biomes.getOrThrow(ForsakenLand.ASHEN_BARRENS), biomes.getOrThrow(ForsakenLand.BLACKWATER_RIVER)),
                Map.of(),
                GenerationStep.Decoration.SURFACE_STRUCTURES,
                TerrainAdjustment.NONE)));

        ctx.register(ForsakenLand.CITY_OF_SILVER, new CityOfSilverStructure(new Structure.StructureSettings(
                HolderSet.direct(biomes.getOrThrow(ForsakenLand.FORSAKEN_PLAINS)),
                Map.of(MobCategory.MONSTER, noMonsters),
                GenerationStep.Decoration.SURFACE_STRUCTURES,
                TerrainAdjustment.NONE)));
    }

    public static void structureSets(BootstrapContext<StructureSet> ctx) {
        var structures = ctx.lookup(Registries.STRUCTURE);
        var sets = ctx.lookup(Registries.STRUCTURE_SET);

        // rare: one attempt per 896x896 blocks, which only succeeds on dry, level moorland
        ctx.register(ForsakenLand.CITY_OF_SILVER_SET, new StructureSet(
                structures.getOrThrow(ForsakenLand.CITY_OF_SILVER),
                new RandomSpreadStructurePlacement(56, 28, RandomSpreadType.LINEAR, 1352_0005)));

        ctx.register(ForsakenLand.CHERNOBYL_SET, new StructureSet(structures.getOrThrow(ForsakenLand.CHERNOBYL),
                ChernobylSites.PLACEMENT));

        // no ruins inside (or right next to) the City of Silver
        ctx.register(ForsakenLand.RUINS_SET, new StructureSet(
                structures.getOrThrow(ForsakenLand.RUINS),
                new RandomSpreadStructurePlacement(Vec3i.ZERO, StructurePlacement.FrequencyReductionMethod.DEFAULT, 1.0f,
                        482910377, Optional.of(new StructurePlacement.ExclusionZone(
                                sets.getOrThrow(ForsakenLand.CITY_OF_SILVER_SET), 9)),
                        16, 6, RandomSpreadType.LINEAR)));
    }

    // =========================================================================

    private static ResourceKey<ConfiguredFeature<?, ?>> configured(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, name));
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, name));
    }
}
