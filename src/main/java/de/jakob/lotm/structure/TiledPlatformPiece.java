package de.jakob.lotm.structure;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import org.jetbrains.annotations.NotNull;

public class TiledPlatformPiece extends StructurePiece {
   private final double centerX;
   private final double centerZ;
   private final double radiusX;
   private final double radiusZ;
   private final int topY;
   private final int depth;
   private final List<BlockState> top;
   private final List<BlockState> fill;

   public TiledPlatformPiece(double centerX, double centerZ, double radiusX, double radiusZ, int topY, int depth, List<BlockState> top, List<BlockState> fill) {
      super(
         (StructurePieceType)ModStructures.TILED_PLATFORM_PIECE.get(),
         0,
         new BoundingBox(
            Mth.floor(centerX - radiusX), topY - depth, Mth.floor(centerZ - radiusZ), Mth.ceil(centerX + radiusX), topY, Mth.ceil(centerZ + radiusZ)
         )
      );
      this.centerX = centerX;
      this.centerZ = centerZ;
      this.radiusX = radiusX;
      this.radiusZ = radiusZ;
      this.topY = topY;
      this.depth = depth;
      this.top = top;
      this.fill = fill;
   }

   public TiledPlatformPiece(CompoundTag tag) {
      super((StructurePieceType)ModStructures.TILED_PLATFORM_PIECE.get(), tag);
      this.centerX = tag.getDouble("CX");
      this.centerZ = tag.getDouble("CZ");
      this.radiusX = tag.getDouble("RX");
      this.radiusZ = tag.getDouble("RZ");
      this.topY = tag.getInt("TopY");
      this.depth = tag.getInt("Depth");
      this.top = readStates(tag.getList("Top", 10));
      this.fill = readStates(tag.getList("Fill", 10));
   }

   private static List<BlockState> readStates(ListTag list) {
      List<BlockState> out = new ArrayList<>(list.size());

      for (int i = 0; i < list.size(); i++) {
         out.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), list.getCompound(i)));
      }

      return out;
   }

   private static ListTag writeStates(List<BlockState> states) {
      ListTag list = new ListTag();

      for (BlockState s : states) {
         list.add(NbtUtils.writeBlockState(s));
      }

      return list;
   }

   protected void addAdditionalSaveData(@NotNull StructurePieceSerializationContext context, @NotNull CompoundTag tag) {
      tag.putDouble("CX", this.centerX);
      tag.putDouble("CZ", this.centerZ);
      tag.putDouble("RX", this.radiusX);
      tag.putDouble("RZ", this.radiusZ);
      tag.putInt("TopY", this.topY);
      tag.putInt("Depth", this.depth);
      tag.put("Top", writeStates(this.top));
      tag.put("Fill", writeStates(this.fill));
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
      if (!this.top.isEmpty() && !this.fill.isEmpty()) {
         MutableBlockPos p = new MutableBlockPos();

         for (int x = Math.max(box.minX(), this.boundingBox.minX()); x <= Math.min(box.maxX(), this.boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), this.boundingBox.minZ()); z <= Math.min(box.maxZ(), this.boundingBox.maxZ()); z++) {
               double nx = (x + 0.5 - this.centerX) / this.radiusX;
               double nz = (z + 0.5 - this.centerZ) / this.radiusZ;
               double rim = 1.0 - 0.06 * unit(hash(x, z, 1));
               double r2 = (nx * nx + nz * nz) / (rim * rim);
               if (!(r2 > 1.0)) {
                  int down = (int)Math.round(this.depth * Math.sqrt(1.0 - r2) * (0.85 + 0.15 * unit(hash(x >> 2, z >> 2, 2))));

                  for (int dy = 0; dy <= down; dy++) {
                     int y = this.topY - dy;
                     if (y >= box.minY() && y <= box.maxY()) {
                        List<BlockState> from = dy == 0 ? this.top : this.fill;
                        p.set(x, y, z);
                        level.setBlock(p, from.get(Math.floorMod(hash(x, z, y), from.size())), 2);
                     }
                  }
               }
            }
         }
      }
   }

   private static int hash(int x, int z, int salt) {
      int h = x * 522133279 ^ z * 1540483477 ^ salt * 668265261;
      h ^= h >>> 15;
      h *= 739982445;
      h ^= h >>> 12;
      return h & 2147483647;
   }

   private static double unit(int h) {
      return (h & 65535) / 65535.0;
   }
}
