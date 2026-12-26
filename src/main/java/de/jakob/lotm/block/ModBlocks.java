package de.jakob.lotm.block;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.block.custom.*;
import de.jakob.lotm.block.custom.SpiritPortalBlock;
import de.jakob.lotm.item.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import de.jakob.lotm.block.custom.ClockworkGateBlock;

import java.util.function.Supplier;

public class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(LOTMCraft.MOD_ID);

    public static final DeferredBlock<Block> BREWING_CAULDRON = registerBlock("brewing_cauldron",
            () -> new BrewingCauldronBlock(BlockBehaviour.Properties.of()
                    .strength(2.0f)
                    .noOcclusion()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.hasProperty(BrewingCauldronBlock.BREWING)
                            && state.getValue(BrewingCauldronBlock.BREWING) ? 9 : 0)
            ));

    public static final DeferredBlock<Block> SEFIRAH_BLOCK = registerBlock("sefirah_block",
            () -> new SefirahBlock(BlockBehaviour.Properties.of()
                    .strength(-1)
                    .noOcclusion()
                    .sound(SoundType.POWDER_SNOW)
            ));

    public static final DeferredBlock<Block> BREEDING_BLOCK = registerBlock("breeding_block",
            () -> new BreedingBlock(BlockBehaviour.Properties.of()
                    .strength(-1)
                    .noOcclusion()
                    .sound(SoundType.POWDER_SNOW)
            ));

    public static final DeferredBlock<SpiritPortalBlock> SPIRIT_PORTAL = registerBlock("spirit_portal",
            () -> new SpiritPortalBlock(BlockBehaviour.Properties.of()
                    .noCollission().noOcclusion().noLootTable()
                    .strength(-1.0f, 3_600_000.0f)
                    .lightLevel(s -> 11)
                    .sound(SoundType.GLASS)
                    .pushReaction(PushReaction.BLOCK)
            ));



    public static final DeferredBlock<Block> RITUALISTIC_TABLE = registerBlock("ritualistic_table",
            () -> new RitualisticTableBlock(BlockBehaviour.Properties.of()
                    .strength(3.0f)
                    .noOcclusion()
                    .lightLevel(state -> 12)
                    .sound(SoundType.WOOD)
            ));

    public static final DeferredHolder<Block, RitualisticTablePartBlock> RITUALISTIC_TABLE_PART =
            BLOCKS.register("ritualistic_table_part", () ->
                    new RitualisticTablePartBlock(BlockBehaviour.Properties.of()
                            .noOcclusion()
                            .strength(3.0f)
                            .noLootTable()));

    public static final DeferredBlock<Block> VOID = registerBlock("void_block",
            () -> new VoidBlock(BlockBehaviour.Properties.of()
                    .noOcclusion()
                    .noCollission()
                    .isSuffocating((state, world, pos) -> false)
                    .isViewBlocking((state, world, pos) -> false)
                    .noLootTable()
                    .strength(-1.0f, 3600000.0F)
            ));

    public static final DeferredBlock<MysticalRingBlock> MYSTICAL_RING = BLOCKS.register("mystical_ring",
            () -> new MysticalRingBlock(BlockBehaviour.Properties.of()
                    .strength(0.1f)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .lightLevel(state -> 7)
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
            )
    );

    public static final DeferredBlock<Block> REALITY_PORTAL = registerBlock("reality_portal",
            () -> new RealityPortalBlock(BlockBehaviour.Properties.of()
                    .noLootTable()
                    .noOcclusion()
                    .noCollission()
                    .isSuffocating((state, world, pos) -> false)
                    .isViewBlocking((state, world, pos) -> false)
                    .strength(-1.0f, 3600000.0F)
            ));

    public static final DeferredBlock<Block> SOLID_VOID = registerBlock("solid_void_block",
            () -> new VoidBlock(BlockBehaviour.Properties.of()
                    .noLootTable()
                    .strength(-1.0f, 3600000.0F)
            ));
    public static final DeferredBlock<Block> BLOCK_OF_FILTH = BLOCKS.register("block_of_filth",
            () -> new FilthBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)   // unbreakable, blast-proof
                    .sound(SoundType.POWDER_SNOW)
                    .noLootTable()
                    .noOcclusion()
                    .dynamicShape()
                    .isRedstoneConductor((s, l, p) -> false)));

    public static final DeferredBlock<Block> BOUNTY_BOARD = registerBlock("bounty_board",
            () -> new BountyBoardBlock(BlockBehaviour.Properties.of()
                    .strength(-1.0f, 3600000f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
            ));

    public static final DeferredBlock<Block> SEALING_CASE = registerBlock("sealing_case",
            () -> new SealingCaseBlock(BlockBehaviour.Properties.of()
                    .strength(3.0f, 1200f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            ));

    public static final DeferredBlock<Block> MAUSOLEUM_ANCHOR = registerBlock("mausoleum_anchor",
            () -> new MausoleumAnchorBlock(BlockBehaviour.Properties.of()
                    .strength(50.0f, 1200f)
                    .sound(SoundType.STONE)
                    .noOcclusion()
            ));

    public static final DeferredBlock<Block> ARTIFACT_GATE = registerBlock("artifact_gate",
            () -> new ArtifactGateBlock(BlockBehaviour.Properties.of()
                    .strength(5.0f, 1200f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            ));

    public static final DeferredBlock<Block> ARTIFACT_GATE_EVERNIGHT = registerBlock("artifact_gate_evernight",
            () -> new ArtifactGateBlock(BlockBehaviour.Properties.of()
                    .strength(5.0f, 1200f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            ));

    public static final DeferredBlock<Block> ARTIFACT_GATE_STEAM = registerBlock("artifact_gate_steam",
            () -> new ArtifactGateBlock(BlockBehaviour.Properties.of()
                    .strength(5.0f, 1200f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            ));

    public static final DeferredBlock<Block> ARTIFACT_GATE_SUN = registerBlock("artifact_gate_sun",
            () -> new ArtifactGateBlock(BlockBehaviour.Properties.of()
                    .strength(5.0f, 1200f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            ));

    public static final DeferredBlock<Block> ARTIFACT_GATE_CLOCKWORK = registerBlock("artifact_gate_clockwork",
            () -> new ClockworkGateBlock(BlockBehaviour.Properties.of()
                    .strength(5.0f, 1200f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            ));

    public static final DeferredBlock<Block> ARTIFACT_BLOCK = BLOCKS.register("artifact_block",
            () -> new ArtifactBlock(BlockBehaviour.Properties.of()
                    .strength(3.0f, 1200f)
                    .noOcclusion()
                    .sound(SoundType.AMETHYST)
            ));
    public static final DeferredBlock<Block> NATURES_DOMAIN_WHEAT = BLOCKS.register("natures_domain_wheat",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(50.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .noLootTable()
                    .sound(SoundType.GRASS)
                    .pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<Block> NATURES_DOMAIN_MUSHROOM = BLOCKS.register("natures_domain_mushroom",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(50.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .noLootTable()
                    .sound(SoundType.WOOD)
                    .pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<Block> NATURES_DOMAIN_LEAVES = BLOCKS.register("natures_domain_leaves",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .strength(50.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .noLootTable()
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .sound(SoundType.AZALEA_LEAVES)
                    .pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<BlackFireBlock> BLACK_FIRE = BLOCKS.register("black_fire",
            () -> new BlackFireBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .replaceable()
                    .noCollission()
                    .instabreak()
                    .lightLevel(state -> 6)
                    .sound(SoundType.WOOL)
                    .noLootTable()
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<Block> MIRROR_DARKNESS = BLOCKS.register("mirror_darkness",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(30.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .noLootTable()
                    .sound(SoundType.GLASS)
                    .pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<Block> STARLIGHT = BLOCKS.register("starlight",
            () -> new de.jakob.lotm.block.custom.StarlightBlock(BlockBehaviour.Properties.of()
                    .strength(0.3f)
                    .noOcclusion()
                    .noLootTable()
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 12)
                    .isValidSpawn((s, l, p, e) -> false)
                    .isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p) -> false)));

    public static final DeferredBlock<Block> THRONE_GATE = BLOCKS.register("throne_gate",
            () -> new ThroneGateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .sound(SoundType.NETHERITE_BLOCK)
                    .isValidSpawn((s, l, p, e) -> false)
                    .isSuffocating((s, l, p) -> false)
                    .pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<Block> MYSTERIOUS_BARRIER = BLOCKS.register("mysterious_barrier",
            () -> new MysteriousBarrierBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .noOcclusion()
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 9)
                    .isValidSpawn((s, l, p, e) -> false)
                    .isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p) -> false)
                    .pushReaction(PushReaction.BLOCK)));

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Supplier<T> block) {
        DeferredBlock<T> toReturn = BLOCKS.register(name, block);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block) {
        ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }

}
