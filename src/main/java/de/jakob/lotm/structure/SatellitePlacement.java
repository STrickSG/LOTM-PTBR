package de.jakob.lotm.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement.ExclusionZone;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement.FrequencyReductionMethod;
import org.jetbrains.annotations.NotNull;

public class SatellitePlacement extends RandomSpreadStructurePlacement {
   public static final MapCodec<SatellitePlacement> CODEC = RecordCodecBuilder.<SatellitePlacement>mapCodec(
         i -> placementCodec(i)
            .and(
               i.group(
                  SatellitePlacement.Grid.CODEC.fieldOf("parent").forGetter(p -> p.grid),
                  Codec.intRange(0, 64).fieldOf("min_distance").forGetter(p -> p.minDistance),
                  Codec.intRange(0, 64).fieldOf("max_distance").forGetter(p -> p.maxDistance)
               )
            )
            .apply(i, SatellitePlacement::new)
      )
      .validate(p -> p.minDistance <= p.maxDistance ? DataResult.success(p) : DataResult.error(() -> "satellite placement: min_distance > max_distance"));
   private final SatellitePlacement.Grid grid;
   private final int minDistance;
   private final int maxDistance;
   private final RandomSpreadStructurePlacement parent;

   public SatellitePlacement(
      Vec3i locateOffset,
      FrequencyReductionMethod method,
      float frequency,
      int salt,
      Optional<ExclusionZone> exclusionZone,
      SatellitePlacement.Grid grid,
      int minDistance,
      int maxDistance
   ) {
      super(locateOffset, method, frequency, salt, exclusionZone, grid.spacing(), grid.separation(), grid.spreadType());
      this.grid = grid;
      this.minDistance = minDistance;
      this.maxDistance = maxDistance;
      this.parent = new RandomSpreadStructurePlacement(
         Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, grid.salt(), Optional.empty(), grid.spacing(), grid.separation(), grid.spreadType()
      );
   }

   @NotNull
   public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
      int rx = Math.floorDiv(x, this.spacing());
      int rz = Math.floorDiv(z, this.spacing());
      ChunkPos p = this.parent.getPotentialStructureChunk(seed, rx * this.spacing(), rz * this.spacing());
      WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
      random.setLargeFeatureWithSalt(seed, rx, rz, this.salt());
      double angle = random.nextDouble() * Math.PI * 2.0;
      int distance = this.minDistance + random.nextInt(this.maxDistance - this.minDistance + 1);
      return new ChunkPos(p.x + (int)Math.round(Math.cos(angle) * distance), p.z + (int)Math.round(Math.sin(angle) * distance));
   }

   protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
      int reach = this.maxDistance + 1;

      for (int rx = Math.floorDiv(x - reach, this.spacing()); rx <= Math.floorDiv(x + reach, this.spacing()); rx++) {
         for (int rz = Math.floorDiv(z - reach, this.spacing()); rz <= Math.floorDiv(z + reach, this.spacing()); rz++) {
            ChunkPos s = this.getPotentialStructureChunk(state.getLevelSeed(), rx * this.spacing(), rz * this.spacing());
            if (s.x == x && s.z == z) {
               return true;
            }
         }
      }

      return false;
   }

   @NotNull
   public StructurePlacementType<?> type() {
      return (StructurePlacementType<?>)ModStructures.SATELLITE_PLACEMENT.get();
   }

   public record Grid(int spacing, int separation, RandomSpreadType spreadType, int salt) {
      public static final Codec<SatellitePlacement.Grid> CODEC = RecordCodecBuilder.<SatellitePlacement.Grid>create(
            i -> i.group(
                  Codec.intRange(1, 4096).fieldOf("spacing").forGetter(SatellitePlacement.Grid::spacing),
                  Codec.intRange(0, 4096).fieldOf("separation").forGetter(SatellitePlacement.Grid::separation),
                  RandomSpreadType.CODEC.optionalFieldOf("spread_type", RandomSpreadType.LINEAR).forGetter(SatellitePlacement.Grid::spreadType),
                  Codec.INT.fieldOf("salt").forGetter(SatellitePlacement.Grid::salt)
               )
               .apply(i, SatellitePlacement.Grid::new)
         )
         .validate(
            g -> g.separation() < g.spacing() ? DataResult.success(g) : DataResult.error(() -> "satellite parent: separation must be smaller than spacing")
         );
   }
}
