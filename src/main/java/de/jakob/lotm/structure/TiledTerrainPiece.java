package de.jakob.lotm.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;
import org.jetbrains.annotations.NotNull;

public class TiledTerrainPiece extends StructurePiece implements PieceBeardifierModifier {
   private final TerrainAdjustment adjustment;
   private final int groundLevelDelta;

   public TiledTerrainPiece(BoundingBox box, TerrainAdjustment adjustment, int groundLevelDelta) {
      super((StructurePieceType)ModStructures.TILED_TERRAIN_PIECE.get(), 0, box);
      this.adjustment = adjustment;
      this.groundLevelDelta = groundLevelDelta;
   }

   public TiledTerrainPiece(CompoundTag tag) {
      super((StructurePieceType)ModStructures.TILED_TERRAIN_PIECE.get(), tag);

      TerrainAdjustment adj;
      try {
         adj = TerrainAdjustment.valueOf(tag.getString("Adjustment"));
      } catch (IllegalArgumentException var4) {
         adj = TerrainAdjustment.NONE;
      }

      this.adjustment = adj;
      this.groundLevelDelta = tag.getInt("GroundDelta");
   }

   protected void addAdditionalSaveData(@NotNull StructurePieceSerializationContext context, @NotNull CompoundTag tag) {
      tag.putString("Adjustment", this.adjustment.name());
      tag.putInt("GroundDelta", this.groundLevelDelta);
   }

   public void postProcess(
      @NotNull WorldGenLevel level,
      @NotNull StructureManager structureManager,
      @NotNull ChunkGenerator generator,
      @NotNull RandomSource random,
      @NotNull BoundingBox box,
      @NotNull ChunkPos chunkPos,
      @NotNull BlockPos pos
   ) {
   }

   public BoundingBox getBeardifierBox() {
      return this.getBoundingBox();
   }

   public TerrainAdjustment getTerrainAdjustment() {
      return this.adjustment;
   }

   public int getGroundLevelDelta() {
      return this.groundLevelDelta;
   }
}
