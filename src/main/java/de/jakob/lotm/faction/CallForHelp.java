package de.jakob.lotm.faction;

import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class CallForHelp {
   public static final FactionRank MIN_RANK = FactionRank.OFFICER;
   private static final String HELPER = "lotm_faction_helper_until";
   private static final String OWNER = "lotm_faction_helper_owner";
   private static final int FIGHT_MEMORY = 300;
   private static final double FIGHT_RANGE = 40.0;
   private static final List<BeyonderNPCEntity> HELPERS = new ArrayList<>();

   private CallForHelp() {
   }

   private static String key(String suffix) {
      return "faction.lotmcraft.help." + suffix;
   }

   public static boolean isHelper(BeyonderNPCEntity npc) {
      return npc.getPersistentData().contains("lotm_faction_helper_until");
   }

   public static void call(ServerPlayer player) {
      FactionData data = PlayerFactions.get(player);
      Faction faction = PlayerFactions.factionOf(player);
      if (faction != null && data.getRank().atLeast(MIN_RANK)) {
         long now = player.level().getGameTime();
         if (now < data.getHelpReadyAt()) {
            long seconds = (data.getHelpReadyAt() - now) / 20L;
            player.displayClientMessage(
               Component.translatable(key("cooldown"), new Object[]{seconds / 60L, String.format("%02d", seconds % 60L)}).withStyle(ChatFormatting.RED), true
            );
         } else {
            LivingEntity enemy = currentEnemy(player);
            if (enemy == null) {
               player.displayClientMessage(Component.translatable(key("no_fight")).withStyle(ChatFormatting.RED), true);
            } else {
               ServerLevel level = player.serverLevel();
               List<String> pathways = faction.pathways().stream().filter(BeyonderData.implementedPathways::contains).toList();
               if (!pathways.isEmpty()) {
                  int count = switch (data.getRank()) {
                     case OFFICER -> 2;
                     case SENIOR -> 3;
                     default -> 4;
                  };

                  int strongest = switch (data.getRank()) {
                     case OFFICER -> 7;
                     case SENIOR -> 6;
                     case SAINT -> 5;
                     default -> 4;
                  };
                  int summoned = 0;

                  for (int i = 0; i < count; i++) {
                     String pathway = pathways.get(player.getRandom().nextInt(pathways.size()));
                     int sequence = Math.max(strongest + player.getRandom().nextInt(2), BeyonderData.getHighestImplementedSequence(pathway));
                     BeyonderNPCEntity helper = new BeyonderNPCEntity(
                        (EntityType<? extends PathfinderMob>)ModEntities.BEYONDER_NPC.get(), level, false, "?random", pathway, sequence, false, false
                     );
                     BlockPos pos = spotNear(level, player.blockPosition(), player.getRandom());
                     helper.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getRandom().nextFloat() * 360.0F, 0.0F);
                     helper.setFactionId(faction.id());
                     CompoundTag tag = helper.getPersistentData();
                     tag.putLong("lotm_faction_helper_until", now + 1200L);
                     tag.putUUID("lotm_faction_helper_owner", player.getUUID());
                     if (level.addFreshEntity(helper)) {
                        helper.setTarget(enemy);
                        summoned++;
                     }
                  }

                  if (summoned != 0) {
                     data.setHelpReadyAt(now + 12000L);
                     PlayerFactions.sync(player);
                     level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.7F, 1.3F);
                     player.displayClientMessage(
                        Component.translatable(key("answered"), new Object[]{faction.displayName()}).withStyle(ChatFormatting.GOLD), true
                     );
                  }
               }
            }
         }
      } else {
         player.displayClientMessage(Component.translatable(key("rank")).withStyle(ChatFormatting.RED), true);
      }
   }

   @Nullable
   private static LivingEntity currentEnemy(Player player) {
      LivingEntity attacker = player.getLastHurtByMob();
      if (valid(player, attacker) && player.tickCount - player.getLastHurtByMobTimestamp() < 300) {
         return attacker;
      } else {
         LivingEntity victim = player.getLastHurtMob();
         return valid(player, victim) && player.tickCount - player.getLastHurtMobTimestamp() < 300 ? victim : null;
      }
   }

   private static boolean valid(Player player, @Nullable LivingEntity entity) {
      return entity != null && entity.isAlive() && entity != player && entity.level() == player.level() && entity.distanceToSqr(player) < 1600.0;
   }

   private static BlockPos spotNear(ServerLevel level, BlockPos center, RandomSource random) {
      for (int attempt = 0; attempt < 10; attempt++) {
         int x = center.getX() + Mth.nextInt(random, -5, 5);
         int z = center.getZ() + Mth.nextInt(random, -5, 5);
         if (StructureLookup.isLoaded(level, new BlockPos(x, center.getY(), z))) {
            for (int dy = 3; dy >= -3; dy--) {
               BlockPos pos = new BlockPos(x, center.getY() + dy, z);
               if (FactionGarrisons.standable(level, pos)) {
                  return pos;
               }
            }
         }
      }

      return center;
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent event) {
      if (event.getLevel().isClientSide() || !(event.getEntity() instanceof BeyonderNPCEntity npc) || !isHelper(npc)) {
         return;
      }
      if (!HELPERS.contains(npc)) {
         HELPERS.add(npc);
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      if (!HELPERS.isEmpty() && event.getServer().getTickCount() % 20 == 0) {
         HELPERS.removeIf(npc -> {
            if (!(!npc.isRemoved() && npc.level() instanceof ServerLevel level)) {
               return true;
            } else if (level.getGameTime() >= npc.getPersistentData().getLong("lotm_faction_helper_until")) {
               npc.discard();
               return true;
            } else {
               Player owner = owner(npc);
               if (owner != null) {
                  followOwner(npc, owner);
               }

               return false;
            }
         });
      }
   }

   private static void followOwner(BeyonderNPCEntity npc, Player owner) {
      LivingEntity target = npc.getTarget();
      if (target == null || !target.isAlive()) {
         LivingEntity enemy = currentEnemy(owner);
         if (enemy != null && !(enemy instanceof BeyonderNPCEntity other && isHelper(other))) {
            npc.setTarget(enemy);
         }
      }

      if (npc.getTarget() == null && npc.distanceToSqr(owner) > 100.0) {
         npc.getNavigation().moveTo(owner, 1.1);
      }
   }

   @Nullable
   private static Player owner(BeyonderNPCEntity npc) {
      CompoundTag tag = npc.getPersistentData();
      if (!tag.hasUUID("lotm_faction_helper_owner")) {
         return null;
      } else {
         UUID id = tag.getUUID("lotm_faction_helper_owner");
         Player player = npc.level().getPlayerByUUID(id);
         return player != null && player.isAlive() ? player : null;
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      if (!(event.getEntity() instanceof BeyonderNPCEntity npc) || npc.level().isClientSide || !isHelper(npc)) {
         return;
      }
      if (event.getSource().getEntity() instanceof Player player
         && npc.getPersistentData().hasUUID("lotm_faction_helper_owner")
         && npc.getPersistentData().getUUID("lotm_faction_helper_owner").equals(player.getUUID())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onDrops(LivingDropsEvent event) {
      if (event.getEntity() instanceof BeyonderNPCEntity npc && isHelper(npc)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onExperience(LivingExperienceDropEvent event) {
      if (event.getEntity() instanceof BeyonderNPCEntity npc && isHelper(npc)) {
         event.setCanceled(true);
      }
   }
}
