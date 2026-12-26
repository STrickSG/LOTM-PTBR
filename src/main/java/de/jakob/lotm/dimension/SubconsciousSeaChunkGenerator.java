package de.jakob.lotm.dimension;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.GenerationStep.Carving;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.blending.Blender;

public class SubconsciousSeaChunkGenerator extends ChunkGenerator {
   public static final MapCodec<SubconsciousSeaChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource))
         .apply(instance, SubconsciousSeaChunkGenerator::new)
   );
   public static final int FLOOR = 40;
   public static final int SURFACE = 62;

   public SubconsciousSeaChunkGenerator(BiomeSource biomeSource) {
      super(biomeSource);
   }

   protected MapCodec<? extends ChunkGenerator> codec() {
      return CODEC;
   }

   private static BlockState state(int y) {
      if (y > 62) {
         return Blocks.AIR.defaultBlockState();
      } else if (y > 40) {
         return Blocks.WATER.defaultBlockState();
      } else {
         return y > 36 ? Blocks.DARK_PRISMARINE.defaultBlockState() : Blocks.AIR.defaultBlockState();
      }
   }

   public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
      MutableBlockPos pos = new MutableBlockPos();
      int x0 = chunk.getPos().getMinBlockX();
      int z0 = chunk.getPos().getMinBlockZ();

      for (int x = 0; x < 16; x++) {
         for (int z = 0; z < 16; z++) {
            for (int y = 37; y <= 62; y++) {
               chunk.setBlockState(pos.set(x0 + x, y, z0 + z), state(y), false);
            }
         }
      }

      return CompletableFuture.completedFuture(chunk);
   }

   public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState, ChunkAccess chunk) {
   }

   public int getBaseHeight(int x, int z, Types heightmapType, LevelHeightAccessor level, RandomState randomState) {
      return 63;
   }

   public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
      int minY = level.getMinBuildHeight();
      int maxY = level.getMaxBuildHeight();
      BlockState[] states = new BlockState[maxY - minY];

      for (int y = minY; y < maxY; y++) {
         states[y - minY] = state(y);
      }

      return new NoiseColumn(minY, states);
   }

   public void applyCarvers(
      WorldGenRegion level,
      long seed,
      RandomState randomState,
      BiomeManager biomeManager,
      StructureManager structureManager,
      ChunkAccess chunk,
      Carving carving
   ) {
   }

   public void spawnOriginalMobs(WorldGenRegion region) {
   }

   public int getMinY() {
      return -64;
   }

   public int getGenDepth() {
      return 384;
   }

   public int getSeaLevel() {
      return 63;
   }

   public void addDebugScreenInfo(List<String> list, RandomState randomState, BlockPos blockPos) {
      list.add(de.jakob.lotm.util.LotmText.t("ability.lotmcraft.water_authority.subconscious_sea", "Sea of Collective Subconscious"));
   }
}
