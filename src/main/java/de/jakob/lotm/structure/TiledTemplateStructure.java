package de.jakob.lotm.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.chernobyl.ChernobylSites;
import de.jakob.lotm.dimension.forsaken_land.isle.court.CourtFrame;
import de.jakob.lotm.dimension.forsaken_land.isle.court.ForsakenCourt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLongArray;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationStub;
import net.minecraft.world.level.levelgen.structure.Structure.StructureSettings;
import net.minecraft.world.level.levelgen.structure.StructureSet.StructureSelectionEntry;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.NotNull;

public class TiledTemplateStructure extends Structure {
   public static final int TILE = 48;
   private static final int MAX_SAMPLES = 8;
   private static final String[] REASONS = new String[]{"biome", "no plains parent", "terrain", "height", "no real parent", "accepted"};
   private static final AtomicLongArray STATS = new AtomicLongArray(REASONS.length);
   public static final MapCodec<TiledTemplateStructure> CODEC = RecordCodecBuilder.mapCodec(
      i -> i.group(
            settingsCodec(i),
            ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.template),
            Vec3i.CODEC.fieldOf("size").forGetter(s -> s.size),
            TiledTemplateStructure.Mode.CODEC.fieldOf("placement").forGetter(s -> s.mode),
            Codec.intRange(0, 383).fieldOf("ground_level").forGetter(s -> s.groundLevel),
            Codec.intRange(0, 384).optionalFieldOf("max_terrain_height_difference", 12).forGetter(s -> s.maxHeightDifference),
            Codec.intRange(1, 64).optionalFieldOf("min_water_depth", 5).forGetter(s -> s.minWaterDepth),
            TiledTemplateStructure.Boss.CODEC.optionalFieldOf("boss").forGetter(s -> s.boss),
            TiledTemplateStructure.Near.CODEC.optionalFieldOf("near").forGetter(s -> s.near),
            Codec.BOOL.optionalFieldOf("avoid_forsaken_landmarks", false).forGetter(s -> s.avoidForsakenLandmarks),
            TiledTemplateStructure.Platform.CODEC.optionalFieldOf("platform").forGetter(s -> s.platform)
         )
         .apply(i, TiledTemplateStructure::new)
   );
   private final ResourceLocation template;
   private final Vec3i size;
   private final TiledTemplateStructure.Mode mode;
   private final int groundLevel;
   private final int maxHeightDifference;
   private final int minWaterDepth;
   private final Optional<TiledTemplateStructure.Boss> boss;
   private final Optional<TiledTemplateStructure.Near> near;
   private final boolean avoidForsakenLandmarks;
   private final Optional<TiledTemplateStructure.Platform> platform;

   private Optional<GenerationStub> reject(int reason) {
      if (this.near.isEmpty()) {
         return Optional.empty();
      } else {
         long total = 0L;
         STATS.incrementAndGet(reason);

         for (int i = 0; i < REASONS.length; i++) {
            total += STATS.get(i);
         }

         if (total % 100L == 0L) {
            StringBuilder b = new StringBuilder("Tiled structure ").append(this.template).append(" candidates:");

            for (int i = 0; i < REASONS.length; i++) {
               b.append(' ').append(REASONS[i]).append('=').append(STATS.get(i));
            }

            LOTMCraft.LOGGER.info(b.toString());
         }

         return Optional.empty();
      }
   }

   public TiledTemplateStructure(
      StructureSettings settings,
      ResourceLocation template,
      Vec3i size,
      TiledTemplateStructure.Mode mode,
      int groundLevel,
      int maxHeightDifference,
      int minWaterDepth,
      Optional<TiledTemplateStructure.Boss> boss,
      Optional<TiledTemplateStructure.Near> near,
      boolean avoidForsakenLandmarks,
      Optional<TiledTemplateStructure.Platform> platform
   ) {
      super(settings);
      this.template = template;
      this.size = size;
      this.mode = mode;
      this.groundLevel = groundLevel;
      this.maxHeightDifference = maxHeightDifference;
      this.minWaterDepth = minWaterDepth;
      this.boss = boss;
      this.near = near;
      this.avoidForsakenLandmarks = avoidForsakenLandmarks;
      this.platform = platform;
   }

   @NotNull
   protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
      ChunkPos chunk = ctx.chunkPos();
      ChunkGenerator gen = ctx.chunkGenerator();
      LevelHeightAccessor height = ctx.heightAccessor();
      RandomState state = ctx.randomState();
      int centerX = chunk.getMiddleBlockX();
      int centerZ = chunk.getMiddleBlockZ();
      Holder<Biome> biome = ctx.biomeSource()
         .getNoiseBiome(QuartPos.fromBlock(centerX), QuartPos.fromBlock(gen.getSeaLevel()), QuartPos.fromBlock(centerZ), state.sampler());
      if (!ctx.validBiome().test(biome)) {
         return this.reject(0);
      } else if (this.avoidForsakenLandmarks && nearForsakenLandmark(ctx, centerX, centerZ)) {
         return Optional.empty();
      } else {
         Rotation rotation = Rotation.getRandom(ctx.random());
         boolean turned = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
         int spanX = turned ? this.size.getZ() : this.size.getX();
         int spanZ = turned ? this.size.getX() : this.size.getZ();
         int minX = centerX - spanX / 2;
         int minZ = centerZ - spanZ / 2;
         BoundingBox footprint = new BoundingBox(minX, 0, minZ, minX + spanX - 1, 0, minZ + spanZ - 1);
         List<ChunkPos> parents = this.near.isPresent() ? parentCandidates(ctx, this.near.get(), centerX, centerZ) : List.of();
         if (this.near.isPresent() && parents.isEmpty()) {
            return this.reject(1);
         } else if (this.mode == TiledTemplateStructure.Mode.PLATFORM && this.platform.isEmpty()) {
            return Optional.empty();
         } else {
            int groundY = switch (this.mode) {
               case SEA -> this.seaSurface(ctx, footprint);
               case GROUND -> this.groundSurface(ctx, footprint);
               case PLATFORM -> this.platformSurface(ctx, footprint, this.platform.get());
            };
            if (groundY == Integer.MIN_VALUE) {
               return this.reject(2);
            } else {
               int originY = groundY - this.groundLevel;
               if (originY >= height.getMinBuildHeight() && originY + this.size.getY() < height.getMaxBuildHeight()) {
                  BlockPos far = StructureTemplate.transform(new BlockPos(this.size.getX() - 1, 0, this.size.getZ() - 1), Mirror.NONE, rotation, BlockPos.ZERO);
                  BlockPos origin = new BlockPos(minX - Math.min(0, far.getX()), originY, minZ - Math.min(0, far.getZ()));
                  if (this.near.isPresent()
                     && !besideParent(
                        ctx, this.near.get(), parents, new BoundingBox(minX, originY, minZ, minX + spanX - 1, originY + this.size.getY() - 1, minZ + spanZ - 1)
                     )) {
                     return this.reject(4);
                  } else {
                     if (this.near.isPresent()) {
                        this.reject(5);
                     }

                     BlockPos bossPos = this.boss
                        .<BlockPos>map(b -> origin.offset(StructureTemplate.transform(b.pos(), Mirror.NONE, rotation, BlockPos.ZERO)))
                        .orElse(null);
                     ResourceLocation bossType = this.boss.map(TiledTemplateStructure.Boss::entity).orElse(null);
                     int tilesX = (this.size.getX() + 48 - 1) / 48;
                     int tilesZ = (this.size.getZ() + 48 - 1) / 48;
                     TerrainAdjustment adjustment = this.terrainAdaptation();
                     return Optional.of(
                        new GenerationStub(
                           new BlockPos(centerX, groundY, centerZ),
                           builder -> {
                              if (this.mode == TiledTemplateStructure.Mode.PLATFORM) {
                                 TiledTemplateStructure.Platform pf = this.platform.get();
                                 builder.addPiece(
                                    new TiledPlatformPiece(
                                       minX + spanX / 2.0,
                                       minZ + spanZ / 2.0,
                                       spanX / 2.0 * Math.sqrt(2.0) + pf.margin(),
                                       spanZ / 2.0 * Math.sqrt(2.0) + pf.margin(),
                                       groundY - 1,
                                       pf.depth(),
                                       pf.top(),
                                       pf.fill()
                                    )
                                 );
                              }

                              for (int tx = 0; tx < tilesX; tx++) {
                                 for (int tz = 0; tz < tilesZ; tz++) {
                                    BlockPos tilePos = origin.offset(
                                       StructureTemplate.transform(new BlockPos(tx * 48, 0, tz * 48), Mirror.NONE, rotation, BlockPos.ZERO)
                                    );
                                    boolean hasBoss = bossPos != null && insideTile(this.boss.get().pos(), tx, tz);
                                    builder.addPiece(
                                       new TiledTemplatePiece(
                                          ctx.structureTemplateManager(),
                                          this.tile(tx, tz),
                                          tilePos,
                                          rotation,
                                          hasBoss ? bossType : null,
                                          hasBoss ? bossPos : null
                                       )
                                    );
                                 }
                              }

                              if (this.mode == TiledTemplateStructure.Mode.GROUND && adjustment != TerrainAdjustment.NONE) {
                                 int below = 4;
                                 builder.addPiece(
                                    new TiledTerrainPiece(
                                       new BoundingBox(minX, groundY - below, minZ, minX + spanX - 1, originY + this.size.getY() - 1, minZ + spanZ - 1),
                                       adjustment,
                                       below + 1
                                    )
                                 );
                              }
                           }
                        )
                     );
                  }
               } else {
                  return this.reject(3);
               }
            }
         }
      }
   }

   private ResourceLocation tile(int tx, int tz) {
      return ResourceLocation.fromNamespaceAndPath(this.template.getNamespace(), this.template.getPath() + "/tile_" + tx + "_" + tz);
   }

   private static boolean insideTile(BlockPos local, int tx, int tz) {
      return local.getX() >= tx * 48 && local.getX() < (tx + 1) * 48 && local.getZ() >= tz * 48 && local.getZ() < (tz + 1) * 48;
   }

   private static List<int[]> samples(BoundingBox box, int margin, int max) {
      List<int[]> out = new ArrayList<>();
      int x0 = box.minX() - margin;
      int x1 = box.maxX() + margin;
      int z0 = box.minZ() - margin;
      int z1 = box.maxZ() + margin;
      int nx = Math.min(max, Math.max(2, (x1 - x0) / 16 + 2));
      int nz = Math.min(max, Math.max(2, (z1 - z0) / 16 + 2));

      for (int i = 0; i < nx; i++) {
         for (int j = 0; j < nz; j++) {
            out.add(new int[]{x0 + (x1 - x0) * i / (nx - 1), z0 + (z1 - z0) * j / (nz - 1)});
         }
      }

      return out;
   }

   private int seaSurface(GenerationContext ctx, BoundingBox footprint) {
      ChunkGenerator gen = ctx.chunkGenerator();
      int surface = gen.getSeaLevel() - 1;

      for (int[] s : samples(footprint, 4, 8)) {
         int top = gen.getFirstOccupiedHeight(s[0], s[1], Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
         int floor = gen.getFirstOccupiedHeight(s[0], s[1], Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
         if (top != surface || surface - floor < this.minWaterDepth) {
            return Integer.MIN_VALUE;
         }
      }

      return surface;
   }

   private int groundSurface(GenerationContext ctx, BoundingBox footprint) {
      ChunkGenerator gen = ctx.chunkGenerator();
      int lo = Integer.MAX_VALUE;
      int hi = Integer.MIN_VALUE;

      for (int[] s : samples(footprint, 0, 3)) {
         int floor = gen.getFirstOccupiedHeight(s[0], s[1], Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
         lo = Math.min(lo, floor);
         hi = Math.max(hi, floor);
         if (hi - lo > this.maxHeightDifference + 8) {
            return Integer.MIN_VALUE;
         }
      }

      List<int[]> samples = samples(footprint, 0, 8);
      int[] dry = new int[samples.size()];
      int nDry = 0;
      int wet = 0;

      for (int[] sx : samples) {
         int top = gen.getFirstOccupiedHeight(sx[0], sx[1], Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
         int floor = gen.getFirstOccupiedHeight(sx[0], sx[1], Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
         if (top > floor) {
            if (++wet > samples.size() / 8) {
               return Integer.MIN_VALUE;
            }
         } else {
            dry[nDry++] = floor;
         }
      }

      if (nDry == 0) {
         return Integer.MIN_VALUE;
      } else {
         Arrays.sort(dry, 0, nDry);
         int trim = nDry / 20;
         if (dry[nDry - 1 - trim] - dry[trim] > this.maxHeightDifference) {
            return Integer.MIN_VALUE;
         } else {
            int median = dry[nDry / 2];
            return median < gen.getSeaLevel() ? Integer.MIN_VALUE : median;
         }
      }
   }

   private int platformSurface(GenerationContext ctx, BoundingBox footprint, TiledTemplateStructure.Platform pf) {
      int lo = Math.min(pf.minY(), pf.maxY());
      int hi = Math.max(pf.minY(), pf.maxY());
      if (pf.followTerrain()) {
         ChunkGenerator gen = ctx.chunkGenerator();
         int floor = ctx.heightAccessor().getMinBuildHeight();
         int highest = Integer.MIN_VALUE;

         for (int[] s : samples(footprint, 0, 8)) {
            int top = gen.getFirstOccupiedHeight(s[0], s[1], Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (top > floor) {
               highest = Math.max(highest, top);
            }
         }

         if (highest != Integer.MIN_VALUE) {
            return Mth.clamp(highest + 1, lo, hi);
         }
      }

      return lo + ctx.random().nextInt(hi - lo + 1);
   }

   private static List<ChunkPos> parentCandidates(GenerationContext ctx, TiledTemplateStructure.Near near, int centerX, int centerZ) {
      StructureSet set = (StructureSet)ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(near.structureSet());
      if (set != null && set.placement() instanceof RandomSpreadStructurePlacement spread) {
         int var24 = (near.maxDistance() >> 4) + 9;
         int cx = ctx.chunkPos().x;
         int cz = ctx.chunkPos().z;
         int spacing = spread.spacing();
         long limit = (long)(near.maxDistance() + 128) * (near.maxDistance() + 128);
         int seaLevel = ctx.chunkGenerator().getSeaLevel();
         ArrayList out = new ArrayList(2);

         for (int rx = Math.floorDiv(cx - var24, spacing); rx <= Math.floorDiv(cx + var24, spacing); rx++) {
            for (int rz = Math.floorDiv(cz - var24, spacing); rz <= Math.floorDiv(cz + var24, spacing); rz++) {
               ChunkPos p = spread.getPotentialStructureChunk(ctx.seed(), rx * spacing, rz * spacing);
               long dx = p.getMiddleBlockX() - centerX;
               long dz = p.getMiddleBlockZ() - centerZ;
               if (dx * dx + dz * dz <= limit) {
                  Holder<Biome> biome = ctx.biomeSource()
                     .getNoiseBiome(
                        QuartPos.fromBlock(p.getMiddleBlockX()),
                        QuartPos.fromBlock(seaLevel),
                        QuartPos.fromBlock(p.getMiddleBlockZ()),
                        ctx.randomState().sampler()
                     );

                  for (StructureSelectionEntry entry : set.structures()) {
                     if (((Structure)entry.structure().value()).biomes().contains(biome)) {
                        out.add(p);
                        break;
                     }
                  }
               }
            }
         }

         return out;
      } else {
         return List.of();
      }
   }

   private static boolean besideParent(GenerationContext ctx, TiledTemplateStructure.Near near, List<ChunkPos> parents, BoundingBox self) {
      StructureSet set = (StructureSet)ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(near.structureSet());
      if (set == null) {
         return false;
      } else {
         boolean found = false;

         for (ChunkPos p : parents) {
            for (StructureSelectionEntry entry : set.structures()) {
               Structure parent = (Structure)entry.structure().value();
               GenerationContext pc = new GenerationContext(
                  ctx.registryAccess(),
                  ctx.chunkGenerator(),
                  ctx.biomeSource(),
                  ctx.randomState(),
                  ctx.structureTemplateManager(),
                  ctx.seed(),
                  p,
                  ctx.heightAccessor(),
                  parent.biomes()::contains
               );
               Optional<GenerationStub> stub = parent.findValidGenerationPoint(pc);
               if (!stub.isEmpty()) {
                  BoundingBox box = stub.get().getPiecesBuilder().getBoundingBox();
                  int gapX = Math.max(0, Math.max(box.minX() - self.maxX(), self.minX() - box.maxX()));
                  int gapZ = Math.max(0, Math.max(box.minZ() - self.maxZ(), self.minZ() - box.maxZ()));
                  if (Math.max(gapX, gapZ) < near.minGap()) {
                     return false;
                  }

                  if (Math.max(gapX, gapZ) <= near.maxDistance()) {
                     found = true;
                  }
                  break;
               }
            }
         }

         return found;
      }
   }

   private static boolean nearForsakenLandmark(GenerationContext ctx, int x, int z) {
      CourtFrame court = ForsakenCourt.frameFor(ctx.randomState());
      return court != null && court.distance(x, z) < 260.0 ? true : ChernobylSites.isFor(ctx.randomState()) && ChernobylSites.near(x, z) != null;
   }

   @NotNull
   public StructureType<?> type() {
      return (StructureType<?>)ModStructures.TILED_TEMPLATE.get();
   }

   public record Boss(ResourceLocation entity, BlockPos pos) {
      public static final Codec<TiledTemplateStructure.Boss> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               ResourceLocation.CODEC.fieldOf("entity").forGetter(TiledTemplateStructure.Boss::entity),
               BlockPos.CODEC.fieldOf("pos").forGetter(TiledTemplateStructure.Boss::pos)
            )
            .apply(i, TiledTemplateStructure.Boss::new)
      );
   }

   public static enum Mode implements StringRepresentable {
      SEA("sea"),
      GROUND("ground"),
      PLATFORM("platform");

      public static final Codec<TiledTemplateStructure.Mode> CODEC = StringRepresentable.fromEnum(TiledTemplateStructure.Mode::values);
      private final String name;

      private Mode(String name) {
         this.name = name;
      }

      @NotNull
      public String getSerializedName() {
         return this.name;
      }
   }

   public record Near(ResourceKey<StructureSet> structureSet, int minGap, int maxDistance) {
      public static final Codec<TiledTemplateStructure.Near> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               ResourceKey.codec(Registries.STRUCTURE_SET).fieldOf("structure_set").forGetter(TiledTemplateStructure.Near::structureSet),
               Codec.intRange(0, 256).fieldOf("min_gap").forGetter(TiledTemplateStructure.Near::minGap),
               Codec.intRange(16, 1024).fieldOf("max_distance").forGetter(TiledTemplateStructure.Near::maxDistance)
            )
            .apply(i, TiledTemplateStructure.Near::new)
      );
   }

   public record Platform(List<BlockState> top, List<BlockState> fill, int margin, int depth, int minY, int maxY, boolean followTerrain) {
      public static final Codec<TiledTemplateStructure.Platform> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               BlockState.CODEC.listOf().fieldOf("top").forGetter(TiledTemplateStructure.Platform::top),
               BlockState.CODEC.listOf().fieldOf("fill").forGetter(TiledTemplateStructure.Platform::fill),
               Codec.intRange(0, 32).optionalFieldOf("margin", 4).forGetter(TiledTemplateStructure.Platform::margin),
               Codec.intRange(4, 96).optionalFieldOf("depth", 36).forGetter(TiledTemplateStructure.Platform::depth),
               Codec.INT.fieldOf("min_y").forGetter(TiledTemplateStructure.Platform::minY),
               Codec.INT.fieldOf("max_y").forGetter(TiledTemplateStructure.Platform::maxY),
               Codec.BOOL.optionalFieldOf("follow_terrain", true).forGetter(TiledTemplateStructure.Platform::followTerrain)
            )
            .apply(i, TiledTemplateStructure.Platform::new)
      );
   }
}
