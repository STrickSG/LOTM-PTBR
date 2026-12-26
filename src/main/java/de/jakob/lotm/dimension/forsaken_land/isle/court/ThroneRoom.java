package de.jakob.lotm.dimension.forsaken_land.isle.court;

import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.block.custom.ThroneGateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class ThroneRoom {
   private static final int SEAT_X = 13;
   private static final int SEAT_Y = 105;
   private static final int FLOOR = 99;
   private static final int CEILING = 152;
   private static final int GATE_X = 44;
   private static final int GATE_MIN_Z = 74;
   private static final int GATE_MAX_Z = 85;
   private static final int GATE_TOP = 120;
   static final int GATE_HALF = 6;
   private static final int ARCH_X = 6;
   private static final int ARCH_MIN_Z = 76;
   private static final int ARCH_MAX_Z = 83;
   private static final int ARCH_BOTTOM = 103;
   private static final int ARCH_TOP = 116;
   private static final int[][] SLITS = new int[][]{{8, 64}, {8, 95}, {42, 64}, {42, 95}};
   private static final int SLIT_BOTTOM = 101;
   private static final int SLIT_TOP = 127;
   private static final int FLAGS = 18;

   private ThroneRoom() {
   }

   static BlockPos at(CourtFrame frame, int cx, int y, int cz) {
      return new BlockPos(frame.worldX(cx, cz), y, frame.worldZ(cx, cz));
   }

   static Vec3 seat(CourtFrame frame) {
      Vec3 a = Vec3.atBottomCenterOf(at(frame, 13, 105, 79));
      Vec3 b = Vec3.atBottomCenterOf(at(frame, 13, 105, 80));
      return a.add(b).scale(0.5);
   }

   static Vec3 dais(CourtFrame frame) {
      return Vec3.atBottomCenterOf(at(frame, 16, 103, 80));
   }

   static Vec3 hall(CourtFrame frame) {
      return Vec3.atBottomCenterOf(at(frame, 26, 99, 80));
   }

   static boolean contains(CourtFrame frame, Entity entity) {
      return contains(frame, entity.getX(), entity.getY(), entity.getZ());
   }

   static boolean contains(CourtFrame frame, double x, double y, double z) {
      if (!(y < 98.0) && !(y >= 152.0)) {
         int bx = (int)Math.floor(x);
         int bz = (int)Math.floor(z);
         int cx = frame.courtX(bx, bz);
         int cz = frame.courtZ(bx, bz);
         return cx >= 7 && cx <= 43 && cz >= 65 && cz <= 94 || cx >= 9 && cx <= 41 && cz >= 42 && cz <= 117;
      } else {
         return false;
      }
   }

   static boolean pastGate(CourtFrame frame, Entity entity) {
      return contains(frame, entity) && frame.courtX(entity.getBlockX(), entity.getBlockZ()) <= 40;
   }

   static boolean atArch(CourtFrame frame, Entity entity) {
      int cx = frame.courtX(entity.getBlockX(), entity.getBlockZ());
      int cz = frame.courtZ(entity.getBlockX(), entity.getBlockZ());
      return cx == 7 && cz >= 76 && cz <= 83 && entity.getY() >= 102.5 && entity.getY() < 116.0;
   }

   static boolean loaded(ServerLevel level, CourtFrame frame) {
      for (int cx = 0; cx <= 48; cx += 8) {
         for (int cz = 40; cz <= 120; cz += 8) {
            int x = frame.worldX(cx, cz) >> 4;
            int z = frame.worldZ(cx, cz) >> 4;
            if (!level.hasChunk(x, z) || !level.areEntitiesLoaded(ChunkPos.asLong(x, z))) {
               return false;
            }
         }
      }

      return true;
   }

   static void raiseBarrier(ServerLevel level, CourtFrame frame) {
      BlockState barrier = ((Block)ModBlocks.MYSTERIOUS_BARRIER.get()).defaultBlockState();

      for (int cz = 76; cz <= 83; cz++) {
         for (int y = 103; y <= 116; y++) {
            fill(level, at(frame, 6, y, cz), barrier);
         }
      }
   }

   static boolean breakBarrier(ServerLevel level, CourtFrame frame) {
      boolean any = false;

      for (int cz = 76; cz <= 83; cz++) {
         for (int y = 103; y <= 116; y++) {
            any |= clear(level, at(frame, 6, y, cz));
         }
      }

      if (any) {
         BlockPos middle = at(frame, 6, 107, 80);
         level.playSound(null, middle, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
         level.playSound(null, middle, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 3.0F, 0.6F);
      }

      return any;
   }

   static void closeGate(ServerLevel level, CourtFrame frame, int columns) {
      BlockState gate = ((Block)ModBlocks.THRONE_GATE.get()).defaultBlockState();

      for (int i = 0; i < Math.min(columns, 6); i++) {
         for (int y = 99; y <= 120; y++) {
            BlockState state = (BlockState)gate.setValue(ThroneGateBlock.PART, part(i, y));
            fill(level, at(frame, 44, y, 74 + i), state);
            fill(level, at(frame, 44, y, 85 - i), state);
         }
      }

      BlockState barrier = ((Block)ModBlocks.MYSTERIOUS_BARRIER.get()).defaultBlockState();

      for (int[] slit : SLITS) {
         for (int y = 101; y <= 127; y++) {
            fill(level, at(frame, slit[0], y, slit[1]), barrier);
         }
      }
   }

   static boolean openGate(ServerLevel level, CourtFrame frame) {
      boolean any = false;

      for (int cz = 74; cz <= 85; cz++) {
         for (int y = 99; y <= 120; y++) {
            any |= clear(level, at(frame, 44, y, cz));
         }
      }

      for (int[] slit : SLITS) {
         for (int y = 101; y <= 127; y++) {
            any |= clear(level, at(frame, slit[0], y, slit[1]));
         }
      }

      if (any) {
         level.playSound(null, gateMiddle(frame), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 3.0F, 0.5F);
      }

      return any;
   }

   static BlockPos gateMiddle(CourtFrame frame) {
      return at(frame, 44, 102, 80);
   }

   private static ThroneGateBlock.Part part(int column, int y) {
      if (column != 0 && column != 5 && y != 99 && y != 120) {
         return y % 4 == 0 && column % 2 == 1 ? ThroneGateBlock.Part.STUD : ThroneGateBlock.Part.PANEL;
      } else {
         return ThroneGateBlock.Part.FRAME;
      }
   }

   private static void fill(ServerLevel level, BlockPos pos, BlockState state) {
      BlockState there = level.getBlockState(pos);
      if (there != state && there.canBeReplaced()) {
         level.setBlock(pos, state, 18);
      }
   }

   private static boolean clear(ServerLevel level, BlockPos pos) {
      BlockState there = level.getBlockState(pos);
      boolean barrier = there.is((Block)ModBlocks.MYSTERIOUS_BARRIER.get());
      if (!barrier && !there.is((Block)ModBlocks.THRONE_GATE.get())) {
         return false;
      } else {
         level.removeBlock(pos, false);
         if (barrier && level.random.nextInt(3) == 0) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.15);
         }

         return true;
      }
   }
}
