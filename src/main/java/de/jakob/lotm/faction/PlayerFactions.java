package de.jakob.lotm.faction;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class PlayerFactions {
   private PlayerFactions() {
   }

   public static FactionData get(Player player) {
      return (FactionData)player.getData(ModAttachments.FACTION_DATA);
   }

   @Nullable
   public static Faction factionOf(Player player) {
      return FactionManager.get(get(player).getFaction());
   }

   static void sync(ServerPlayer player) {
      player.syncData(ModAttachments.FACTION_DATA);
   }

   private static String key(String suffix) {
      return "faction.lotmcraft." + suffix;
   }

   public static PlayerFactions.JoinResult join(ServerPlayer player, String factionId) {
      Faction faction = FactionManager.get(factionId);
      if (faction == null) {
         return PlayerFactions.JoinResult.UNKNOWN_FACTION;
      } else {
         FactionData data = get(player);
         if (data.isMember()) {
            return PlayerFactions.JoinResult.ALREADY_MEMBER;
         } else if (data.getReputation(factionId) < 0) {
            return PlayerFactions.JoinResult.REPUTATION_TOO_LOW;
         } else {
            data.setMembership(factionId, System.currentTimeMillis());
            sync(player);
            player.sendSystemMessage(Component.translatable(key("joined"), new Object[]{faction.displayName()}).withStyle(ChatFormatting.GOLD));
            return PlayerFactions.JoinResult.JOINED;
         }
      }
   }

   public static void leave(ServerPlayer player) {
      FactionData data = get(player);
      if (data.isMember()) {
         data.clearMembership();
         sync(player);
      }
   }

   private static void expel(ServerPlayer player, String factionId) {
      Faction faction = FactionManager.get(factionId);
      get(player).clearMembership();
      player.sendSystemMessage(
         Component.translatable(key("expelled"), new Object[]{faction != null ? faction.displayName() : Component.literal(factionId)})
            .withStyle(ChatFormatting.RED)
      );
   }

   public static void changeReputation(ServerPlayer player, String factionId, int delta) {
      setReputation(player, factionId, get(player).getReputation(factionId) + delta);
   }

   public static void setReputation(ServerPlayer player, String factionId, int value) {
      FactionData data = get(player);
      data.setReputation(factionId, Mth.clamp(value, -1000, 1000));
      if (data.isMemberOf(factionId) && data.getStanding(factionId).ordinal() <= Standing.DISLIKED.ordinal()) {
         expel(player, factionId);
      }

      sync(player);
   }

   public static void changeReputationWithRipple(ServerPlayer player, String factionId, int delta, int enemyDelta) {
      changeReputation(player, factionId, delta);

      for (String enemy : FactionManager.enemiesOf(factionId)) {
         changeReputation(player, enemy, enemyDelta);
      }
   }

   public static void onMemberKilled(ServerPlayer killer, String factionId) {
      if (FactionManager.get(factionId) != null) {
         changeReputationWithRipple(killer, factionId, -25, 10);
      }
   }

   public static void completeMission(ServerPlayer player, int points) {
      FactionData data = get(player);
      if (data.isMember()) {
         String factionId = data.getFaction();
         data.addMission();
         data.addPoints(points);
         changeReputationWithRipple(player, factionId, 20, -5);
      }
   }

   public static void addPoints(ServerPlayer player, int amount) {
      FactionData data = get(player);
      if (data.isMember()) {
         data.addPoints(amount);
         sync(player);
      }
   }

   public static void setMissionsCompleted(ServerPlayer player, int missions) {
      get(player).setMissionsCompleted(missions);
      sync(player);
   }

   public static void setPromotionMissionDone(ServerPlayer player, boolean done) {
      get(player).setPromotionMissionDone(done);
      sync(player);
   }

   public static PlayerFactions.PromotionCheck checkPromotion(Player player) {
      FactionData data = get(player);
      FactionRank next = data.isMember() ? data.getRank().next() : null;
      if (next == null) {
         return new PlayerFactions.PromotionCheck(null, false, false, false, false);
      } else {
         boolean sequence = BeyonderData.isBeyonder(player) && BeyonderData.getSequence(player) <= next.maxSequence();
         return new PlayerFactions.PromotionCheck(
            next,
            data.getMissionsCompleted() >= next.requiredMissions(),
            data.getTotalPointsEarned() >= next.requiredPoints(),
            sequence,
            !next.needsPromotionMission() || data.isPromotionMissionDone()
         );
      }
   }

   public static boolean tryPromote(ServerPlayer player) {
      PlayerFactions.PromotionCheck check = checkPromotion(player);
      if (!check.ready()) {
         return false;
      } else {
         setRank(player, check.next());
         return true;
      }
   }

   public static void setRank(ServerPlayer player, FactionRank rank) {
      FactionData data = get(player);
      if (data.isMember()) {
         data.setRank(rank);
         sync(player);
         Faction faction = FactionManager.get(data.getFaction());
         if (faction != null) {
            player.sendSystemMessage(
               Component.translatable(key("rank_set"), new Object[]{faction.rankTitle(rank), faction.displayName()}).withStyle(ChatFormatting.GOLD)
            );
         }
      }
   }

   public static enum JoinResult {
      JOINED,
      UNKNOWN_FACTION,
      ALREADY_MEMBER,
      REPUTATION_TOO_LOW;
   }

   public record PromotionCheck(@Nullable FactionRank next, boolean missions, boolean points, boolean sequence, boolean promotionMission) {
      public boolean ready() {
         return this.next != null && this.missions && this.points && this.sequence && this.promotionMission;
      }
   }
}
