package de.jakob.lotm.beyonders.abilities.white_tower;

import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.darkness.ConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerFx;
import de.jakob.lotm.beyonders.abilities.white_tower.handlers.WhiteTowerUtil;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.handlers.PendingSelectionRequests;
import de.jakob.lotm.network.packets.toClient.OpenPlayerDivinationScreenPacket;
import de.jakob.lotm.util.data.PlayerInfo;
import de.jakob.lotm.util.data.PlayerSelectionWorkType;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class ProphecyAbility extends SelectableAbility {
   public static final String ID = "white_tower_prophecy_ability";
   public static final int SELF_TICKS = 400;
   public static final int CHARGES = 3;
   public static final int LOCATION_DELAY = 600;
   public static final int WATCH_TICKS = 1200;
   public static final int RANGE = 64;
   public static final double WARNING_RANGE = 24.0;
   public static final double DODGE_SPEED = 0.08;
   private static final Map<UUID, ProphecyAbility.Foresight> FORESIGHT = new HashMap<>();
   private static final Map<UUID, ProphecyAbility.Watch> WATCHED = new HashMap<>();

   public ProphecyAbility(String id) {
      super(id, 30.0F);
      this.canBeUsedByNPC = false;
      this.canBeCopied = false;
      this.canBeShared = false;
      this.canBeUsedInArtifact = false;
      this.canBeUsedInCharm = false;
      this.hasOptimalDistance = false;
   }

   @Override
   public Map<String, Integer> getRequirements() {
      return new HashMap<>(Map.of("white_tower", 4));
   }

   @Override
   protected float getSpiritualityCost() {
      return 250.0F;
   }

   @Override
   protected String[] getAllAbilityNames() {
      return new String[]{"ability.lotmcraft.prophecy.self", "ability.lotmcraft.prophecy.target"};
   }

   @Override
   protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         if (selectedAbility == 0) {
            foresee(serverLevel, player);
         } else {
            prophesy(serverLevel, player);
         }
      }
   }

   private static void foresee(ServerLevel level, ServerPlayer player) {
      FORESIGHT.put(player.getUUID(), new ProphecyAbility.Foresight(level.getGameTime() + 400L, 3));
      WhiteTowerFx.on(player, 96, 44, 0.0F, 0.0F);
      level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6F, 1.8F);
      AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.prophecy.foresight", new Object[]{20, 3}).withColor(9219583));
   }

   private static void prophesy(ServerLevel level, ServerPlayer player) {
      List<PlayerInfo> players = new ArrayList<>();

      for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
         if (other != player) {
            players.add(new PlayerInfo(other.getUUID(), other.getGameProfile().getName()));
         }
      }

      if (players.isEmpty()) {
         AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.prophecy.no_target").withStyle(ChatFormatting.GRAY));
      } else {
         PendingSelectionRequests.arm(player, "prophecy", 2400, players.stream().map(info -> info.uuid().toString()).toList());
         PacketHandler.sendToPlayer(player, new OpenPlayerDivinationScreenPacket(players, PlayerSelectionWorkType.PROPHECY));
      }
   }

   public static void select(ServerPlayer player, UUID targetId) {
      if (WhiteTowerUtil.isWhiteTower(player, 4)) {
         ServerPlayer target = player.server.getPlayerList().getPlayer(targetId);
         if (target != null) {
            ServerLevel level = player.serverLevel();
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 0.7F);
            if (!ConcealmentAbility.veiled(player, target) && !ConcealmentAbility.shrouded(target)) {
               WATCHED.put(target.getUUID(), new ProphecyAbility.Watch(player.getUUID(), level.getGameTime() + 1200L));
               player.sendSystemMessage(Component.translatable("ability.lotmcraft.prophecy.cast", new Object[]{target.getDisplayName(), 30}).withColor(9219583));
               UUID casterId = player.getUUID();
               ServerScheduler.scheduleDelayed(
                  600,
                  () -> {
                     ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                     if (caster != null) {
                        LivingEntity seen = null;

                        for (ServerLevel world : level.getServer().getAllLevels()) {
                           if (world.getEntity(targetId) instanceof LivingEntity living) {
                              seen = living;
                              break;
                           }
                        }

                        if (seen != null && seen.isAlive()) {
                           Vec3 pos = seen.position();
                           caster.sendSystemMessage(
                              Component.translatable(
                                    "ability.lotmcraft.prophecy.location",
                                    new Object[]{
                                       seen.getDisplayName(),
                                       Math.round(pos.x),
                                       Math.round(pos.y),
                                       Math.round(pos.z),
                                       seen.level().dimension().location().toString()
                                    }
                                 )
                                 .withColor(9219583)
                           );
                           if (seen.level() == caster.level()) {
                              WhiteTowerFx.atFor(caster, pos, 96, 200, 0.0F, 1.0F);
                           }
                        } else {
                           caster.sendSystemMessage(Component.translatable("ability.lotmcraft.prophecy.lost").withStyle(ChatFormatting.GRAY));
                        }
                     }
                  }
               );
            } else {
               player.sendSystemMessage(
                  Component.translatable("ability.lotmcraft.prophecy.vague", new Object[]{target.getDisplayName()}).withStyle(ChatFormatting.GRAY)
               );
            }
         }
      }
   }

   public static boolean foreseeing(LivingEntity entity) {
      ProphecyAbility.Foresight foresight = FORESIGHT.get(entity.getUUID());
      return foresight != null && foresight.until() > entity.level().getGameTime() && foresight.charges() > 0;
   }

   @SubscribeEvent
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity entity = event.getEntity();
      if (!entity.level().isClientSide && foreseeing(entity) && event.getSource().getEntity() != null) {
         Vec3 motion = entity.getDeltaMovement();
         if (!(motion.horizontalDistance() < 0.08) || !entity.onGround()) {
            ProphecyAbility.Foresight foresight = FORESIGHT.get(entity.getUUID());
            FORESIGHT.put(entity.getUUID(), new ProphecyAbility.Foresight(foresight.until(), foresight.charges() - 1));
            event.setCanceled(true);
            if (entity.level() instanceof ServerLevel level) {
               WhiteTowerFx.flare(level, WhiteTowerFx.chest(entity), 0.9F, 0);
               level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.6F);
            }

            AbilityUtil.sendActionBar(
               entity, Component.translatable("ability.lotmcraft.prophecy.dodged", new Object[]{foresight.charges() - 1}).withColor(9219583)
            );
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 5 == 0 && foreseeing(player)) {
         for (LivingEntity other : AbilityUtil.getNearbyEntities(player, player.serverLevel(), player.position(), 24.0)) {
            boolean aiming = other instanceof Mob mob
               ? mob.getTarget() == player
               : other.getLookAngle().dot(player.getEyePosition().subtract(other.getEyePosition()).normalize()) > 0.97;
            if (aiming) {
               other.addEffect(new MobEffectInstance(MobEffects.GLOWING, 10, 0, false, false));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onAbilityUsed(AbilityUsedEvent event) {
      LivingEntity user = event.getEntity();
      if (user != null) {
         ProphecyAbility.Watch watch = WATCHED.get(user.getUUID());
         if (watch != null) {
            WATCHED.remove(user.getUUID());
            if (watch.until() >= event.getLevel().getGameTime()) {
               ServerPlayer caster = event.getLevel().getServer().getPlayerList().getPlayer(watch.caster());
               if (caster != null) {
                  caster.sendSystemMessage(
                     Component.translatable("ability.lotmcraft.prophecy.next_ability", new Object[]{user.getDisplayName(), event.getAbility().getName()})
                        .withColor(9219583)
                  );
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      FORESIGHT.clear();
      WATCHED.clear();
   }

   private record Foresight(long until, int charges) {
   }

   private record Watch(UUID caster, long until) {
   }
}
