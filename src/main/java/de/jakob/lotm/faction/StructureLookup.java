package de.jakob.lotm.faction;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

public final class StructureLookup {
   private StructureLookup() {
   }

   @Nullable
   public static Entry<Structure, StructureStart> startAt(ServerLevel level, BlockPos pos, Predicate<Structure> filter) {
      ChunkAccess here = loadedChunk(level, pos.getX() >> 4, pos.getZ() >> 4);
      if (here == null) {
         return null;
      } else {
         for (Entry<Structure, LongSet> ref : here.getAllReferences().entrySet()) {
            Structure structure = ref.getKey();
            if (filter.test(structure)) {
               LongIterator it = ref.getValue().iterator();

               while (it.hasNext()) {
                  ChunkPos startPos = new ChunkPos(it.nextLong());
                  ChunkAccess startChunk = loadedChunk(level, startPos.x, startPos.z);
                  if (startChunk != null) {
                     StructureStart start = startChunk.getStartForStructure(structure);
                     if (start != null && start.isValid() && hasPieceAt(start, pos)) {
                        return Map.entry(structure, start);
                     }
                  }
               }
            }
         }

         return null;
      }
   }

   private static boolean hasPieceAt(StructureStart start, BlockPos pos) {
      if (!start.getBoundingBox().isInside(pos)) {
         return false;
      } else {
         for (StructurePiece piece : start.getPieces()) {
            if (piece.getBoundingBox().isInside(pos)) {
               return true;
            }
         }

         return false;
      }
   }

   @Nullable
   public static ChunkAccess loadedChunk(ServerLevel level, int chunkX, int chunkZ) {
      return level.getChunkSource().getChunkNow(chunkX, chunkZ);
   }

   public static boolean isLoaded(ServerLevel level, BlockPos pos) {
      return loadedChunk(level, pos.getX() >> 4, pos.getZ() >> 4) != null;
   }
}
