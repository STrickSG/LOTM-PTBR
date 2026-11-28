package de.jakob.lotm.beyonders.abilities.sun.holy_water;

import de.jakob.lotm.LOTMCraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModHolyWater {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, LOTMCraft.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(BuiltInRegistries.FLUID, LOTMCraft.MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LOTMCraft.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LOTMCraft.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> TYPE = FLUID_TYPES.register("holy_water", () -> new FluidType(
            FluidType.Properties.create().descriptionId("block.lotmcraft.holy_water").canSwim(true).canDrown(true)
                    .canExtinguish(true).canHydrate(true).canConvertToSource(true).supportsBoating(true).lightLevel(6)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOURCE = FLUIDS.register("holy_water",
            () -> new BaseFlowingFluid.Source(ModHolyWater.PROPERTIES));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING = FLUIDS.register("flowing_holy_water",
            () -> new BaseFlowingFluid.Flowing(ModHolyWater.PROPERTIES));
    public static final DeferredBlock<LiquidBlock> BLOCK = BLOCKS.register("holy_water", () -> new LiquidBlock(SOURCE.get(),
            BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.GOLD).lightLevel(state -> 6)));
    public static final DeferredItem<Item> BUCKET = ITEMS.register("holy_water_bucket", () -> new BucketItem(SOURCE.get(),
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    private static final BaseFlowingFluid.Properties PROPERTIES = new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING)
            .block(BLOCK)
            .bucket(BUCKET)
            .slopeFindDistance(4)
            .levelDecreasePerBlock(1)
            .tickRate(5);

    public static void register(IEventBus eventBus) {
        FLUID_TYPES.register(eventBus);
        FLUIDS.register(eventBus);
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
