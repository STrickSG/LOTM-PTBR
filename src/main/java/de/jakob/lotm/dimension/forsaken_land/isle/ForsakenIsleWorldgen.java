package de.jakob.lotm.dimension.forsaken_land.isle;

import com.mojang.datafixers.util.Pair;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BiomeDefaultFeatures;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.biome.OverworldBiomes;
import net.minecraft.data.worldgen.placement.VegetationPlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.AmbientMoodSettings;
import net.minecraft.world.level.biome.AmbientParticleSettings;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.core.HolderSet;
import de.jakob.lotm.dimension.forsaken_land.isle.court.GiantKingsCourtPlacement;
import de.jakob.lotm.dimension.forsaken_land.isle.court.GiantKingsCourtStructure;
import java.util.Map;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;

import java.util.function.Consumer;

import static net.minecraft.world.level.levelgen.SurfaceRules.*;

public final class ForsakenIsleWorldgen {

    private ForsakenIsleWorldgen() {}

    private static final ResourceKey<PlacedFeature> DEAD_TREES = placed("forsaken_plains_trees");
    private static final ResourceKey<PlacedFeature> BLACKSTONE_ROCKS = placed("forsaken_blackstone_rocks");

    public static void biomes(BootstrapContext<Biome> ctx) {
        var placed = ctx.lookup(Registries.PLACED_FEATURE);
        var carvers = ctx.lookup(Registries.CONFIGURED_CARVER);

        BiomeGenerationSettings.Builder gen = new BiomeGenerationSettings.Builder(placed, carvers);
        BiomeDefaultFeatures.addDefaultCarversAndLakes(gen);
        BiomeDefaultFeatures.addDefaultCrystalFormations(gen);
        BiomeDefaultFeatures.addDefaultMonsterRoom(gen);
        BiomeDefaultFeatures.addDefaultUndergroundVariety(gen);
        BiomeDefaultFeatures.addDefaultSprings(gen);
        BiomeDefaultFeatures.addSurfaceFreezing(gen);
        BiomeDefaultFeatures.addDefaultOres(gen);
        BiomeDefaultFeatures.addDefaultSoftDisks(gen);
        gen.addFeature(GenerationStep.Decoration.LOCAL_MODIFICATIONS, BLACKSTONE_ROCKS);
        gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, DEAD_TREES);
        gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, VegetationPlacements.PATCH_GRASS_BADLANDS);
        gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, VegetationPlacements.PATCH_DEAD_BUSH);
        gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, VegetationPlacements.BROWN_MUSHROOM_NORMAL);
        gen.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, VegetationPlacements.RED_MUSHROOM_NORMAL);

        MobSpawnSettings.Builder isleMobs = new MobSpawnSettings.Builder();
        isleMobs.addSpawn(MobCategory.MONSTER, new MobSpawnSettings.SpawnerData(ModEntities.DEGENERATE.get(), 60, 1, 3));
        isleMobs.addSpawn(MobCategory.MONSTER, new MobSpawnSettings.SpawnerData(ModEntities.SHADOW_LURKER.get(), 30, 1, 1));
        isleMobs.addSpawn(MobCategory.MONSTER, new MobSpawnSettings.SpawnerData(ModEntities.ANCIENT_WRAITH.get(), 15, 1, 1));

        ctx.register(ForsakenIsle.ISLE, new Biome.BiomeBuilder()
                .hasPrecipitation(true)
                .temperature(0.5f)
                .downfall(0.9f)
                .specialEffects(new BiomeSpecialEffects.Builder()
                        .skyColor(0x05060A)
                        .fogColor(0x0A0C12)
                        .waterColor(0x26323F)
                        .waterFogColor(0x060A10)
                        .grassColorOverride(0x6E6B4F)
                        .foliageColorOverride(0x5F5B45)
                        .ambientParticle(new AmbientParticleSettings(ParticleTypes.ASH, 0.004f))
                        .ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
                        .backgroundMusic(Musics.createGameMusic(SoundEvents.MUSIC_BIOME_DEEP_DARK))
                        .build())
                .mobSpawnSettings(isleMobs.build())
                .generationSettings(gen.build())
                .build());

        Biome ocean = OverworldBiomes.ocean(placed, carvers, true);
        ctx.register(ForsakenIsle.BERSERK_SEA, new Biome.BiomeBuilder()
                .hasPrecipitation(true)
                .temperature(0.5f)
                .downfall(1.0f)
                .specialEffects(new BiomeSpecialEffects.Builder()
                        .skyColor(0x2A2F38)
                        .fogColor(0x30363F)
                        .waterColor(0x1C2934)
                        .waterFogColor(0x081016)
                        .ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
                        .build())
                .mobSpawnSettings(ocean.getMobSettings())
                .generationSettings(ocean.getGenerationSettings())
                .build());

        ctx.register(ForsakenIsle.COURT, new Biome.BiomeBuilder()
                .hasPrecipitation(false)
                .temperature(0.8f)
                .downfall(0.0f)
                .specialEffects(new BiomeSpecialEffects.Builder()
                        .skyColor(0xD98A5A)
                        .fogColor(0xE09A62)
                        .waterColor(0xC8923C)
                        .waterFogColor(0x6E4418)
                        .grassColorOverride(0x9A8A52)
                        .foliageColorOverride(0x8A7A46)
                        .ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
                        .backgroundMusic(Musics.createGameMusic(SoundEvents.MUSIC_BIOME_DEEP_DARK))
                        .build())
                .mobSpawnSettings(new MobSpawnSettings.Builder().build())
                .generationSettings(new BiomeGenerationSettings.Builder(placed, carvers).build())
                .build());
    }

    public static final ResourceKey<Structure> COURT_STRUCTURE = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "giant_kings_court"));
    public static final ResourceKey<StructureSet> COURT_SET = ResourceKey.create(Registries.STRUCTURE_SET,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "giant_kings_court"));

    public static void structures(BootstrapContext<Structure> ctx) {
        var biomes = ctx.lookup(Registries.BIOME);
        var noMonsters = new StructureSpawnOverride(StructureSpawnOverride.BoundingBoxType.STRUCTURE, WeightedRandomList.create());
        ctx.register(COURT_STRUCTURE, new GiantKingsCourtStructure(new Structure.StructureSettings(
                HolderSet.direct(biomes.getOrThrow(ForsakenIsle.COURT),
                        biomes.getOrThrow(ForsakenLand.SEA_OF_RUINS), biomes.getOrThrow(ForsakenLand.FORSAKEN_PLAINS),
                        biomes.getOrThrow(ForsakenLand.WITHERED_FOREST), biomes.getOrThrow(ForsakenLand.SHADOWED_HIGHLANDS),
                        biomes.getOrThrow(ForsakenLand.DEGENERATE_MIRE), biomes.getOrThrow(ForsakenLand.ASHEN_BARRENS),
                        biomes.getOrThrow(ForsakenLand.BLACKWATER_RIVER)),
                Map.of(MobCategory.MONSTER, noMonsters),
                GenerationStep.Decoration.SURFACE_STRUCTURES,
                TerrainAdjustment.NONE)));
    }

    public static void structureSets(BootstrapContext<StructureSet> ctx) {
        ctx.register(COURT_SET, new StructureSet(ctx.lookup(Registries.STRUCTURE).getOrThrow(COURT_STRUCTURE),
                new GiantKingsCourtPlacement()));
    }

    public static void addParameterPoints(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        Climate.Parameter any = Climate.Parameter.span(-2.0f, 2.0f);
        mapper.accept(Pair.of(Climate.parameters(Climate.Parameter.point(4.0f), Climate.Parameter.point(4.0f),
                any, any, any, any, 0f), ForsakenIsle.ISLE));
        mapper.accept(Pair.of(Climate.parameters(Climate.Parameter.point(4.0f), Climate.Parameter.point(-4.0f),
                any, any, any, any, 0f), ForsakenIsle.BERSERK_SEA));
        mapper.accept(Pair.of(Climate.parameters(Climate.Parameter.point(4.0f), Climate.Parameter.point(0.0f),
                any, any, any, any, 0f), ForsakenIsle.COURT));
    }

    public static RuleSource surfaceRules() {
        ConditionSource aboveWater = waterBlockCheck(-1, 0);
        ConditionSource shore = not(yBlockCheck(VerticalAnchor.absolute(65), 0));

        RuleSource isleTop = sequence(
                ifTrue(shore, sequence(ifTrue(surfaceAbove(0.5), block(Blocks.GRAVEL)), block(Blocks.COARSE_DIRT))),
                ifTrue(steep(), block(Blocks.TUFF)),
                ifTrue(surfaceAbove(1.2), block(Blocks.COARSE_DIRT)),
                ifTrue(not(surfaceAbove(-2.0)), block(Blocks.ROOTED_DIRT)),
                block(Blocks.GRASS_BLOCK));
        RuleSource isle = sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(aboveWater, isleTop), block(Blocks.GRAVEL))),
                ifTrue(UNDER_FLOOR, sequence(ifTrue(aboveWater, block(Blocks.DIRT)), block(Blocks.GRAVEL))));

        RuleSource rockTop = sequence(
                ifTrue(surfaceAbove(0.8), block(Blocks.BLACKSTONE)),
                ifTrue(not(surfaceAbove(-1.0)), block(Blocks.TUFF)),
                block(Blocks.DEEPSLATE));
        RuleSource seaFloor = sequence(
                ifTrue(surfaceAbove(1.2), block(Blocks.TUFF)),
                ifTrue(not(surfaceAbove(-1.5)), block(Blocks.CLAY)),
                block(Blocks.GRAVEL));
        RuleSource sea = sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(aboveWater, rockTop), seaFloor)),
                ifTrue(UNDER_FLOOR, sequence(ifTrue(aboveWater, block(Blocks.DEEPSLATE)), block(Blocks.GRAVEL))));

        RuleSource court = sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(surfaceAbove(0.4), block(Blocks.ANDESITE)), block(Blocks.STONE))),
                ifTrue(UNDER_FLOOR, block(Blocks.STONE)));

        return ifTrue(abovePreliminarySurface(), sequence(
                ifTrue(isBiome(ForsakenIsle.COURT), court),
                ifTrue(isBiome(ForsakenIsle.ISLE), isle),
                ifTrue(isBiome(ForsakenIsle.BERSERK_SEA), sea)));
    }

    private static ConditionSource surfaceAbove(double value) {
        return noiseCondition(Noises.SURFACE, value / 8.25, Double.MAX_VALUE);
    }

    private static RuleSource block(Block block) {
        return SurfaceRules.state(block.defaultBlockState());
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, name));
    }
}
