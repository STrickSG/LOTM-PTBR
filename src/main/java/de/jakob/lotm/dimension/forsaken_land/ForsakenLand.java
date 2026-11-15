package de.jakob.lotm.dimension.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;

public final class ForsakenLand {

    private ForsakenLand() {}

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "forsaken_land");

    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, ID);
    public static final ResourceKey<LevelStem> LEVEL_STEM = ResourceKey.create(Registries.LEVEL_STEM, ID);
    public static final ResourceKey<DimensionType> DIMENSION_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, ID);
    public static final ResourceKey<NoiseGeneratorSettings> NOISE_SETTINGS = ResourceKey.create(Registries.NOISE_SETTINGS, ID);

    public static final ResourceKey<Biome> FORSAKEN_PLAINS    = biome("forsaken_plains");
    public static final ResourceKey<Biome> WITHERED_FOREST    = biome("withered_forest");
    public static final ResourceKey<Biome> SHADOWED_HIGHLANDS = biome("shadowed_highlands");
    public static final ResourceKey<Biome> DEGENERATE_MIRE    = biome("degenerate_mire");
    public static final ResourceKey<Biome> ASHEN_BARRENS      = biome("ashen_barrens");
    public static final ResourceKey<Biome> BLACKWATER_RIVER   = biome("blackwater_river");
    public static final ResourceKey<Biome> SEA_OF_RUINS       = biome("sea_of_ruins");

    public static final ResourceKey<Structure> RUINS = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "forsaken_ruins"));
    public static final ResourceKey<StructureSet> RUINS_SET = ResourceKey.create(Registries.STRUCTURE_SET,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "forsaken_ruins"));

    public static final ResourceKey<Structure> CITY_OF_SILVER = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "city_of_silver"));
    public static final ResourceKey<StructureSet> CITY_OF_SILVER_SET = ResourceKey.create(Registries.STRUCTURE_SET,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "city_of_silver"));

    public static final ResourceKey<Structure> CHERNOBYL = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "chernobyl"));
    public static final ResourceKey<StructureSet> CHERNOBYL_SET = ResourceKey.create(Registries.STRUCTURE_SET,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "chernobyl"));

    public static final TagKey<Item> LIGHT_SOURCES = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "forsaken_land_light_sources"));

    public static final long FIXED_TIME = 18000L;

    public static final int FOG_BARRIER_X = 8000;

    public static final int FOG_BARRIER_FADE = 192;

    public static boolean isIn(Level level) {
        return level != null && level.dimension().equals(DIMENSION);
    }

    public static float dayFactor(long dayTime) {
        float t = (dayTime % 24000L) / 24000f;
        float sunHeight = Mth.sin(t * Mth.TWO_PI);
        float x = Mth.clamp((sunHeight + 0.2f) / 0.5f, 0f, 1f);
        return x * x * (3f - 2f * x);
    }

    public static float barrierFactor(double x) {
        float f = (float) ((x - (FOG_BARRIER_X - FOG_BARRIER_FADE)) / FOG_BARRIER_FADE);
        f = Mth.clamp(f, 0f, 1f);
        return f * f * (3f - 2f * f);
    }

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, name));
    }
}
