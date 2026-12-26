package de.jakob.lotm.block;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.block.entity.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import de.jakob.lotm.block.entity.SealingCaseBlockEntity;
import de.jakob.lotm.block.entity.ArtifactGateBlockEntity;
import de.jakob.lotm.block.entity.ArtifactBlockEntity;

import java.util.function.Supplier;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, LOTMCraft.MOD_ID);

    public static final Supplier<BlockEntityType<BrewingCauldronBlockEntity>> BREWING_BLOCK_BE =
            BLOCK_ENTITIES.register("brewing_block_be", () -> BlockEntityType.Builder.of(
                    BrewingCauldronBlockEntity::new, ModBlocks.BREWING_CAULDRON.get()).build(null));

    public static final Supplier<BlockEntityType<SefirahBlockEntity>> SEFIRAH_BLOCK_BE =
            BLOCK_ENTITIES.register("sefirah_block_be", () -> BlockEntityType.Builder.of(
                    SefirahBlockEntity::new, ModBlocks.SEFIRAH_BLOCK.get()).build(null));

    public static final Supplier<BlockEntityType<BreedingBlockEntity>> BREEDING_BLOCK_BE =
            BLOCK_ENTITIES.register("breeding_block_be", () -> BlockEntityType.Builder.of(
                    BreedingBlockEntity::new, ModBlocks.BREEDING_BLOCK.get()).build(null));

    public static final Supplier<BlockEntityType<RitualisticTableBlockEntity>> RITUALISTIC_TABLE_BE =
            BLOCK_ENTITIES.register("ritualistic_table_be", () -> BlockEntityType.Builder.of(
                    RitualisticTableBlockEntity::new, ModBlocks.RITUALISTIC_TABLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SealingCaseBlockEntity>> SEALING_CASE_BE =
            BLOCK_ENTITIES.register("sealing_case_be", () ->
                    BlockEntityType.Builder.of(SealingCaseBlockEntity::new, ModBlocks.SEALING_CASE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MausoleumAnchorBlockEntity>> MAUSOLEUM_ANCHOR_BE =
            BLOCK_ENTITIES.register("mausoleum_anchor_be", () ->
                    BlockEntityType.Builder.of(MausoleumAnchorBlockEntity::new, ModBlocks.MAUSOLEUM_ANCHOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArtifactGateBlockEntity>> ARTIFACT_GATE_BE =
            BLOCK_ENTITIES.register("artifact_gate_be", () ->
                    BlockEntityType.Builder.of(ArtifactGateBlockEntity::new, ModBlocks.ARTIFACT_GATE.get(),
                            ModBlocks.ARTIFACT_GATE_EVERNIGHT.get(), ModBlocks.ARTIFACT_GATE_STEAM.get(), ModBlocks.ARTIFACT_GATE_SUN.get(), ModBlocks.ARTIFACT_GATE_CLOCKWORK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArtifactBlockEntity>> ARTIFACT_BLOCK_BE =
            BLOCK_ENTITIES.register("artifact_block_be", () ->
                    BlockEntityType.Builder.of(ArtifactBlockEntity::new, ModBlocks.ARTIFACT_BLOCK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MysticalRingBlockEntity>> MYSTICAL_RING_BE =
            BLOCK_ENTITIES.register("mystical_ring_be", () ->
                    BlockEntityType.Builder.of(MysticalRingBlockEntity::new,
                            ModBlocks.MYSTICAL_RING.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RitualisticTablePartBlockEntity>> RITUALISTIC_TABLE_PART_BE =
            BLOCK_ENTITIES.register("ritualistic_table_part_be", () ->
                    BlockEntityType.Builder.of(RitualisticTablePartBlockEntity::new,
                            ModBlocks.RITUALISTIC_TABLE_PART.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}