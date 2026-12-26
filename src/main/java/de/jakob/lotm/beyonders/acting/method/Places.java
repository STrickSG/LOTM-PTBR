package de.jakob.lotm.beyonders.acting.method;

import de.jakob.lotm.story.npc.StoryNpcEntity;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;

public final class Places {
   public static final TagKey<Structure> DANGEROUS = TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("lotmcraft", "acting_dangerous"));
   public static final TagKey<Structure> CHURCH = TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("lotmcraft", "acting_church"));
   public static final TagKey<Structure> OCEAN = TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("lotmcraft", "acting_ocean"));

   private Places() {
   }

   public static boolean inSettlement(ServerLevel level, BlockPos pos) {
      return settlementCenter(level, pos).isPresent();
   }

   public static Optional<BlockPos> settlementCenter(ServerLevel level, BlockPos pos) {
      Optional<BlockPos> meeting = level.getPoiManager().findClosest(h -> h.is(PoiTypes.MEETING), pos, 64, Occupancy.ANY);
      if (meeting.isPresent()) {
         return meeting;
      } else {
         List<LivingEntity> npcs = level.getEntitiesOfClass(
            LivingEntity.class, new AABB(pos).inflate(32.0), e -> e instanceof AbstractVillager || e instanceof StoryNpcEntity
         );
         if (npcs.size() >= 3) {
            BlockPos first = npcs.get(0).blockPosition();
            return Optional.of(new BlockPos(first.getX() >> 5 << 5, first.getY(), first.getZ() >> 5 << 5));
         } else {
            return Optional.empty();
         }
      }
   }

   public static String settlementKey(ServerLevel level, BlockPos pos) {
      return settlementCenter(level, pos).map(p -> level.dimension().location() + "@" + p.getX() + "," + p.getZ()).orElse("");
   }

   public static boolean inStructure(ServerLevel level, BlockPos pos, TagKey<Structure> tag) {
      try {
         return level.structureManager().getStructureWithPieceAt(pos, tag).isValid();
      } catch (Exception var4) {
         return false;
      }
   }

   public static String structureAt(ServerLevel level, BlockPos pos) {
      Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);

      for (Entry<Structure, LongSet> entry : level.structureManager().getAllStructuresAt(pos).entrySet()) {
         StructureStart start = level.structureManager().getStructureAt(pos, entry.getKey());
         if (start.isValid()) {
            ResourceLocation id = registry.getKey(entry.getKey());
            if (id != null) {
               return id.toString();
            }
         }
      }

      return "";
   }

   public static boolean inDangerous(ServerPlayer p) {
      ServerLevel level = p.serverLevel();
      String dim = level.dimension().location().toString();
      return !dim.equals("lotmcraft:forsaken_land") && !dim.equals("lotmcraft:abyss") && !dim.equals("lotmcraft:underworld")
         ? inStructure(level, p.blockPosition(), DANGEROUS)
         : true;
   }

   public static boolean inSunlight(ServerPlayer p) {
      ServerLevel level = p.serverLevel();
      return level.isDay() && !level.isRaining() && level.getBrightness(LightLayer.SKY, p.blockPosition().above()) >= 15 && level.dimensionType().hasSkyLight();
   }

   public static boolean inDarkness(LivingEntity e) {
      return e.level().getMaxLocalRawBrightness(e.blockPosition()) <= 4;
   }

   public static boolean atSea(ServerPlayer p) {
      boolean ocean = p.level().getBiome(p.blockPosition()).is(BiomeTags.IS_OCEAN) || p.level().getBiome(p.blockPosition()).is(BiomeTags.IS_DEEP_OCEAN);
      return ocean && (p.getVehicle() instanceof Boat || p.isInWater());
   }

   public static boolean openSky(ServerPlayer p, int above) {
      for (int i = 1; i <= above; i++) {
         if (!p.level().getBlockState(p.blockPosition().above(i + 1)).isAir()) {
            return false;
         }
      }

      return true;
   }

   public static String dimension(LivingEntity e) {
      return e.level().dimension().location().toString();
   }

   public static long day(ServerLevel level) {
      return level.getDayTime() / 24000L;
   }

   public static long timeOfDay(ServerLevel level) {
      return level.getDayTime() % 24000L;
   }

   public static boolean dawn(ServerLevel level) {
      long t = timeOfDay(level);
      return t >= 23000L || t <= 1000L;
   }

   public static boolean dusk(ServerLevel level) {
      long t = timeOfDay(level);
      return t >= 11800L && t <= 13500L;
   }

   public static boolean noon(ServerLevel level) {
      long t = timeOfDay(level);
      return t >= 5000L && t <= 7000L;
   }

   public static boolean fullMoon(ServerLevel level) {
      return level.getMoonPhase() == 0 && level.isNight();
   }
}
