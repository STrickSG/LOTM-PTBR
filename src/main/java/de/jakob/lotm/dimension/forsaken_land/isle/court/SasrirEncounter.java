package de.jakob.lotm.dimension.forsaken_land.isle.court;

import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.boss.SasrirEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class SasrirEncounter {
   private static final double ACTIVE_RANGE = 96.0;
   private static final int GATE_COLUMN_TICKS = 2;
   private static final Set<ResourceKey<Level>> POCKETS = Set.of(
      ModDimensions.SEFIRAH_CASTLE_DIMENSION_KEY,
      ModDimensions.BROOD_HIVE_DIMENSION_KEY,
      ModDimensions.CONCEALMENT_WORLD_DIMENSION_KEY,
      ModDimensions.DREAM_MAZE_DIMENSION_KEY
   );
   private static final Set<UUID> PASSAGE = new HashSet<>();

   private SasrirEncounter() {
   }

   public static boolean isSlain(ServerLevel level) {
      return record(level).slain;
   }

   private static SasrirEncounter.Record record(ServerLevel level) {
      return SasrirEncounter.Record.get(level.getServer().overworld());
   }

   private static boolean canFight(ServerPlayer player) {
      return player.isAlive() && !player.isSpectator() && !player.isCreative();
   }

   public static void tick(ServerLevel level) {
      CourtFrame frame = ForsakenCourt.frame();
      if (frame != null) {
         SasrirEncounter.Record record = record(level);
         if (record.closing > 0) {
            record.closing++;
            if (record.closing % 2 == 0) {
               ThroneRoom.closeGate(level, frame, record.closing / 2);
            }

            if (record.closing >= 12) {
               record.closing = 0;
               level.playSound(null, ThroneRoom.gateMiddle(frame), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 2.0F, 0.4F);
            }
         }

         if (level.getGameTime() % 5L == 0L) {
            List<ServerPlayer> near = level.players().stream().filter(p -> !p.isSpectator() && frame.distance(p.getX(), p.getZ()) <= 96.0).toList();
            if (!near.isEmpty() && ThroneRoom.loaded(level, frame)) {
               if (record.slain) {
                  if (level.getGameTime() % 40L == 0L) {
                     clearCourt(level, frame, record);
                  }
               } else {
                  SasrirEntity sasrir = guardian(level, frame, record);
                  if (sasrir == null) {
                     sasrir = seat(level, frame, record);
                  }

                  if (sasrir != null) {
                     if (level.getGameTime() % 20L == 0L) {
                        ThroneRoom.raiseBarrier(level, frame);
                     }

                     for (ServerPlayer player : near) {
                        if (player.tickCount % 40 < 5 && ThroneRoom.atArch(frame, player)) {
                           tell(player, "barrier");
                        }
                     }

                     if (record.sealed) {
                        fight(level, frame, record, sasrir, near);
                     } else {
                        for (ServerPlayer playerx : near) {
                           if (canFight(playerx) && ThroneRoom.pastGate(frame, playerx)) {
                              begin(level, frame, record, sasrir, near, playerx);
                              break;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void clearCourt(ServerLevel level, CourtFrame frame, SasrirEncounter.Record record) {
      if (record.guardian != null) {
         if (level.getEntity(record.guardian) instanceof SasrirEntity left) {
            left.discard();
         }

         record.guardian = null;
         record.setDirty();
      }

      open(level, frame, record);
      ThroneRoom.breakBarrier(level, frame);
   }

   @Nullable
   private static SasrirEntity guardian(ServerLevel level, CourtFrame frame, SasrirEncounter.Record record) {
      if (record.guardian != null && level.getEntity(record.guardian) instanceof SasrirEntity known && known.isAlive()) {
         return known;
      } else {
         Vec3 seat = ThroneRoom.seat(frame);
         SasrirEntity found = null;

         for (SasrirEntity other : level.getEntitiesOfClass(SasrirEntity.class, new AABB(seat, seat).inflate(160.0), LivingEntity::isAlive)) {
            if (other.isThroneBound() || ThroneRoom.contains(frame, other)) {
               if (found == null) {
                  found = other;
               } else {
                  other.discard();
               }
            }
         }

         if (found != null) {
            found.bindToThrone();
            if (!record.sealed) {
               found.returnToThrone(seat, frame.yaw(true));
            }

            record.guardian = found.getUUID();
            record.setDirty();
         }

         return found;
      }
   }

   @Nullable
   private static SasrirEntity seat(ServerLevel level, CourtFrame frame, SasrirEncounter.Record record) {
      SasrirEntity sasrir = (SasrirEntity)((EntityType)ModEntities.SASRIR.get()).create(level);
      if (sasrir == null) {
         return null;
      } else {
         Vec3 seat = ThroneRoom.seat(frame);
         sasrir.moveTo(seat.x, seat.y, seat.z, frame.yaw(true), 0.0F);
         sasrir.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(seat)), MobSpawnType.STRUCTURE, null);
         sasrir.bindToThrone();
         sasrir.returnToThrone(seat, frame.yaw(true));
         if (!level.addFreshEntity(sasrir)) {
            return null;
         } else {
            record.guardian = sasrir.getUUID();
            record.setDirty();
            ThroneRoom.raiseBarrier(level, frame);
            return sasrir;
         }
      }
   }

   private static void begin(
      ServerLevel level, CourtFrame frame, SasrirEncounter.Record record, SasrirEntity sasrir, List<ServerPlayer> near, ServerPlayer first
   ) {
      record.sealed = true;
      record.closing = 1;
      record.setDirty();
      record.fighters.clear();

      for (ServerPlayer player : near) {
         if (canFight(player) && ThroneRoom.contains(frame, player)) {
            join(record, player);
         }
      }

      level.playSound(null, ThroneRoom.gateMiddle(frame), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 3.0F, 0.4F);
      sasrir.rise(first, ThroneRoom.dais(frame));
   }

   private static void join(SasrirEncounter.Record record, ServerPlayer player) {
      if (record.fighters.add(player.getUUID())) {
         tell(player, "doors_closed");
      }
   }

   private static void fight(ServerLevel level, CourtFrame frame, SasrirEncounter.Record record, SasrirEntity sasrir, List<ServerPlayer> near) {
      for (ServerPlayer player : near) {
         if (canFight(player) && ThroneRoom.contains(frame, player)) {
            join(record, player);
         }
      }

      record.fighters.removeIf(idx -> !(level.getPlayerByUUID(idx) instanceof ServerPlayer player && canFight(player)));
      if (record.fighters.isEmpty()) {
         open(level, frame, record);
         sasrir.returnToThrone(ThroneRoom.seat(frame), frame.yaw(true));
      } else {
         if (record.closing == 0 && level.getGameTime() % 10L == 0L) {
            ThroneRoom.closeGate(level, frame, 6);
         }

         ServerPlayer nearest = null;

         for (UUID id : record.fighters) {
            ServerPlayer player = (ServerPlayer)level.getPlayerByUUID(id);
            if (player != null) {
               if (!ThroneRoom.contains(frame, player)) {
                  pullBack(player, frame);
               }

               if (nearest == null || player.distanceToSqr(sasrir) < nearest.distanceToSqr(sasrir)) {
                  nearest = player;
               }
            }
         }

         if (!ThroneRoom.contains(frame, sasrir)) {
            Vec3 dais = ThroneRoom.dais(frame);
            sasrir.stopRiding();
            sasrir.teleportTo(dais.x, dais.y, dais.z);
            sasrir.setDeltaMovement(Vec3.ZERO);
         }

         if (!sasrir.isAwakened()) {
            sasrir.rise(nearest, ThroneRoom.dais(frame));
         } else if (sasrir.getTarget() == null || !sasrir.getTarget().isAlive()) {
            sasrir.setTarget(nearest);
         }
      }
   }

   private static void pullBack(ServerPlayer player, CourtFrame frame) {
      Vec3 to = ThroneRoom.hall(frame);
      player.stopRiding();
      player.teleportTo(player.serverLevel(), to.x, to.y, to.z, frame.yaw(false), 0.0F);
      player.setDeltaMovement(Vec3.ZERO);
      player.fallDistance = 0.0F;
      tell(player, "barrier");
      player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2.0F, 0.5F);
   }

   private static void open(ServerLevel level, CourtFrame frame, SasrirEncounter.Record record) {
      ThroneRoom.openGate(level, frame);
      record.fighters.clear();
      record.closing = 0;
      if (record.sealed) {
         record.sealed = false;
         record.setDirty();
      }
   }

   public static boolean isFighting(SasrirEntity sasrir, @Nullable Entity entity) {
      return entity instanceof ServerPlayer player && sasrir.level() instanceof ServerLevel level && record(level).fighters.contains(player.getUUID());
   }

   public static boolean canHurt(SasrirEntity sasrir, @Nullable Entity attacker) {
      if (attacker != null && attacker != sasrir) {
         if (attacker instanceof ServerPlayer player && !player.isCreative()) {
            return isFighting(sasrir, player);
         } else {
            CourtFrame frame = ForsakenCourt.frame();
            return frame == null || ThroneRoom.contains(frame, attacker);
         }
      } else {
         return true;
      }
   }

   public static void onRespawn(ServerPlayer player) {
      record(player.serverLevel()).fighters.remove(player.getUUID());
      PASSAGE.remove(player.getUUID());
   }

   public static boolean mayPass(ServerPlayer player, CourtFrame frame) {
      if (!player.isCreative() && !isSlain(player.serverLevel())) {
         Vec3 to = ThroneRoom.dais(frame);
         player.teleportTo(player.serverLevel(), to.x, to.y, to.z, frame.yaw(true), player.getXRot());
         player.setDeltaMovement(Vec3.ZERO);
         tell(player, "barrier");
         player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5F, 0.5F);
         return false;
      } else {
         return true;
      }
   }

   public static void grantPassage(ServerPlayer player, ServerLevel to) {
      if (ForsakenLand.isIn(player.level()) && to != player.level()) {
         PASSAGE.add(player.getUUID());
      }
   }

   public static boolean mayLeave(ServerPlayer player, ResourceKey<Level> to) {
      if (PASSAGE.remove(player.getUUID())) {
         return true;
      } else if (to.equals(ForsakenLand.DIMENSION) || POCKETS.contains(to)) {
         return true;
      } else if (ForsakenCourt.frame() != null && !player.isCreative() && !player.isSpectator() && !isSlain(player.serverLevel())) {
         tell(player, "no_escape");
         return false;
      } else {
         return true;
      }
   }

   private static void tell(ServerPlayer player, String key) {
      player.connection
         .send(
            new ClientboundSetActionBarTextPacket(
               Component.translatable("lotmcraft.giant_kings_court." + key).withStyle(new ChatFormatting[]{ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC})
            )
         );
   }

   public static void onDefeated(SasrirEntity sasrir) {
      CourtFrame frame = ForsakenCourt.frame();
      if (frame != null && sasrir.isThroneBound() && sasrir.level() instanceof ServerLevel level) {
         SasrirEncounter.Record record = record(level);
         if (!record.slain) {
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
               player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 80, 30));
               player.connection
                  .send(
                     new ClientboundSetSubtitleTextPacket(
                        Component.translatable("lotmcraft.giant_kings_court.sasrir_fallen_subtitle")
                           .withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC})
                     )
                  );
               player.connection
                  .send(new ClientboundSetTitleTextPacket(Component.translatable("lotmcraft.giant_kings_court.sasrir_fallen").withStyle(ChatFormatting.GOLD)));
            }

            record.slain = true;
            record.guardian = null;
            record.setDirty();
            open(level, frame, record);
            ThroneRoom.breakBarrier(level, frame);
            level.playSound(null, sasrir.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.5F, 0.5F);
         }
      }
   }

   static final class Record extends SavedData {
      static final String NAME = "lotmcraft_sasrir";
      static final Factory<SasrirEncounter.Record> FACTORY = new Factory<SasrirEncounter.Record>(SasrirEncounter.Record::new, SasrirEncounter.Record::load, null);
      boolean slain;
      @Nullable
      UUID guardian;
      boolean sealed;
      final Set<UUID> fighters = new HashSet<>();
      int closing;

      static SasrirEncounter.Record get(ServerLevel overworld) {
         return (SasrirEncounter.Record)overworld.getDataStorage().computeIfAbsent(FACTORY, "lotmcraft_sasrir");
      }

      static SasrirEncounter.Record load(CompoundTag tag, Provider registries) {
         SasrirEncounter.Record record = new SasrirEncounter.Record();
         record.slain = tag.getBoolean("Slain") || !tag.getList("Defeated", 8).isEmpty();
         if (tag.hasUUID("Guardian")) {
            record.guardian = tag.getUUID("Guardian");
         }

         record.sealed = tag.getBoolean("Sealed");
         return record;
      }

      public CompoundTag save(CompoundTag tag, Provider registries) {
         tag.putBoolean("Slain", this.slain);
         if (this.guardian != null) {
            tag.putUUID("Guardian", this.guardian);
         }

         tag.putBoolean("Sealed", this.sealed);
         return tag;
      }
   }
}
