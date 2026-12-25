package de.jakob.lotm.dimension.spirit_world;

import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class SpiritPassage {
   private static final int MAX_WAIT = 400;
   private static final TicketType<ChunkPos> TICKET = TicketType.create("lotmcraft_spirit_passage", Comparator.comparingLong(ChunkPos::toLong), 500);
   private static final Set<UUID> CROSSING = new HashSet<>();

   private SpiritPassage() {
   }

   public static void crossByAbility(ServerPlayer player, boolean floorInOverworld) {
      cross(player, floorInOverworld, () -> {
         ServerLevel level = player.serverLevel();
         ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, player.position(), 200, 2.0, 0.001);
         level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
      });
   }

   public static void cross(Entity entity, boolean floorInOverworld, Runnable arrived) {
      if (entity.level() instanceof ServerLevel origin && !CROSSING.contains(entity.getUUID())) {
         boolean leaving = origin.dimension().equals(ModDimensions.SPIRIT_WORLD_DIMENSION_KEY);
         ServerLevel target = origin.getServer().getLevel(leaving ? Level.OVERWORLD : ModDimensions.SPIRIT_WORLD_DIMENSION_KEY);
         if (target != null) {
            Vec3 coords = leaving
               ? SpiritWorldHandler.getCoordinatesInOverworld(entity.position(), target)
               : SpiritWorldHandler.getCoordinatesInSpiritWorld(entity.position(), target);
            BlockPos start = BlockPos.containing(coords.x, Math.max(coords.y, leaving ? -50.0 : 10.0), coords.z);
            Block floor = leaving ? Blocks.STONE : Blocks.END_STONE;
            boolean needsFloor = !leaving || floorInOverworld;
            ChunkPos chunk = new ChunkPos(start);
            target.getChunkSource().addRegionTicket(TICKET, chunk, 1, chunk);
            if (loaded(target, chunk)) {
               arrive(entity, target, start, needsFloor ? floor : null, arrived);
            } else {
               CROSSING.add(entity.getUUID());
               int[] waited = new int[]{0};
               ServerScheduler.scheduleUntil(origin, () -> waited[0]++, 1, () -> {
                  CROSSING.remove(entity.getUUID());
                  if (present(entity, origin)) {
                     arrive(entity, target, start, needsFloor ? floor : null, arrived);
                  }
               }, () -> !present(entity, origin) || waited[0] >= 400 || loaded(target, chunk), () -> 1.0);
            }
         }
      }
   }

   private static boolean present(Entity entity, ServerLevel origin) {
      return entity.isAlive() && entity.level() == origin;
   }

   private static boolean loaded(ServerLevel level, ChunkPos center) {
      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            if (level.getChunkSource().getChunkNow(center.x + x, center.z + z) == null) {
               return false;
            }
         }
      }

      return true;
   }

   private static void arrive(Entity entity, ServerLevel target, BlockPos start, Block floor, Runnable arrived) {
      BlockPos pos = start;

      while (!target.getBlockState(pos).isAir()) {
         pos = pos.above();
      }

      BlockPos below = pos.below();
      if (floor != null && target.getBlockState(below).isAir()) {
         target.setBlockAndUpdate(below, floor.defaultBlockState());
      }

      entity.teleportTo(target, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), entity.getYRot(), entity.getXRot());
      arrived.run();
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      CROSSING.clear();
   }
}
