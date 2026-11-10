package de.jakob.lotm.dimension.forsaken_land;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.worldgen.CityOfSilverFoundationPiece;
import de.jakob.lotm.dimension.forsaken_land.worldgen.CityOfSilverStructure;
import de.jakob.lotm.dimension.forsaken_land.worldgen.CityOfSilverTilePiece;
import de.jakob.lotm.dimension.forsaken_land.worldgen.DeadTreeConfiguration;
import de.jakob.lotm.dimension.forsaken_land.worldgen.DeadTreeFeature;
import de.jakob.lotm.dimension.forsaken_land.worldgen.ForsakenRuinsPiece;
import de.jakob.lotm.dimension.forsaken_land.worldgen.ForsakenRuinsStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ForsakenLandRegistries {

    private ForsakenLandRegistries() {}

    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, LOTMCraft.MOD_ID);
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, LOTMCraft.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, LOTMCraft.MOD_ID);

    public static final Supplier<Feature<DeadTreeConfiguration>> DEAD_TREE =
            FEATURES.register("forsaken_dead_tree", () -> new DeadTreeFeature(DeadTreeConfiguration.CODEC));

    public static final Supplier<StructureType<ForsakenRuinsStructure>> RUINS_TYPE =
            STRUCTURE_TYPES.register("forsaken_ruins",
                    () -> (StructureType<ForsakenRuinsStructure>) () -> ForsakenRuinsStructure.CODEC);

    public static final Supplier<StructurePieceType> RUINS_PIECE =
            PIECES.register("forsaken_ruins",
                    () -> (StructurePieceType.ContextlessType) ForsakenRuinsPiece::new);

    public static final Supplier<StructureType<CityOfSilverStructure>> CITY_OF_SILVER_TYPE =
            STRUCTURE_TYPES.register("city_of_silver",
                    () -> (StructureType<CityOfSilverStructure>) () -> CityOfSilverStructure.CODEC);

    public static final Supplier<StructurePieceType> CITY_OF_SILVER_FOUNDATION =
            PIECES.register("city_of_silver_foundation",
                    () -> (StructurePieceType.ContextlessType) CityOfSilverFoundationPiece::new);

    public static final Supplier<StructurePieceType> CITY_OF_SILVER_TILE =
            PIECES.register("city_of_silver_tile",
                    () -> (StructurePieceType.StructureTemplateType) CityOfSilverTilePiece::new);

    public static void register(IEventBus modBus) {
        FEATURES.register(modBus);
        STRUCTURE_TYPES.register(modBus);
        PIECES.register(modBus);
    }
}
