package de.jakob.lotm.faction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent.Load;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class FactionStructureIndex extends SavedData {
   private static final String NAME = "lotm_faction_structures";
   private final Map<ResourceLocation, Map<Long, Long>> centers = new HashMap<>();

   private static FactionStructureIndex get(ServerLevel level) {
      return (FactionStructureIndex)level.getDataStorage()
         .computeIfAbsent(new Factory<FactionStructureIndex>(FactionStructureIndex::new, FactionStructureIndex::load, null), "lotm_faction_structures");
   }

   private static FactionStructureIndex load(CompoundTag tag, Provider registries) {
      FactionStructureIndex index = new FactionStructureIndex();
      CompoundTag structures = tag.getCompound("Structures");

      for (String key : structures.getAllKeys()) {
         ResourceLocation id = ResourceLocation.tryParse(key);
         if (id != null) {
            long[] pairs = structures.getLongArray(key);
            Map<Long, Long> map = new HashMap<>();

            for (int i = 0; i + 1 < pairs.length; i += 2) {
               map.put(pairs[i], pairs[i + 1]);
            }

            index.centers.put(id, map);
         }
      }

      return index;
   }

   public CompoundTag save(CompoundTag tag, Provider registries) {
      CompoundTag structures = new CompoundTag();
      this.centers.forEach((id, map) -> {
         long[] pairs = new long[map.size() * 2];
         int i = 0;

         for (Entry<Long, Long> e : map.entrySet()) {
            pairs[i++] = e.getKey();
            pairs[i++] = e.getValue();
         }

         structures.put(id.toString(), new LongArrayTag(pairs));
      });
      tag.put("Structures", structures);
      return tag;
   }

   @SubscribeEvent
   public static void onChunkLoad(Load event) {
      if (event.getLevel() instanceof ServerLevel level) {
         ChunkAccess chunk = event.getChunk();
         Map<Structure, StructureStart> starts = chunk.getAllStarts();
         if (!starts.isEmpty()) {
            Map<Structure, StructureStart> copy = new HashMap<>(starts);
            if (level.getServer().isSameThread()) {
               record(level, copy);
            } else {
               level.getServer().execute(() -> record(level, copy));
            }
         }
      }
   }

   private static void record(ServerLevel level, Map<Structure, StructureStart> starts) {
      Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
      FactionStructureIndex index = null;

      for (Entry<Structure, StructureStart> e : starts.entrySet()) {
         StructureStart start = e.getValue();
         if (start.isValid()) {
            ResourceLocation id = registry.getKey(e.getKey());
            if (id != null && isFactionStructure(id)) {
               if (index == null) {
                  index = get(level);
               }

               Long previous = index.centers
                  .computeIfAbsent(id, k -> new HashMap<>())
                  .put(start.getChunkPos().toLong(), start.getBoundingBox().getCenter().asLong());
               if (previous == null) {
                  index.setDirty();
               }
            }
         }
      }
   }

   private static boolean isFactionStructure(ResourceLocation id) {
      for (Faction faction : FactionManager.all()) {
         if (faction.structures().contains(id)) {
            return true;
         }
      }

      return false;
   }

   public static List<FactionStructureIndex.Base> knownBases(ServerLevel level) {
      FactionStructureIndex index = get(level);
      List<FactionStructureIndex.Base> out = new ArrayList<>();

      for (Faction faction : FactionManager.all()) {
         for (ResourceLocation id : faction.structures()) {
            Map<Long, Long> map = index.centers.get(id);
            if (map != null) {
               for (long packed : map.values()) {
                  out.add(new FactionStructureIndex.Base(id, faction, BlockPos.of(packed)));
               }
            }
         }
      }

      return out;
   }

   public static double distanceToNearest(ServerLevel level, BlockPos pos, Faction faction) {
      FactionStructureIndex index = get(level);
      double best = Double.POSITIVE_INFINITY;

      for (ResourceLocation id : faction.structures()) {
         Map<Long, Long> map = index.centers.get(id);
         if (map != null) {
            for (long packed : map.values()) {
               BlockPos center = BlockPos.of(packed);
               double dx = center.getX() - pos.getX();
               double dz = center.getZ() - pos.getZ();
               best = Math.min(best, Math.sqrt(dx * dx + dz * dz));
            }
         }
      }

      return best;
   }

   public record Base(ResourceLocation structure, Faction faction, BlockPos center) {
   }
}
