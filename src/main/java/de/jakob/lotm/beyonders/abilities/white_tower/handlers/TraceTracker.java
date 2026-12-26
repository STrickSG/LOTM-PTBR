package de.jakob.lotm.beyonders.abilities.white_tower.handlers;

import de.jakob.lotm.beyonders.abilities.white_tower.passives.ObservationAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.ObservationTracesPacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class TraceTracker {
   public static final byte BROKEN = 0;
   public static final byte PLACED = 1;
   public static final byte OPENED = 2;
   public static final int MEMORY = ObservationAbility.memory(0);
   public static final int BLOCK_MEMORY = Math.max(MEMORY, 1728000);
   public static final int STEP_INTERVAL = 6;
   public static final double STEP_LENGTH = 0.8;
   public static final int MAX_BLOCKS = 262144;
   public static final int MAX_STEPS = 16384;
   public static final int MAX_SENT = 384;
   private static final Deque<TraceTracker.BlockTrace> BLOCKS = new ArrayDeque<>();
   private static final Deque<TraceTracker.Step> STEPS = new ArrayDeque<>();
   private static final Map<UUID, TraceTracker.Step> LAST_STEP = new HashMap<>();

   private TraceTracker() {
   }

   public static long now(MinecraftServer server) {
      return server.overworld().getGameTime();
   }

   private static void block(ServerPlayer player, BlockPos pos, byte kind) {
      BLOCKS.addLast(new TraceTracker.BlockTrace(player.level().dimension(), pos.immutable(), kind, now(player.server), player.getUUID()));

      while (BLOCKS.size() > 262144) {
         BLOCKS.removeFirst();
      }
   }

   private static boolean opens(BlockState state, ServerPlayer player, BlockPos pos) {
      return state.getMenuProvider(player.level(), pos) != null
         || state.getBlock() instanceof DoorBlock
         || state.getBlock() instanceof TrapDoorBlock
         || state.getBlock() instanceof FenceGateBlock
         || state.getBlock() instanceof ButtonBlock
         || state.getBlock() instanceof LeverBlock;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBreak(BreakEvent event) {
      if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player)) {
         return;
      }
      block(player, event.getPos(), (byte)0);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onPlace(EntityPlaceEvent event) {
      if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) {
         return;
      }
      block(player, event.getPos(), (byte)1);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onUse(RightClickBlock event) {
      if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || player.isSecondaryUseActive()) {
         return;
      }
      if (!opens(player.level().getBlockState(event.getPos()), player, event.getPos())) {
         return;
      }
      block(player, event.getPos(), (byte)2);
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 6 != 0) {
         return;
      }
      if (!player.onGround() || player.isSpectator() || player.isPassenger() || player.isInWater()) {
         return;
      }
      TraceTracker.Step last = LAST_STEP.get(player.getUUID());
      if (last != null
         && last.dimension() == player.level().dimension()
         && Math.abs(last.x() - player.getX()) + Math.abs(last.z() - player.getZ()) < 0.8) {
         return;
      }
      TraceTracker.Step step = new TraceTracker.Step(
         player.level().dimension(),
         player.getX(),
         player.getY(),
         player.getZ(),
         player.getYRot(),
         last == null || !last.left(),
         now(player.server),
         player.getUUID()
      );
      LAST_STEP.put(player.getUUID(), step);
      STEPS.addLast(step);

      while (STEPS.size() > 16384) {
         STEPS.removeFirst();
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      LAST_STEP.remove(event.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
      MinecraftServer server = event.getServer();
      if (server.getTickCount() % 20 != 0) {
         return;
      }
      long now = now(server);

      while (!BLOCKS.isEmpty() && now - BLOCKS.peekFirst().time() > BLOCK_MEMORY) {
         BLOCKS.removeFirst();
      }

      while (!STEPS.isEmpty() && now - STEPS.peekFirst().time() > MEMORY) {
         STEPS.removeFirst();
      }

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         if (!WhiteTowerUtil.has(player, "observation_ability")) {
            continue;
         }
         int sequence = BeyonderData.getSequence(player);
         double range = ObservationAbility.range(sequence) * ObservationAbility.range(sequence);
         int memory = ObservationAbility.memory(sequence);
         ResourceKey<Level> dimension = player.level().dimension();
         List<ObservationTracesPacket.BlockMark> marks = new ArrayList<>();
         Iterator<TraceTracker.BlockTrace> blocks = BLOCKS.descendingIterator();

         while (blocks.hasNext() && marks.size() < 384) {
            TraceTracker.BlockTrace trace = blocks.next();
            if (now - trace.time() > memory) {
               break;
            }

            if (trace.dimension() != dimension || trace.who().equals(player.getUUID())) {
               continue;
            }
            if (trace.pos().distToCenterSqr(player.position()) > range) {
               continue;
            }
            marks.add(new ObservationTracesPacket.BlockMark(trace.pos(), trace.kind(), (int)(now - trace.time())));
         }

         List<ObservationTracesPacket.Footprint> prints = new ArrayList<>();
         Iterator<TraceTracker.Step> steps = STEPS.descendingIterator();

         while (steps.hasNext() && prints.size() < 384) {
            TraceTracker.Step step = steps.next();
            if (now - step.time() > memory) {
               break;
            }

            if (step.dimension() != dimension || step.who().equals(player.getUUID())) {
               continue;
            }
            if (player.distanceToSqr(step.x(), step.y(), step.z()) > range) {
               continue;
            }
            prints.add(new ObservationTracesPacket.Footprint(step.x(), step.y(), step.z(), step.yaw(), step.left(), (int)(now - step.time())));
         }

         PacketHandler.sendToPlayer(player, new ObservationTracesPacket(marks, prints));
      }
   }

   public static Consumer<RegistryFriendlyByteBuf> export() {
      List<TraceTracker.BlockTrace> blocks = new ArrayList<>(BLOCKS);
      List<TraceTracker.Step> steps = new ArrayList<>(STEPS);
      return buf -> {
         buf.writeVarInt(blocks.size());

         for (TraceTracker.BlockTrace trace : blocks) {
            buf.writeResourceKey(trace.dimension());
            buf.writeBlockPos(trace.pos());
            buf.writeByte(trace.kind());
            buf.writeLong(trace.time());
            buf.writeUUID(trace.who());
         }

         buf.writeVarInt(steps.size());

         for (TraceTracker.Step step : steps) {
            buf.writeResourceKey(step.dimension());
            buf.writeDouble(step.x());
            buf.writeDouble(step.y());
            buf.writeDouble(step.z());
            buf.writeFloat(step.yaw());
            buf.writeBoolean(step.left());
            buf.writeLong(step.time());
            buf.writeUUID(step.who());
         }
      };
   }

   public static void read(RegistryFriendlyByteBuf buf) {
      List<TraceTracker.BlockTrace> blocks = new ArrayList<>();

      for (int i = buf.readVarInt(); i > 0; i--) {
         blocks.add(new TraceTracker.BlockTrace(buf.readResourceKey(Registries.DIMENSION), buf.readBlockPos(), buf.readByte(), buf.readLong(), buf.readUUID()));
      }

      List<TraceTracker.Step> steps = new ArrayList<>();

      for (int i = buf.readVarInt(); i > 0; i--) {
         steps.add(
            new TraceTracker.Step(
               buf.readResourceKey(Registries.DIMENSION),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readFloat(),
               buf.readBoolean(),
               buf.readLong(),
               buf.readUUID()
            )
         );
      }

      BLOCKS.clear();
      BLOCKS.addAll(blocks);
      STEPS.clear();
      STEPS.addAll(steps);
   }

   public static List<TraceTracker.BlockTrace> near(ResourceKey<Level> dimension, Vec3 center, double radius, long from, int limit) {
      List<TraceTracker.BlockTrace> out = new ArrayList<>();
      Iterator<TraceTracker.BlockTrace> blocks = BLOCKS.descendingIterator();

      while (blocks.hasNext() && out.size() < limit) {
         TraceTracker.BlockTrace trace = blocks.next();
         if (trace.time() < from) {
            break;
         }

         if (trace.dimension() != dimension || trace.pos().distToCenterSqr(center) > radius * radius) {
            continue;
         }
         out.add(trace);
      }

      return out;
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      BLOCKS.clear();
      STEPS.clear();
      LAST_STEP.clear();
   }

   public record BlockTrace(ResourceKey<Level> dimension, BlockPos pos, byte kind, long time, UUID who) {
   }

   private record Step(ResourceKey<Level> dimension, double x, double y, double z, float yaw, boolean left, long time, UUID who) {
   }
}
