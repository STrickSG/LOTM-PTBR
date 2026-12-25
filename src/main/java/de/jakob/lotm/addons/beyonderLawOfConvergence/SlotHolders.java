package de.jakob.lotm.addons.beyonderLawOfConvergence;

import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteApi;
import de.jakob.lotm.beyonders.abilities.error.parasitism.ParasiteHostData;
import de.jakob.lotm.beyonders.abilities.paragon.handler.GolemHandler;
import de.jakob.lotm.beyonders.acting.method.Relations;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.Config;
import java.util.Random;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.ChunkEvent.Load;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class SlotHolders {
   public static final String SLOT_TAG = "lotm_convergence_slot";
   private static final int HOME_RADIUS = 8;
   private static final int COLUMN_TRIES = 48;
   private static final int LAVA_CHECK = 4;
   private static final int END_ISLANDS = 1100;

   private SlotHolders() {
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent event) {
      MinecraftServer server = event.getServer();
      CharacteristicTracker tracker = CharacteristicTracker.get(server);
      if (!tracker.npcsPlaced && BeyonderData.playerMap != null) {
         tracker.npcsPlaced = true;
         tracker.setDirty();
         place(server);
      }
   }

   public static int place(MinecraftServer server) {
      CharacteristicTracker tracker = CharacteristicTracker.get(server);
      int placed = 0;
      Random random = new Random();
      double chance = (Double)Config.SLOT_HOLDER_CHANCE.get();

      for (String pathway : BeyonderData.implementedPathways) {
         if (!(random.nextDouble() >= chance)) {
            int sequence = 1 + random.nextInt(3);
            if (BeyonderData.playerMap.check(pathway, sequence)) {
               ResourceKey<Level> dimension = dimension(server, random);
               tracker.addNpc(pathway, sequence, dimension, point(server, dimension, random));
               placed++;
            }
         }
      }

      return placed;
   }

   private static ResourceKey<Level> dimension(MinecraftServer server, Random random) {
      int overworld = (Integer)Config.SLOT_HOLDER_WEIGHT_OVERWORLD.get();
      int nether = server.getLevel(Level.NETHER) == null ? 0 : (Integer)Config.SLOT_HOLDER_WEIGHT_NETHER.get();
      int end = server.getLevel(Level.END) == null ? 0 : (Integer)Config.SLOT_HOLDER_WEIGHT_END.get();
      int total = overworld + nether + end;
      if (total <= 0) {
         return Level.OVERWORLD;
      } else {
         int roll = random.nextInt(total);
         if (roll < overworld) {
            return Level.OVERWORLD;
         } else {
            return roll < overworld + nether ? Level.NETHER : Level.END;
         }
      }
   }

   private static BlockPos point(MinecraftServer server, ResourceKey<Level> dimension, Random random) {
      int radius = (Integer)Config.SLOT_HOLDER_RADIUS.get();
      BlockPos spawn = server.overworld().getSharedSpawnPos();
      double angle = random.nextDouble() * Math.PI * 2.0;
      double distance;
      int cx;
      int cz;
      if (dimension == Level.NETHER) {
         distance = radius / 8.0 * Math.sqrt(random.nextDouble());
         cx = spawn.getX() / 8;
         cz = spawn.getZ() / 8;
      } else if (dimension == Level.END) {
         distance = 1100.0 + radius * Math.sqrt(random.nextDouble());
         cx = 0;
         cz = 0;
      } else {
         distance = radius * Math.sqrt(random.nextDouble());
         cx = spawn.getX();
         cz = spawn.getZ();
      }

      return new BlockPos(cx + (int)(Math.cos(angle) * distance), 64, cz + (int)(Math.sin(angle) * distance));
   }

   @Nullable
   private static BlockPos ground(ServerLevel level, ChunkPos chunk, BlockPos preferred) {
      BlockPos found = column(level, preferred.getX(), preferred.getZ());

      for (int i = 0; found == null && i < 48; i++) {
         found = column(level, chunk.getMinBlockX() + level.random.nextInt(16), chunk.getMinBlockZ() + level.random.nextInt(16));
      }

      return found;
   }

   @Nullable
   private static BlockPos column(ServerLevel level, int x, int z) {
      if (level.dimensionType().hasCeiling()) {
         int top = Math.min(level.getMaxBuildHeight(), level.getMinBuildHeight() + level.dimensionType().logicalHeight()) - 3;

         for (int y = top; y > level.getMinBuildHeight() + 1; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (safe(level, pos)) {
               return pos;
            }
         }

         return null;
      } else {
         int yx = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
         if (yx <= level.getMinBuildHeight()) {
            return null;
         } else {
            BlockPos pos = new BlockPos(x, yx, z);
            return safe(level, pos) ? pos : null;
         }
      }
   }

   private static boolean safe(ServerLevel level, BlockPos feet) {
      BlockPos below = feet.below();
      BlockState ground = level.getBlockState(below);
      if (ground.getFluidState().isEmpty() && ground.isFaceSturdy(level, below, Direction.UP) && !ground.is(Blocks.MAGMA_BLOCK)) {
         for (int dy = 0; dy <= 1; dy++) {
            BlockPos pos = feet.above(dy);
            BlockState state = level.getBlockState(pos);
            if (!state.getCollisionShape(level, pos).isEmpty() || !state.getFluidState().isEmpty()) {
               return false;
            }
         }

         for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-4, -4, -4), feet.offset(4, 4, 4))) {
            if (level.getFluidState(pos).is(FluidTags.LAVA) || level.getBlockState(pos).is(BlockTags.FIRE)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onChunkLoad(Load event) {
      if (event.getLevel() instanceof ServerLevel level) {
         ChunkPos var3 = event.getChunk().getPos();
         level.getServer().execute(() -> spawnPending(level, var3));
      }
   }

   private static void spawnPending(ServerLevel level, ChunkPos chunk) {
      if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null) {
         CharacteristicTracker tracker = CharacteristicTracker.get(level.getServer());

         for (Entry<UUID, CharacteristicTracker.Entry> e : tracker.entries().entrySet()) {
            CharacteristicTracker.Entry entry = e.getValue();
            if (entry.state == CharacteristicTracker.State.NPC
               && entry.holder == null
               && entry.dimension.equals(level.dimension())
               && entry.pos.getX() >> 4 == chunk.x
               && entry.pos.getZ() >> 4 == chunk.z) {
               BlockPos pos = ground(level, chunk, entry.pos);
               if (pos == null) {
                  entry.pos = point(level.getServer(), entry.dimension, new Random());
                  tracker.setDirty();
               } else {
                  spawnHolder(level, tracker, e.getKey(), entry, pos);
               }
            }
         }
      }
   }

   public static BeyonderNPCEntity spawnAt(ServerLevel level, String pathway, int sequence, BlockPos pos) {
      CharacteristicTracker tracker = CharacteristicTracker.get(level.getServer());
      UUID id = tracker.addNpc(pathway, sequence, level.dimension(), pos);
      return spawnHolder(level, tracker, id, tracker.entry(id), pos);
   }

   private static BeyonderNPCEntity spawnHolder(ServerLevel level, CharacteristicTracker tracker, UUID id, CharacteristicTracker.Entry entry, BlockPos pos) {
      BeyonderNPCEntity npc = new BeyonderNPCEntity(
         (EntityType<? extends PathfinderMob>)ModEntities.BEYONDER_NPC.get(), level, true, entry.pathway, entry.sequence
      );
      npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
      npc.setPersistenceRequired();
      npc.getPersistentData().putBoolean("lotm_quest_keep", true);
      npc.getPersistentData().putUUID("lotm_convergence_slot", id);
      entry.pos = pos.immutable();
      entry.holder = npc.getUUID();
      tracker.setDirty();
      level.addFreshEntity(npc);
      return npc;
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent event) {
      if (event.getEntity() instanceof BeyonderNPCEntity npc
         && event.getLevel() instanceof ServerLevel level
         && npc.getPersistentData().hasUUID("lotm_convergence_slot")) {
         CharacteristicTracker.Entry entry = CharacteristicTracker.get(level.getServer()).entry(npc.getPersistentData().getUUID("lotm_convergence_slot"));
         if (entry != null) {
            npc.restrictTo(entry.pos, 8);
            if (!npc.isHostile()) {
               npc.setHostile(true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTarget(LivingChangeTargetEvent event) {
      LivingEntity target = event.getNewAboutToBeSetTarget();
      if (target != null) {
         if (isHolder(event.getEntity()) && !playerSide(target)) {
            event.setCanceled(true);
         } else if (isHolder(target) && !playerSide(event.getEntity())) {
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      if (isHolder(event.getEntity())) {
         Entity attacker = event.getSource().getEntity();
         if (attacker == null) {
            if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
               event.setCanceled(true);
            }
         } else if (!playerSide(attacker)) {
            event.setCanceled(true);
         }
      }
   }

   private static boolean playerSide(Entity entity) {
      if (entity instanceof Player) {
         return true;
      } else if (entity instanceof LivingEntity living && entity.level() instanceof ServerLevel level) {
         UUID owner = Relations.ownerOf(living);
         if (owner == null && living instanceof IronGolem golem) {
            owner = GolemHandler.owner(golem);
         }

         if (owner == null) {
            ParasiteHostData host = ParasiteApi.hostData(living);
            if (host != null && host.isDeepAvatar()) {
               owner = host.owner;
            }
         }

         if (owner == null) {
            return false;
         } else {
            MinecraftServer server = level.getServer();
            return server.getPlayerList().getPlayer(owner) != null ? true : server.getProfileCache() != null && server.getProfileCache().get(owner).isPresent();
         }
      } else {
         return false;
      }
   }

   private static boolean isHolder(Entity entity) {
      return entity instanceof BeyonderNPCEntity && entity.getPersistentData().hasUUID("lotm_convergence_slot");
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDeath(LivingDeathEvent event) {
      if (!event.isCanceled()) {
         release(event.getEntity());
      }
   }

   @SubscribeEvent
   public static void onLeave(EntityLeaveLevelEvent event) {
      RemovalReason reason = event.getEntity().getRemovalReason();
      if (reason != null && reason.shouldDestroy()) {
         release(event.getEntity());
      }
   }

   private static void release(Entity entity) {
      if (entity.level() instanceof ServerLevel level && entity.getPersistentData().hasUUID("lotm_convergence_slot")) {
         CharacteristicTracker.get(level.getServer()).remove(entity.getPersistentData().getUUID("lotm_convergence_slot"));
      }
   }
}
