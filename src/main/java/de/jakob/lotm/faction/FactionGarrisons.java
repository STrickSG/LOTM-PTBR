package de.jakob.lotm.faction;

import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.block.custom.BountyBoardBlock;
import de.jakob.lotm.entity.custom.npc.FactionNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class FactionGarrisons extends SavedData {
   private static final String NAME = "lotm_faction_garrisons";
   private static final int CHECK_INTERVAL = 100;
   private static final int MAX_SPAWNS_PER_CHECK = 2;
   private final Map<String, Long> lastFilled = new HashMap<>();
   private final Set<String> boards = new HashSet<>();
   private final Set<String> led = new HashSet<>();
   private final Map<String, Long> boardPos = new HashMap<>();
   private final Map<String, Long> lastRotated = new HashMap<>();

   private static FactionGarrisons get(ServerLevel level) {
      return (FactionGarrisons)level.getDataStorage()
         .computeIfAbsent(new Factory<FactionGarrisons>(FactionGarrisons::new, FactionGarrisons::load, null), "lotm_faction_garrisons");
   }

   private static FactionGarrisons load(CompoundTag tag, Provider registries) {
      FactionGarrisons data = new FactionGarrisons();
      CompoundTag filled = tag.getCompound("Filled");

      for (String key : filled.getAllKeys()) {
         data.lastFilled.put(key, filled.getLong(key));
      }

      ListTag boards = tag.getList("Boards", 8);

      for (int i = 0; i < boards.size(); i++) {
         data.boards.add(boards.getString(i));
      }

      ListTag led = tag.getList("Led", 8);

      for (int i = 0; i < led.size(); i++) {
         data.led.add(led.getString(i));
      }

      CompoundTag positions = tag.getCompound("BoardPos");

      for (String key : positions.getAllKeys()) {
         data.boardPos.put(key, positions.getLong(key));
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag, Provider registries) {
      CompoundTag filled = new CompoundTag();
      this.lastFilled.forEach(filled::putLong);
      tag.put("Filled", filled);
      ListTag list = new ListTag();

      for (String key : this.boards) {
         list.add(StringTag.valueOf(key));
      }

      tag.put("Boards", list);
      ListTag ledList = new ListTag();

      for (String key : this.led) {
         ledList.add(StringTag.valueOf(key));
      }

      tag.put("Led", ledList);
      CompoundTag positions = new CompoundTag();
      this.boardPos.forEach(positions::putLong);
      tag.put("BoardPos", positions);
      return tag;
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0) {
         return;
      }
      if (player.isSpectator()) {
         return;
      }
      ServerLevel level = player.serverLevel();
      FactionGarrisons.Located located = locate(level, player.blockPosition());
      if (located != null) {
         garrison(level, located, player);
      }
   }

   @Nullable
   public static FactionGarrisons.Located locate(ServerLevel level, BlockPos pos) {
      Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
      Entry<Structure, StructureStart> found = StructureLookup.startAt(level, pos, structure -> factionOf(registry.getKey(structure)) != null);
      if (found == null) {
         return null;
      } else {
         ResourceLocation id = registry.getKey(found.getKey());
         return new FactionGarrisons.Located(factionOf(id), id, found.getValue());
      }
   }

   @Nullable
   private static Faction factionOf(@Nullable ResourceLocation structureId) {
      if (structureId == null) {
         return null;
      } else {
         for (Faction faction : FactionManager.all()) {
            if (faction.structures().contains(structureId)) {
               return faction;
            }
         }

         return null;
      }
   }

   public static void noteBoard(ServerLevel level, BlockPos pos) {
      FactionGarrisons.Located located = locate(level, pos);
      if (located == null) {
         return;
      }
      FactionGarrisons data = get(level);
      Long old = data.boardPos.put(located.key(), pos.asLong());
      if (old == null || old != pos.asLong()) {
         data.setDirty();
      }
   }

   private static int scaleFor(ServerPlayer player, Faction faction) {
      if (!PlayerFactions.get(player).isMemberOf(faction.id()) || !BeyonderData.isBeyonder(player)) {
         return -1;
      }
      return BeyonderData.getSequence(player);
   }

   private static void garrison(ServerLevel level, FactionGarrisons.Located located, ServerPlayer player) {
      FactionGarrisons data = get(level);
      String key = located.key();
      if (!data.boards.contains(key)) {
         BlockPos placed = placeBoard(level, located.start());
         if (placed != null) {
            data.boards.add(key);
            data.boardPos.put(key, placed.asLong());
            data.setDirty();
         }
      }

      BlockPos board = data.boardPos.containsKey(key) ? BlockPos.of(data.boardPos.get(key)) : null;
      int scaleTo = scaleFor(player, located.faction());
      BoundingBox box = located.start().getBoundingBox();
      int quota = quota(box);
      int leadersWanted = leaders(quota);
      List<FactionNPCEntity> present = level.getEntitiesOfClass(
         FactionNPCEntity.class, AABB.of(box).inflate(24.0), npc -> npc.isAlive() && key.equals(npc.getGarrison())
      );
      int leaders = (int)present.stream().filter(FactionNPCEntity::isLeader).count();
      int members = present.size() - leaders;
      int missingLeaders = leadersWanted - leaders;
      int missingMembers = quota - leadersWanted - members;
      long now = level.getGameTime();
      if (board != null) {
         for (FactionNPCEntity npc : present) {
            if (!npc.isLeader() || npc.getHome() != null && npc.getHome().distSqr(board) <= 36.0) {
               continue;
            }
            BlockPos post = spotNear(level, board, level.random);
            if (post != null) {
               npc.setHome(post);
            }
         }
      }

      if (missingLeaders <= 0 && missingMembers <= 0) {
         if (data.led.add(key)) {
            data.setDirty();
         }

         rotate(level, data, located, present, player, board, scaleTo, now);
         return;
      }
      Long last = data.lastFilled.get(key);
      boolean firstLeaders = !data.led.contains(key) && missingLeaders > 0;
      int toSpawn;
      if (last == null || firstLeaders) {
         toSpawn = Math.min(Math.max(missingLeaders, 0) + Math.max(missingMembers, 0), 2);
      } else if (now - last >= 24000L) {
         toSpawn = 1;
      } else {
         return;
      }

      if (firstLeaders && last != null) {
         toSpawn = Math.min(toSpawn, missingLeaders);
      }

      int spawned = 0;
      int leadersSpawned = 0;

      for (int i = 0; i < toSpawn; i++) {
         boolean leader = leaders + leadersSpawned < leadersWanted;
         BlockPos pos = spotFor(level, located.start(), board, leader);
         if (pos == null) {
            continue;
         }
         if (spawn(level, located.faction(), pos, key, leader, scaleTo)) {
            spawned++;
            if (leader) {
               leadersSpawned++;
            }
         }
      }

      if (leaders + leadersSpawned >= leadersWanted && data.led.add(key)) {
         data.setDirty();
      }

      if (last == null ? present.size() + spawned >= quota : spawned > 0) {
         data.lastFilled.put(key, now);
         data.setDirty();
      }
   }

   private static void rotate(
      ServerLevel level,
      FactionGarrisons data,
      FactionGarrisons.Located located,
      List<FactionNPCEntity> present,
      ServerPlayer player,
      @Nullable BlockPos board,
      int scaleTo,
      long now
   ) {
      if (scaleTo < 0) {
         return;
      }
      String key = located.key();
      Long last = data.lastRotated.get(key);
      if (last != null && now - last < 2400L) {
         return;
      }
      FactionNPCEntity outdated = present.stream()
         .filter(npc -> npc.get_sequence() > FactionNPCEntity.weakestFor(npc.isLeader(), scaleTo))
         .filter(npc -> npc.distanceToSqr(player) > 144.0 || !player.hasLineOfSight(npc))
         .filter(npc -> npc.getTarget() == null)
         .max(Comparator.comparingInt(npc -> npc.get_sequence() - FactionNPCEntity.weakestFor(npc.isLeader(), scaleTo)))
         .orElse(null);
      if (outdated == null) {
         return;
      }
      boolean leader = outdated.isLeader();
      BlockPos pos = spotFor(level, located.start(), board, leader);
      if (pos == null) {
         return;
      }
      data.lastRotated.put(key, now);
      if (spawn(level, located.faction(), pos, key, leader, scaleTo)) {
         outdated.discard();
      }
   }

   @Nullable
   private static BlockPos spotFor(ServerLevel level, StructureStart start, @Nullable BlockPos board, boolean leader) {
      if (leader && board != null) {
         BlockPos post = spotNear(level, board, level.random);
         if (post != null) {
            return post;
         }
      }

      return findSpot(level, start, level.random);
   }

   @Nullable
   private static BlockPos spotNear(ServerLevel level, BlockPos center, RandomSource random) {
      for (int attempt = 0; attempt < 16; attempt++) {
         BlockPos column = center.offset(Mth.nextInt(random, -3, 3), 0, Mth.nextInt(random, -3, 3));
         if (column.equals(center) || !StructureLookup.isLoaded(level, column)) {
            continue;
         }
         for (int dy = -2; dy <= 2; dy++) {
            BlockPos pos = column.above(dy);
            if (standable(level, pos)) {
               return pos;
            }
         }
      }

      return null;
   }

   private static int leaders(int quota) {
      return quota >= 5 ? 2 : 1;
   }

   @Nullable
   private static BlockPos placeBoard(ServerLevel level, StructureStart start) {
      BlockPos pos = findSpot(level, start, level.random);
      if (pos == null) {
         return null;
      } else {
         Direction facing = Plane.HORIZONTAL.getRandomDirection(level.random);
         boolean placed = level.setBlock(
            pos, (BlockState)((Block)ModBlocks.BOUNTY_BOARD.get()).defaultBlockState().setValue(BountyBoardBlock.FACING, facing), 3
         );
         return placed ? pos : null;
      }
   }

   public static boolean spawn(ServerLevel level, Faction faction, BlockPos pos, String garrisonKey) {
      return spawn(level, faction, pos, garrisonKey, false, -1);
   }

   public static boolean spawn(ServerLevel level, Faction faction, BlockPos pos, String garrisonKey, boolean leader, int scaleTo) {
      FactionNPCEntity npc = FactionNPCEntity.create(level, faction, pos, garrisonKey, leader, scaleTo);
      return npc != null && level.addFreshEntity(npc);
   }

   private static int quota(BoundingBox box) {
      int footprint = box.getXSpan() * box.getZSpan();
      return Mth.clamp(3 + footprint / 1500, 3, 6);
   }

   @Nullable
   private static BlockPos findSpot(ServerLevel level, StructureStart start, RandomSource random) {
      List<StructurePiece> pieces = start.getPieces();
      if (pieces.isEmpty()) {
         return null;
      } else {
         for (int attempt = 0; attempt < 30; attempt++) {
            BoundingBox box = pieces.get(random.nextInt(pieces.size())).getBoundingBox();
            int x = box.minX() + 1 + random.nextInt(Math.max(1, box.getXSpan() - 2));
            int z = box.minZ() + 1 + random.nextInt(Math.max(1, box.getZSpan() - 2));
            BlockPos column = new BlockPos(x, box.minY(), z);
            if (!StructureLookup.isLoaded(level, column)) {
               continue;
            }
            for (int y = box.minY() + 1; y <= box.maxY() - 1; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               if (standable(level, pos)) {
                  return pos;
               }
            }
         }

         return null;
      }
   }

   public static boolean standable(ServerLevel level, BlockPos pos) {
      BlockState floor = level.getBlockState(pos.below());
      if (!floor.isFaceSturdy(level, pos.below(), Direction.UP)) {
         return false;
      }
      return clear(level, pos) && clear(level, pos.above());
   }

   private static boolean clear(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty();
   }

   public record Located(Faction faction, ResourceLocation structureId, StructureStart start) {
      public String key() {
         return this.structureId + "@" + this.start.getChunkPos().toLong();
      }
   }
}
