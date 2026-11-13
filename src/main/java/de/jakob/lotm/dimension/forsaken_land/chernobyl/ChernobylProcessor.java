package de.jakob.lotm.dimension.forsaken_land.chernobyl;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

public class ChernobylProcessor extends StructureProcessor {

    public static final ChernobylProcessor INSTANCE = new ChernobylProcessor();
    public static final MapCodec<ChernobylProcessor> CODEC = MapCodec.unit(INSTANCE);

    @Nullable
    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
                                                             StructureTemplate.StructureBlockInfo blockInfo,
                                                             StructureTemplate.StructureBlockInfo relativeBlockInfo,
                                                             StructurePlaceSettings settings) {
        if (!relativeBlockInfo.state().isAir()) return relativeBlockInfo;
        ChernobylLayout layout = ChernobylLayout.get();
        if (layout == null) return null;
        BlockPos local = blockInfo.pos();
        int x = local.getX(), z = local.getZ();
        if (!layout.inFootprint(x, z) || local.getY() > layout.ceiling(x, z)) return null;
        if (layout.cutting(x + 0.5, z + 0.5) < Float.MAX_VALUE) return null;
        return relativeBlockInfo;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return ForsakenLandRegistries.CHERNOBYL_PROCESSOR.get();
    }
}
