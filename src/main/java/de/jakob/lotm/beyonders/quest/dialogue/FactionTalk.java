package de.jakob.lotm.beyonders.quest.dialogue;

import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.npc.FactionNPCEntity;
import de.jakob.lotm.faction.Faction;
import de.jakob.lotm.faction.FactionData;
import de.jakob.lotm.faction.FactionManager;
import de.jakob.lotm.faction.FactionRank;
import de.jakob.lotm.faction.NpcFactionRules;
import de.jakob.lotm.faction.PlayerFactions;
import de.jakob.lotm.faction.mission.FactionMission;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

public final class FactionTalk {
   private static final int GREETINGS = 3;
   private static final int FACTION_CHAT = 3;

   private FactionTalk() {
   }

   private static String key(String suffix) {
      return "faction.lotmcraft.npc." + suffix;
   }

   @Nullable
   public static Faction factionOf(BeyonderNPCEntity npc) {
      return npc.isRogue() ? null : FactionManager.get(npc.getFactionId());
   }

   public static FactionRank rankOf(BeyonderNPCEntity npc) {
      return npc instanceof FactionNPCEntity f && f.leaderRank() != null ? f.leaderRank() : NpcFactionRules.rankOf(npc);
   }

   public static FactionTalk.Relation relation(ServerPlayer player, BeyonderNPCEntity npc, Faction faction) {
      FactionData data = PlayerFactions.get(player);
      if (data.isMemberOf(faction.id())) {
         int gap = data.getRank().ordinal() - rankOf(npc).ordinal();
         return gap >= 1 ? FactionTalk.Relation.SUPERIOR : (gap <= -2 ? FactionTalk.Relation.JUNIOR : FactionTalk.Relation.PEER);
      } else if (data.isMember() && FactionManager.areEnemies(faction.id(), data.getFaction())) {
         return FactionTalk.Relation.ENEMY;
      } else if (data.isMember() && FactionManager.areAllies(faction.id(), data.getFaction())) {
         return FactionTalk.Relation.ALLY;
      } else {
         return switch (data.getStanding(faction.id())) {
            case HONORED -> FactionTalk.Relation.HONORED;
            case FRIENDLY -> FactionTalk.Relation.FRIENDLY;
            case NEUTRAL -> FactionTalk.Relation.NEUTRAL;
            case DISLIKED -> FactionTalk.Relation.DISLIKED;
            case HOSTILE -> FactionTalk.Relation.HOSTILE;
         };
      }
   }

   public static void greet(ServerPlayer player, BeyonderNPCEntity npc, Faction faction, DialogueView view) {
      RandomSource random = player.getRandom();
      FactionData data = PlayerFactions.get(player);
      FactionTalk.Relation relation = relation(player, npc, faction);
      Component playerFaction = (Component)(data.isMember() && FactionManager.get(data.getFaction()) != null
         ? FactionManager.get(data.getFaction()).displayName()
         : Component.empty());
      Component playerTitle = (Component)(data.isMember() && FactionManager.get(data.getFaction()) != null
         ? FactionManager.get(data.getFaction()).rankTitle(data.getRank())
         : Component.empty());
      view.say(key("greet." + relation.key() + "." + random.nextInt(3)), playerTitle, faction.displayName(), playerFaction, player.getName());
      if (relation.sameFaction()) {
         sameFactionNews(player, npc, faction, data, view);
      } else if (relation == FactionTalk.Relation.NEUTRAL && !data.isMember() && npc instanceof FactionNPCEntity f && f.handlesFactionBusiness()) {
         view.say(key("greet.recruit"), faction.displayName());
      }

      if (relation.blesses() && random.nextInt(3) == 0) {
         view.say("faction.lotmcraft." + faction.id() + ".blessing");
      }
   }

   private static void sameFactionNews(ServerPlayer player, BeyonderNPCEntity npc, Faction faction, FactionData data, DialogueView view) {
      boolean business = npc instanceof FactionNPCEntity f && f.handlesFactionBusiness();
      boolean ready = data.getActiveMissions().stream().anyMatch(m -> m.ready(player));
      if (ready) {
         view.say(key(business ? "news.report_here" : "news.report_leader"));
      } else {
         PlayerFactions.PromotionCheck check = PlayerFactions.checkPromotion(player);
         if (check.ready()) {
            view.say(key(business ? "news.promotion_here" : "news.promotion_leader"), faction.rankTitle(check.next()));
         } else {
            FactionMission promotion = data.getActiveMissions().stream().filter(FactionMission::promotion).findFirst().orElse(null);
            if (promotion != null) {
               view.say(key("news.promotion_mission"), promotion.describe());
            }
         }
      }
   }

   @Nullable
   public static Component chat(ServerPlayer player, BeyonderNPCEntity npc, Faction faction) {
      FactionTalk.Relation relation = relation(player, npc, faction);
      RandomSource random = player.getRandom();
      switch (relation) {
         case DISLIKED:
         case ENEMY:
         case HOSTILE:
            return Component.translatable(key("chat." + relation.key() + "." + random.nextInt(2)), new Object[]{faction.displayName()});
         case FRIENDLY:
         case HONORED:
         default:
            return !relation.sameFaction() && relation != FactionTalk.Relation.ALLY && random.nextBoolean()
               ? null
               : Component.translatable("faction.lotmcraft." + faction.id() + ".chat." + random.nextInt(3));
      }
   }

   public static Component who(ServerPlayer player, BeyonderNPCEntity npc, Faction faction) {
      FactionTalk.Relation relation = relation(player, npc, faction);
      String name = NpcPersonality.name(npc);
      if (relation != FactionTalk.Relation.ENEMY && relation != FactionTalk.Relation.HOSTILE && relation != FactionTalk.Relation.DISLIKED) {
         return npc instanceof FactionNPCEntity f && f.leaderRank() != null
            ? Component.translatable(key("who.leader"), new Object[]{name, faction.rankTitle(f.leaderRank()), faction.displayName()})
            : Component.translatable(key(relation.sameFaction() ? "who.brother" : "who.member"), new Object[]{name, faction.displayName()});
      } else {
         return Component.translatable(key("who.cold"), new Object[]{faction.displayName()});
      }
   }

   public static enum Relation {
      ALLY,
      DISLIKED,
      ENEMY,
      FRIENDLY,
      HONORED,
      HOSTILE,
      JUNIOR,
      NEUTRAL,
      PEER,
      SUPERIOR;

      public String key() {
         return this.name().toLowerCase(Locale.ROOT);
      }

      public boolean sameFaction() {
         return this == SUPERIOR || this == PEER || this == JUNIOR;
      }

      public boolean blesses() {
         return this.sameFaction() || this == ALLY || this == HONORED || this == FRIENDLY;
      }
   }
}
