package de.jakob.lotm.dimension.forsaken_land.isle.court;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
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

public class GiantKingsCourtPiece extends TemplateStructurePiece {

    private final Rotation rotation;

    public GiantKingsCourtPiece(StructureTemplateManager manager, int tileX, int tileZ, BlockPos pos, Rotation rotation) {
        super(ForsakenLandRegistries.GIANT_KINGS_COURT_TILE.get(), 0, manager, location(tileX, tileZ),
                location(tileX, tileZ).toString(), settings(rotation), pos);
        this.rotation = rotation;
    }

    public GiantKingsCourtPiece(StructureTemplateManager manager, CompoundTag tag) {
        super(ForsakenLandRegistries.GIANT_KINGS_COURT_TILE.get(), tag, manager,
                location -> settings(Rotation.valueOf(tag.getString("Rot"))));
        this.rotation = Rotation.valueOf(tag.getString("Rot"));
    }

    public static ResourceLocation location(int tileX, int tileZ) {
        return ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "giant_kings_court/tile_" + tileX + "_" + tileZ);
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings()
                .setRotation(rotation)
                .setMirror(Mirror.NONE)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                .setKnownShape(true);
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
