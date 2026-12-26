package de.jakob.lotm.structure;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModStructures {

    //tutorial for structure placement: https://github.com/TelepathicGrunt/StructureTutorialMod/blob/1.21-Neoforge-Jigsaw/src/main/java/com/telepathicgrunt/structure_tutorial/STStructures.java

    public static final DeferredRegister<StructureType<?>> DEFERRED_REGISTRY_STRUCTURE = DeferredRegister.create(Registries.STRUCTURE_TYPE, LOTMCraft.MOD_ID);


    public static final DeferredHolder<StructureType<?>, StructureType<SimpleStructures>> SIMPLE_STRUCTURES = DEFERRED_REGISTRY_STRUCTURE.register("simple_structures", () -> explicitStructureTypeTyping(SimpleStructures.CODEC));
    public static final DeferredHolder<StructureType<?>, StructureType<CityStructure>> CITY_STRUCTURE =
            DEFERRED_REGISTRY_STRUCTURE.register("city_structure", () -> () -> CityStructure.CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<PairedStructure>> PAIRED_STRUCTURE =
            DEFERRED_REGISTRY_STRUCTURE.register("paired_structure", () -> () -> PairedStructure.CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<TiledTemplateStructure>> TILED_TEMPLATE =
            DEFERRED_REGISTRY_STRUCTURE.register("tiled_template", () -> () -> TiledTemplateStructure.CODEC);

    public static final DeferredRegister<StructurePieceType> DEFERRED_REGISTRY_PIECE = DeferredRegister.create(Registries.STRUCTURE_PIECE, LOTMCraft.MOD_ID);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> TILED_TEMPLATE_PIECE =
            DEFERRED_REGISTRY_PIECE.register("tiled_template", () -> (StructurePieceType.StructureTemplateType) TiledTemplatePiece::new);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> TILED_TERRAIN_PIECE =
            DEFERRED_REGISTRY_PIECE.register("tiled_terrain", () -> (StructurePieceType.ContextlessType) TiledTerrainPiece::new);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> TILED_PLATFORM_PIECE =
            DEFERRED_REGISTRY_PIECE.register("tiled_platform", () -> (StructurePieceType.ContextlessType) TiledPlatformPiece::new);

    public static final DeferredRegister<StructurePlacementType<?>> DEFERRED_REGISTRY_PLACEMENT = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, LOTMCraft.MOD_ID);

    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<SatellitePlacement>> SATELLITE_PLACEMENT =
            DEFERRED_REGISTRY_PLACEMENT.register("satellite", () -> () -> SatellitePlacement.CODEC);

    public static final DeferredRegister<StructureProcessorType<?>> DEFERRED_REGISTRY_PROCESSOR = DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, LOTMCraft.MOD_ID);

    public static final DeferredHolder<StructureProcessorType<?>, StructureProcessorType<FloodAirProcessor>> FLOOD_AIR_PROCESSOR =
            DEFERRED_REGISTRY_PROCESSOR.register("flood_air", () -> () -> FloodAirProcessor.CODEC);

    /**
     * Originally, I had a double lambda ()->()-> for the RegistryObject line above, but it turns out that
     * some IDEs cannot resolve the typing correctly. This method explicitly states what the return type
     * is so that the IDE can put it into the DeferredRegistry properly.
     */
    private static <T extends Structure> StructureType<T> explicitStructureTypeTyping(MapCodec<T> structureCodec) {
        return () -> structureCodec;
    }

    public static void register(IEventBus eventBus) {
        DEFERRED_REGISTRY_STRUCTURE.register(eventBus);
        DEFERRED_REGISTRY_PROCESSOR.register(eventBus);
        DEFERRED_REGISTRY_PIECE.register(eventBus);
        DEFERRED_REGISTRY_PLACEMENT.register(eventBus);
    }

}
