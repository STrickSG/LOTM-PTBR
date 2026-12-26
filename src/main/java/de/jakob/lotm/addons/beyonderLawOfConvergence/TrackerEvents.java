package de.jakob.lotm.addons.beyonderLawOfConvergence;

import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.data.ModDataComponents;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities.ItemHandler;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.level.ChunkEvent.Load;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class TrackerEvents {
   private static final Map<UUID, BlockPos> lastClicked = new HashMap<>();
   private static final Map<ResourceKey<Level>, ArrayDeque<Long>> queues = new HashMap<>();
   private static final Map<ResourceKey<Level>, Set<Long>> queued = new HashMap<>();

   private TrackerEvents() {
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
         scanPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onRightClickBlock(RightClickBlock event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         lastClicked.put(player.getUUID(), event.getPos().immutable());
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         scanPlayer(player);
         lastClicked.remove(player.getUUID());
         OfflinePenalty.onLogout(player);
      }
   }

   public static void scanPlayer(ServerPlayer player) {
      MinecraftServer server = player.getServer();
      if (server != null) {
         CharacteristicTracker tracker = CharacteristicTracker.get(server);
         Set<UUID> found = new HashSet<>();
         ResourceKey<Level> dimension = player.level().dimension();
         BlockPos pos = player.blockPosition();
         UUID owner = player.getUUID();

         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            visit(tracker, player.getInventory().getItem(i), found, dimension, pos, owner);
         }

         visit(tracker, player.containerMenu.getCarried(), found, dimension, pos, owner);
         boolean containerOpen = player.containerMenu != player.inventoryMenu;
         BlockPos clicked = lastClicked.get(owner);
         boolean nearContainer = containerOpen && clicked != null && clicked.distSqr(pos) <= 64.0;
         List<UUID> gone = new ArrayList<>();

         for (Entry<UUID, CharacteristicTracker.Entry> e : tracker.entries().entrySet()) {
            CharacteristicTracker.Entry entry = e.getValue();
            if (entry.state == CharacteristicTracker.State.PLAYER && owner.equals(entry.holder) && !found.contains(e.getKey())) {
               if (nearContainer) {
                  entry.state = CharacteristicTracker.State.CONTAINER;
                  entry.dimension = dimension;
                  entry.pos = clicked;
                  entry.holder = null;
                  tracker.setDirty();
               } else {
                  gone.add(e.getKey());
               }
            }
         }

         for (UUID id : gone) {
            tracker.remove(id);
         }

         tracker.setAbsorbed(owner, CorruptionManager.get(player).adjChars());
      }
   }

   private static void visit(CharacteristicTracker tracker, ItemStack stack, Set<UUID> found, ResourceKey<Level> dimension, BlockPos pos, UUID owner) {
      if (!stack.isEmpty()) {
         UUID id = tracker.see(stack, true, CharacteristicTracker.State.PLAYER, dimension, pos, owner);
         if (id != null) {
            found.add(id);
         }

         CharacteristicTracker.forEachNested(stack, inner -> {
            UUID innerId = tracker.see(inner, false, CharacteristicTracker.State.PLAYER, dimension, pos, owner);
            if (innerId != null) {
               found.add(innerId);
            }
         });
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent event) {
      if (event.getEntity() instanceof ItemEntity item && event.getLevel() instanceof ServerLevel level) {
         CharacteristicTracker.get(level.getServer())
            .see(item.getItem(), true, CharacteristicTracker.State.ENTITY, level.dimension(), item.blockPosition(), item.getUUID());
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent event) {
      if (event.getEntity() instanceof ItemEntity item && event.getLevel() instanceof ServerLevel level) {
         RemovalReason reason = item.getRemovalReason();
         if (reason != null && reason.shouldDestroy() && !item.getItem().isEmpty()) {
            UUID id = (UUID)item.getItem().get(ModDataComponents.TRACKED_ID);
            if (id != null) {
               CharacteristicTracker tracker = CharacteristicTracker.get(level.getServer());
               CharacteristicTracker.Entry entry = tracker.entry(id);
               if (entry != null && entry.state == CharacteristicTracker.State.ENTITY && item.getUUID().equals(entry.holder)) {
                  tracker.remove(id);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onChunkLoad(Load event) {
      if (event.getLevel() instanceof ServerLevel level) {
         long var5 = event.getChunk().getPos().toLong();
         ResourceKey dimension = level.dimension();
         level.getServer().execute(() -> {
            if (queued.computeIfAbsent(dimension, k -> new HashSet<>()).add(var5)) {
               queues.computeIfAbsent(dimension, k -> new ArrayDeque<>()).add(var5);
            }
         });
      }
   }

   @SubscribeEvent
   public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
      MinecraftServer server = event.getServer();
      CharacteristicTracker tracker = CharacteristicTracker.get(server);

      for (ServerLevel level : server.getAllLevels()) {
         ArrayDeque<Long> queue = queues.get(level.dimension());
         Set<Long> set = queued.get(level.dimension());
         if (queue != null && set != null) {
            for (int i = 0; i < 4 && !queue.isEmpty(); i++) {
               long packed = queue.poll();
               LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(packed), ChunkPos.getZ(packed));
               if (chunk == null) {
                  set.remove(packed);
               } else {
                  for (BlockEntity blockEntity : new ArrayList<>(chunk.getBlockEntities().values())) {
                     scanBlock(tracker, level, blockEntity.getBlockPos(), blockEntity);
                  }

                  queue.add(packed);
               }
            }
         }
      }

      if (server.getTickCount() % 40 == 0) {
         reconcile(server, tracker);
      }
   }

   private static Set<UUID> scanBlock(CharacteristicTracker tracker, ServerLevel level, BlockPos pos, @Nullable BlockEntity blockEntity) {
      Set<UUID> found = new HashSet<>();
      if (blockEntity == null || blockEntity instanceof RandomizableContainer loot && loot.getLootTable() != null) {
         return found;
      } else if (blockEntity instanceof Container container) {
         boolean changed = false;

         for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) {
               boolean fresh = stack.get(ModDataComponents.TRACKED_ID) == null;
               UUID id = tracker.see(stack, true, CharacteristicTracker.State.CONTAINER, level.dimension(), pos, null);
               if (id != null) {
                  found.add(id);
                  changed |= fresh;
               }

               CharacteristicTracker.forEachNested(stack, inner -> {
                  UUID innerId = tracker.see(inner, false, CharacteristicTracker.State.CONTAINER, level.dimension(), pos, null);
                  if (innerId != null) {
                     found.add(innerId);
                  }
               });
            }
         }

         if (changed) {
            container.setChanged();
         }

         return found;
      } else {
         IItemHandler handler = (IItemHandler)level.getCapability(ItemHandler.BLOCK, pos, blockEntity.getBlockState(), blockEntity, null);
         if (handler == null) {
            return found;
         } else {
            for (int ix = 0; ix < handler.getSlots(); ix++) {
               ItemStack stack = handler.getStackInSlot(ix);
               if (!stack.isEmpty()) {
                  UUID id = tracker.see(stack, false, CharacteristicTracker.State.CONTAINER, level.dimension(), pos, null);
                  if (id != null) {
                     found.add(id);
                  }

                  CharacteristicTracker.forEachNested(stack, inner -> {
                     UUID innerId = tracker.see(inner, false, CharacteristicTracker.State.CONTAINER, level.dimension(), pos, null);
                     if (innerId != null) {
                        found.add(innerId);
                     }
                  });
               }
            }

            return found;
         }
      }
   }

   private static void reconcile(MinecraftServer server, CharacteristicTracker tracker) {
      Map<String, Set<UUID>> scanned = new HashMap<>();

      for (Entry<UUID, CharacteristicTracker.Entry> e : new ArrayList<>(tracker.entries().entrySet())) {
         CharacteristicTracker.Entry entry = e.getValue();
         if (entry.state != CharacteristicTracker.State.PLAYER && entry.state != CharacteristicTracker.State.NPC) {
            ServerLevel level = server.getLevel(entry.dimension);
            if (level != null && level.getChunkSource().getChunkNow(entry.pos.getX() >> 4, entry.pos.getZ() >> 4) != null) {
               if (entry.state == CharacteristicTracker.State.ENTITY) {
                  if ((entry.holder == null ? null : level.getEntity(entry.holder)) instanceof ItemEntity item && item.isAlive()) {
                     if (!item.blockPosition().equals(entry.pos)) {
                        entry.pos = item.blockPosition();
                        tracker.setDirty();
                     }
                  } else if (tracker.entry(e.getKey()) == entry) {
                     tracker.remove(e.getKey());
                  }
               } else {
                  BlockPos pos = entry.pos;
                  Set<UUID> ids = scanned.computeIfAbsent(
                     entry.dimension.location() + "|" + pos.asLong(), k -> scanBlock(tracker, level, pos, level.getBlockEntity(pos))
                  );
                  if (!ids.contains(e.getKey()) && tracker.entry(e.getKey()) == entry && entry.state == CharacteristicTracker.State.CONTAINER) {
                     tracker.remove(e.getKey());
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      lastClicked.clear();
      queues.clear();
      queued.clear();
   }
}
