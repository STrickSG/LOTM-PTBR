package de.jakob.lotm.dimension.forsaken_land.chernobyl;

import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class ChernobylPiece extends TemplateStructurePiece {

    private final Rotation rotation;

    public ChernobylPiece(StructureTemplateManager manager, BlockPos origin, Rotation rotation) {
        super(ForsakenLandRegistries.CHERNOBYL_PIECE.get(), 0, manager, ChernobylLayout.TEMPLATE,
                ChernobylLayout.TEMPLATE.toString(), settings(rotation), origin);
        this.rotation = rotation;
    }

    public ChernobylPiece(StructureTemplateManager manager, CompoundTag tag) {
        super(ForsakenLandRegistries.CHERNOBYL_PIECE.get(), tag, manager,
                location -> settings(Rotation.valueOf(tag.getString("Rot"))));
        this.rotation = Rotation.valueOf(tag.getString("Rot"));
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings()
                .setRotation(rotation)
                .setMirror(Mirror.NONE)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                .addProcessor(ChernobylProcessor.INSTANCE);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", rotation.name());
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
    }
}
