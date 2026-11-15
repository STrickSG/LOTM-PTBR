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
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylPiece;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylProcessor;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylStructure;
import de.jakob.lotm.dimension.forsaken_land.isle.court.GiantKingsCourtPiece;
import de.jakob.lotm.dimension.forsaken_land.isle.court.GiantKingsCourtPlacement;
import de.jakob.lotm.dimension.forsaken_land.isle.court.GiantKingsCourtStructure;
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
    public static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, LOTMCraft.MOD_ID);
    public static final DeferredRegister<StructureProcessorType<?>> PROCESSORS =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, LOTMCraft.MOD_ID);

    public static final Supplier<StructureType<ChernobylStructure>> CHERNOBYL_TYPE =
            STRUCTURE_TYPES.register("chernobyl", () -> (StructureType<ChernobylStructure>) () -> ChernobylStructure.CODEC);

    public static final Supplier<StructurePieceType> CHERNOBYL_PIECE =
            PIECES.register("chernobyl", () -> (StructurePieceType.StructureTemplateType) ChernobylPiece::new);

    public static final Supplier<StructurePieceType> CHERNOBYL_RUIN =
            PIECES.register("chernobyl_ruin", () -> (StructurePieceType.ContextlessType) de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylRuinPiece::new);

    public static final Supplier<StructureProcessorType<ChernobylProcessor>> CHERNOBYL_PROCESSOR =
            PROCESSORS.register("chernobyl", () -> () -> ChernobylProcessor.CODEC);

    public static final Supplier<StructureType<GiantKingsCourtStructure>> GIANT_KINGS_COURT_TYPE =
            STRUCTURE_TYPES.register("giant_kings_court",
                    () -> (StructureType<GiantKingsCourtStructure>) () -> GiantKingsCourtStructure.CODEC);

    public static final Supplier<StructurePieceType> GIANT_KINGS_COURT_TILE =
            PIECES.register("giant_kings_court_tile",
                    () -> (StructurePieceType.StructureTemplateType) GiantKingsCourtPiece::new);

    public static final Supplier<StructurePlacementType<GiantKingsCourtPlacement>> GIANT_KINGS_COURT_PLACEMENT =
            PLACEMENTS.register("giant_kings_court",
                    () -> (StructurePlacementType<GiantKingsCourtPlacement>) () -> GiantKingsCourtPlacement.CODEC);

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
        PLACEMENTS.register(modBus);
        PROCESSORS.register(modBus);
    }
}
