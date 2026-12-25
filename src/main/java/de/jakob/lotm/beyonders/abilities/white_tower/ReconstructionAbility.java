package de.jakob.lotm.beyonders.abilities.white_tower;

import com.mojang.authlib.GameProfile;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.ReconstructionTracker;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.TraceTracker;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway.CycleOfFateEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenReconstructionPacket;
import de.jakob.lotm.network.packets.toClient.ReconstructionFramesPacket;
import de.jakob.lotm.network.packets.toClient.ReconstructionPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ReconstructionAbility extends Ability {
   public static final String ID = "reconstruction_ability";
   public static final double RADIUS = 24.0;
   public static final int MAX_GHOSTS = 256;
   public static final int MAX_MARKS = 2048;
   public static final int MINUTE = 1200;
   public static final int MIN_WINDOW = 200;
   public static final int BATCH = 16000;
   public static final int MAX_EFFECTS = 1024;
   private static final Set<UUID> PENDING = new HashSet<>();
   private static final Map<UUID, Integer> CHOSEN = new HashMap<>();
   private static final Map<UUID, ReconstructionAbility.View> SHOWN = new HashMap<>();
   private static final Map<UUID, ReconstructionAbility.Aim> AIMED = new HashMap<>();

   public ReconstructionAbility(String id) {
      super(id, 30.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
      this.isHoldable(40, new int[0]);
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 7));
   }

   @Override
   protected float getSpiritualityCost() {
      return 30.0F;
   }

   public static int window(int sequence) {
      return sequence <= 0 ? 1728000 : (int)Math.round(Math.pow(48.0, (8 - Math.max(0, sequence)) / 8.0) * 1200.0);
   }

   @Override
   public void useAbility(
      ServerLevel serverLevel, LivingEntity entity, boolean consumeSpirituality, boolean hasToHaveAbility, boolean hasToMeetRequirements, boolean isCopied
   ) {
      if (!(entity instanceof ServerPlayer player && !CHOSEN.containsKey(player.getUUID()))) {
         super.useAbility(serverLevel, entity, consumeSpirituality, hasToHaveAbility, hasToMeetRequirements, isCopied);
      } else if (this.canUse(player, hasToHaveAbility, consumeSpirituality, isCopied) || !hasToMeetRequirements) {
         PENDING.add(player.getUUID());
         PacketHandler.sendToPlayer(player, new OpenReconstructionPacket(window(BeyonderData.getSequence(player))));
      }
   }

   public void start(ServerPlayer player, int ticks) {
      if (PENDING.remove(player.getUUID())) {
         CHOSEN.put(player.getUUID(), Mth.clamp(ticks, 200, window(BeyonderData.getSequence(player))));

         try {
            this.useAbility(player.serverLevel(), player);
         } finally {
            CHOSEN.remove(player.getUUID());
         }
      }
   }

   public static void aim(ServerPlayer player, UUID ghost, int time) {
      ReconstructionAbility.View view = SHOWN.get(player.getUUID());
      if (ghost != null && view != null && view.ghosts().contains(ghost)) {
         AIMED.put(player.getUUID(), new ReconstructionAbility.Aim(ghost, view.from() + Math.max(0, time)));
      } else {
         AIMED.remove(player.getUUID());
      }
   }

   public static ReconstructionAbility.Aim aimed(ServerPlayer player) {
      return AIMED.get(player.getUUID());
   }

   @Override
   public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      WhiteTowerFx.hold(entity, ticks, holdTime, 92, 0.0F);
   }

   @Override
   public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
      WhiteTowerFx.endHold(entity);
   }

   @Override
   public void onAbilityUse(Level level, LivingEntity entity) {
      WhiteTowerFx.endHold(entity);
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         if (!ConcealmentAbility.shrouded(player) && !CycleOfFateEntity.covers(serverLevel, player.blockPosition())) {
            MinecraftServer server = serverLevel.getServer();
            long now = TraceTracker.now(server);
            int duration = CHOSEN.getOrDefault(player.getUUID(), window(BeyonderData.getSequence(player)));
            long from = now - duration;
            Vec3 center = player.position();
            WhiteTowerFx.at(serverLevel, center, 92, 60, 24.0F, 1.0F);
            Map<UUID, List<ReconstructionPacket.Frame>> frames = new LinkedHashMap<>();
            Map<UUID, ReconstructionTracker.Snapshot> first = new HashMap<>();

            for (ReconstructionTracker.Snapshot snapshot : ReconstructionTracker.snapshots(serverLevel.dimension(), center, 24.0, from)) {
               if (frames.containsKey(snapshot.uuid()) || frames.size() < 256 || snapshot.player()) {
                  first.putIfAbsent(snapshot.uuid(), snapshot);
                  frames.computeIfAbsent(snapshot.uuid(), uuid -> new ArrayList<>())
                     .add(
                        new ReconstructionPacket.Frame(
                           (int)(snapshot.time() - from),
                           snapshot.x(),
                           snapshot.y(),
                           snapshot.z(),
                           snapshot.yaw(),
                           snapshot.head(),
                           snapshot.body(),
                           snapshot.pitch()
                        )
                     );
               }
            }

            SHOWN.put(player.getUUID(), new ReconstructionAbility.View(from, new HashSet<>(frames.keySet())));
            AIMED.remove(player.getUUID());
            List<List<ReconstructionPacket.Ghost>> batches = new ArrayList<>();
            List<ReconstructionPacket.Ghost> batch = new ArrayList<>();
            int size = 0;

            for (Entry<UUID, List<ReconstructionPacket.Frame>> entry : frames.entrySet()) {
               if (!batch.isEmpty() && size + entry.getValue().size() > 16000) {
                  batches.add(batch);
                  batch = new ArrayList<>();
                  size = 0;
               }

               ReconstructionTracker.Snapshot snapshotx = first.get(entry.getKey());
               batch.add(
                  new ReconstructionPacket.Ghost(
                     entry.getKey(),
                     snapshotx.type(),
                     snapshotx.name(),
                     snapshotx.player(),
                     snapshotx.ability(),
                     snapshotx.ability() ? ReconstructionTracker.data(entry.getKey()) : List.of(),
                     entry.getValue()
                  )
               );
               size += entry.getValue().size();
            }

            batches.add(batch);
            Map<UUID, String> names = new HashMap<>();
            List<ReconstructionPacket.Mark> blocks = new ArrayList<>();

            for (TraceTracker.BlockTrace trace : TraceTracker.near(serverLevel.dimension(), center, 24.0, from, 2048)) {
               blocks.add(
                  new ReconstructionPacket.Mark(
                     trace.pos(), trace.kind(), (int)(trace.time() - from), names.computeIfAbsent(trace.who(), uuid -> nameOf(server, uuid))
                  )
               );
            }

            List<ReconstructionPacket.Cast> casts = new ArrayList<>();
            int analyzed = 0;

            for (ReconstructionTracker.Cast cast : ReconstructionTracker.casts(serverLevel.dimension(), center, 24.0, from)) {
               casts.add(
                  new ReconstructionPacket.Cast(
                     cast.pos.x, cast.pos.y, cast.pos.z, cast.ability, WhiteTowerUtil.pathwayColor(cast.pathway), (int)(cast.time - from), cast.name
                  )
               );
               if (!cast.who.equals(player.getUUID())
                  && cast.analyzedBy.add(player.getUUID())
                  && WhiteTowerUtil.analyze(player, cast.ability, cast.pathway, cast.sequence) > 0.0F) {
                  analyzed++;
               }
            }

            List<ReconstructionPacket.Hit> hits = new ArrayList<>();

            for (ReconstructionTracker.Hit hit : ReconstructionTracker.hits(serverLevel.dimension(), center, 24.0, from)) {
               hits.add(
                  new ReconstructionPacket.Hit((int)(hit.time() - from), hit.attacker(), hit.victim(), hit.pos().x, hit.pos().y, hit.pos().z, hit.amount())
               );
            }

            List<ReconstructionPacket.Death> deaths = new ArrayList<>();

            for (ReconstructionTracker.Death death : ReconstructionTracker.deaths(serverLevel.dimension(), center, 24.0, from)) {
               deaths.add(
                  new ReconstructionPacket.Death((int)(death.time() - from), death.victim(), death.pos().x, death.pos().y, death.pos().z, death.message())
               );
            }

            List<ReconstructionPacket.Fx> effects = new ArrayList<>();

            for (ReconstructionTracker.Fx fx : ReconstructionTracker.effects(serverLevel.dimension(), center, 40.0, from)) {
               if (effects.size() >= 1024) {
                  break;
               }

               effects.add(new ReconstructionPacket.Fx((int)(fx.time() - from), fx.packet()));
            }

            PacketHandler.sendToPlayer(
               player, new ReconstructionPacket(center.x, center.y, center.z, 24.0, duration, batches.getFirst(), blocks, casts, hits, deaths, effects)
            );

            for (int i = 1; i < batches.size(); i++) {
               PacketHandler.sendToPlayer(player, new ReconstructionFramesPacket(center.x, center.y, center.z, batches.get(i)));
            }

            serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5F, 0.6F);
            if (analyzed == 0) {
               AbilityUtil.sendActionBar(
                  player,
                  Component.translatable("ability.lotmcraft.reconstruction.done", new Object[]{frames.size(), blocks.size(), casts.size()}).withColor(9219583)
               );
            }
         } else {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.reconstruction.blocked").withStyle(ChatFormatting.DARK_GRAY));
         }
      }
   }

   private static String nameOf(MinecraftServer server, UUID uuid) {
      ServerPlayer online = server.getPlayerList().getPlayer(uuid);
      if (online != null) {
         return online.getGameProfile().getName();
      } else {
         return server.getProfileCache() == null ? "?" : server.getProfileCache().get(uuid).<String>map(GameProfile::getName).orElse("?");
      }
   }

   public record Aim(UUID ghost, long time) {
   }

   private record View(long from, Set<UUID> ghosts) {
   }
}
