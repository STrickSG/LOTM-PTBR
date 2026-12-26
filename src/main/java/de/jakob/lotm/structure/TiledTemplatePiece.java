package de.jakob.lotm.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureEntityInfo;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TiledTemplatePiece extends TemplateStructurePiece implements PieceBeardifierModifier {
   private final Rotation rotation;
   @Nullable
   private final ResourceLocation bossType;
   @Nullable
   private final BlockPos bossPos;
   private static final StructureProcessor HANGING_ENTITIES = new StructureProcessor() {
      public StructureEntityInfo processEntity(
         @NotNull LevelReader level,
         @NotNull BlockPos seedPos,
         @NotNull StructureEntityInfo raw,
         StructureEntityInfo placed,
         @NotNull StructurePlaceSettings settings,
         @NotNull StructureTemplate template
      ) {
         CompoundTag nbt = placed.nbt.copy();
         nbt.putInt("TileX", placed.blockPos.getX());
         nbt.putInt("TileY", placed.blockPos.getY());
         nbt.putInt("TileZ", placed.blockPos.getZ());
         return new StructureEntityInfo(placed.pos, placed.blockPos, nbt);
      }

      @NotNull
      protected StructureProcessorType<?> getType() {
         return StructureProcessorType.NOP;
      }
   };

   public TiledTemplatePiece(
      StructureTemplateManager manager,
      ResourceLocation template,
      BlockPos pos,
      Rotation rotation,
      @Nullable ResourceLocation bossType,
      @Nullable BlockPos bossPos
   ) {
      super((StructurePieceType)ModStructures.TILED_TEMPLATE_PIECE.get(), 0, manager, template, template.toString(), settings(rotation), pos);
      this.rotation = rotation;
      this.bossType = bossType;
      this.bossPos = bossPos;
   }

   public TiledTemplatePiece(StructureTemplateManager manager, CompoundTag tag) {
      super((StructurePieceType)ModStructures.TILED_TEMPLATE_PIECE.get(), tag, manager, location -> settings(rotationOf(tag)));
      this.rotation = rotationOf(tag);
      this.bossType = tag.contains("Boss") ? ResourceLocation.tryParse(tag.getString("Boss")) : null;
      this.bossPos = tag.contains("BossPos") ? (BlockPos)NbtUtils.readBlockPos(tag, "BossPos").orElse(null) : null;
   }

   private static Rotation rotationOf(CompoundTag tag) {
      try {
         return Rotation.valueOf(tag.getString("Rot"));
      } catch (IllegalArgumentException var2) {
         return Rotation.NONE;
      }
   }

   private static StructurePlaceSettings settings(Rotation rotation) {
      return new StructurePlaceSettings()
         .setRotation(rotation)
         .setMirror(Mirror.NONE)
         .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
         .setKnownShape(true)
         .addProcessor(HANGING_ENTITIES);
   }

   protected void addAdditionalSaveData(@NotNull StructurePieceSerializationContext context, @NotNull CompoundTag tag) {
      super.addAdditionalSaveData(context, tag);
      tag.putString("Rot", this.rotation.name());
      if (this.bossType != null && this.bossPos != null) {
         tag.putString("Boss", this.bossType.toString());
         tag.put("BossPos", NbtUtils.writeBlockPos(this.bossPos));
      }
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
      super.postProcess(level, structureManager, generator, random, box, chunkPos, pos);
      if (this.bossType != null && this.bossPos != null && box.isInside(this.bossPos)) {
         this.spawnBoss(level);
      }
   }

   private void spawnBoss(WorldGenLevel level) {
      EntityType<?> type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.getOptional(this.bossType).orElse(null);
      if (type != null) {
         Entity entity = type.create(level.getLevel());
         if (entity != null) {
            entity.moveTo(this.bossPos.getX() + 0.5, this.bossPos.getY(), this.bossPos.getZ() + 0.5, 0.0F, 0.0F);
            float yaw = entity.rotate(this.rotation);
            entity.setYRot(yaw);
            entity.setYHeadRot(yaw);
            entity.setYBodyRot(yaw);
            if (entity instanceof Mob mob) {
               mob.setPersistenceRequired();
               mob.finalizeSpawn(level, level.getCurrentDifficultyAt(this.bossPos), MobSpawnType.STRUCTURE, null);
            }

            level.addFreshEntityWithPassengers(entity);
         }
      }
   }

   protected void handleDataMarker(
      @NotNull String name, @NotNull BlockPos pos, @NotNull ServerLevelAccessor level, @NotNull RandomSource random, @NotNull BoundingBox box
   ) {
   }

   public BoundingBox getBeardifierBox() {
      return this.getBoundingBox();
   }

   public TerrainAdjustment getTerrainAdjustment() {
      return TerrainAdjustment.NONE;
   }

   public int getGroundLevelDelta() {
      return 0;
   }
}
