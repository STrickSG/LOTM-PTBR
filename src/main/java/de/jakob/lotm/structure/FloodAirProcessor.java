package de.jakob.lotm.structure;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

/**
 * Splits a sunken structure at sea level: below it, template air becomes water and waterloggable
 * blocks are waterlogged; at and above it, template water becomes air and nothing is waterlogged.
 * Purely positional (never reads the world), so it is safe for templates wider than the chunk
 * region available during generation. Pair it with liquid_settings "ignore_waterlogging" so the
 * template system leaves the waterlogged states it sets alone.
 */
public class FloodAirProcessor extends StructureProcessor {

    public static final FloodAirProcessor INSTANCE = new FloodAirProcessor();
    public static final MapCodec<FloodAirProcessor> CODEC = MapCodec.unit(INSTANCE);

    @SuppressWarnings("deprecation")
    @Nullable
    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
                                                             StructureTemplate.StructureBlockInfo blockInfo,
                                                             StructureTemplate.StructureBlockInfo relativeBlockInfo,
                                                             StructurePlaceSettings settings) {
        BlockPos at = relativeBlockInfo.pos();
        BlockState state = relativeBlockInfo.state();
        boolean submerged = at.getY() < level.getSeaLevel();

        if (state.is(Blocks.AIR)) {
            return submerged ? with(relativeBlockInfo, Blocks.WATER.defaultBlockState()) : relativeBlockInfo;
        }
        if (state.is(Blocks.WATER)) {
            return submerged ? relativeBlockInfo : with(relativeBlockInfo, Blocks.AIR.defaultBlockState());
        }
        if (state.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.getValue(BlockStateProperties.WATERLOGGED) != submerged) {
            return with(relativeBlockInfo, state.setValue(BlockStateProperties.WATERLOGGED, submerged));
        }
        return relativeBlockInfo;
    }

    private static StructureTemplate.StructureBlockInfo with(StructureTemplate.StructureBlockInfo info, BlockState state) {
        return new StructureTemplate.StructureBlockInfo(info.pos(), state, state.hasBlockEntity() ? info.nbt() : null);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return ModStructures.FLOOD_AIR_PROCESSOR.get();
    }
}
