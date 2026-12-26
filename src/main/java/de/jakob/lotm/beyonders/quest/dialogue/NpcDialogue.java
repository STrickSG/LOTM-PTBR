package de.jakob.lotm.beyonders.quest.dialogue;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.QuestComponent;
import de.jakob.lotm.beyonders.quest.Quest;
import de.jakob.lotm.beyonders.quest.QuestHelper;
import de.jakob.lotm.beyonders.quest.QuestManager;
import de.jakob.lotm.beyonders.quest.QuestRegistry;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.npc.FactionNPCEntity;
import de.jakob.lotm.faction.ActingLessons;
import de.jakob.lotm.faction.Faction;
import de.jakob.lotm.faction.FactionData;
import de.jakob.lotm.faction.FactionManager;
import de.jakob.lotm.faction.FactionMissions;
import de.jakob.lotm.faction.FactionRank;
import de.jakob.lotm.faction.PlayerFactions;
import de.jakob.lotm.faction.shop.ShopKeeper;
import de.jakob.lotm.faction.shop.ShopService;
import de.jakob.lotm.gui.custom.trades.BeyonderTradeMenu;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenNpcDialoguePacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

public final class NpcDialogue {
   private static final double MAX_DISTANCE_SQR = 100.0;
   private static final String MET_KEY = "lotm_met_players";
   private static final int GREETINGS = 4;
   private static final int GREETINGS_AGAIN = 3;
   private static final int TEMPER_CHAT = 4;
   private static final int COMMON_CHAT = 12;

   private NpcDialogue() {
   }

   public static boolean open(ServerPlayer player, LivingEntity npc) {
      DialogueView view = questTakeOver(player, npc);
      if (view == null) {
         if (QuestHelper.isQuestNpc(npc)) {
            view = new DialogueView(speaker(npc));
            view.say("lotm.npc.stranger." + player.getRandom().nextInt(3));
            view.option(DialogueOption.leave());
         } else {
            if (!(npc instanceof BeyonderNPCEntity beyonder)) {
               return false;
            }

            view = greeting(player, beyonder);
         }
      }

      faceAndHalt(npc, player);
      send(player, npc, view);
      return true;
   }

   public static void choose(ServerPlayer player, int npcId, String optionId) {
      Entity entity = player.level().getEntity(npcId);
      if (!(entity instanceof LivingEntity npc) || !npc.isAlive() || player.distanceToSqr(npc) > 100.0) {
         return;
      }

      if (npc instanceof BeyonderNPCEntity beyonder && !beyonder.canConverse() && !QuestHelper.isQuestNpc(npc)) {
         return;
      }

      faceAndHalt(npc, player);

      if (optionId.startsWith("q:")) {
         String rest = optionId.substring(2);
         int sep = rest.indexOf(':');
         if (sep < 0) return;
         String questId = rest.substring(0, sep);
         String node = rest.substring(sep + 1);
         Quest quest = QuestRegistry.getQuest(questId);
         QuestComponent component = player.getData(ModAttachments.QUEST_COMPONENT);

         if (quest == null || !component.getQuestProgress().containsKey(questId) && !node.startsWith("offer")) return;
         DialogueView view = quest.onDialogue(player, npc, node);
         if (view != null) send(player, npc, view);
         return;
      }

      if (!(npc instanceof BeyonderNPCEntity beyonder)) return;

      if (optionId.startsWith("acting_buy:")) {
         DialogueView view = ActingLessons.buy(player, beyonder,
               optionId.substring("acting_buy:".length()));
         if (view != null) send(player, npc, view);
         return;
      }

      DialogueView view = switch (optionId) {
         case "who" -> who(player, beyonder);
         case "chat" -> chat(player, beyonder);
         case "rumour" -> rumour(player, beyonder);
         case "work" -> work(player, beyonder);
         case "details" -> {
            if (!beyonder.getQuestId().isEmpty()) {
               QuestManager.openQuestDialog(player, beyonder.getQuestId(), beyonder.getId());
            }

            yield null;
         }
         case "trade" -> {
            if (beyonder.hasTrades()) {
               player.openMenu(
                  new SimpleMenuProvider(
                     (windowId, inv, p) -> new BeyonderTradeMenu(windowId, inv, beyonder.getId()),
                     Component.translatable("lotm.npc.trade_title", new Object[]{NpcPersonality.name(beyonder)})
                  ),
                  buf -> buf.writeVarInt(beyonder.getId())
               );
            }

            yield null;
         }
         case "shop" -> {
            ShopService.open(player, beyonder);
            yield null;
         }
         case "missions" -> {
            if (beyonder instanceof FactionNPCEntity f && f.handlesFactionBusiness()) {
               FactionMissions.open(player, FactionMissions.Source.npc(beyonder.getId()), FactionManager.get(beyonder.getFactionId()));
            }

            yield null;
         }
         case "acting_info" -> ActingLessons.menu(player, beyonder);
         case "join" -> join(player, beyonder);
         case "promote" -> promote(player, beyonder);
         case "faction_business" -> {
            DialogueView redirect = new DialogueView(speaker(beyonder));
            redirect.say("faction.lotmcraft.npc.ask_leader");
            rootOptions(redirect, player, beyonder);
            yield redirect;
         }
         case "back" -> {
            DialogueView back = new DialogueView(speaker(beyonder));
            back.say("lotm.npc.back." + player.getRandom().nextInt(3));
            rootOptions(back, player, beyonder);
            yield back;
         }
         default -> null;
      };
      if (view != null) {
         send(player, npc, view);
      }
   }

   private static DialogueView greeting(ServerPlayer player, BeyonderNPCEntity npc) {
      DialogueView view = new DialogueView(speaker(npc));
      NpcPersonality.Temper temper = NpcPersonality.temper(npc);
      RandomSource random = player.getRandom();
      Faction faction = FactionTalk.factionOf(npc);
      if (faction != null) {
         FactionTalk.greet(player, npc, faction, view);
         if (!hasMet(npc, player)) {
            remember(npc, player);
         }
      } else if (hasMet(npc, player)) {
         view.say("lotm.npc.greet.again." + temper.key() + "." + random.nextInt(3), player.getName());
      } else {
         view.say("lotm.npc.greet." + temper.key() + "." + random.nextInt(4));
         remember(npc, player);
      }

      if (!npc.getQuestId().isEmpty() && ((QuestComponent)player.getData(ModAttachments.QUEST_COMPONENT)).getQuestProgress().isEmpty()) {
         view.say("lotm.npc.greet.has_work." + temper.key());
      }

      rootOptions(view, player, npc);
      return view;
   }

   private static DialogueView join(ServerPlayer player, BeyonderNPCEntity npc) {
      DialogueView view = new DialogueView(speaker(npc));
      Faction faction = FactionManager.get(npc.getFactionId());
      if (faction != null && npc instanceof FactionNPCEntity f && f.handlesFactionBusiness()) {
         switch (PlayerFactions.join(player, faction.id())) {
            case JOINED:
               view.say("faction.lotmcraft.npc.joined", faction.displayName(), faction.rankTitle(FactionRank.INFORMANT));
               break;
            case REPUTATION_TOO_LOW:
               view.say("faction.lotmcraft.npc.join_refused", faction.displayName());
               break;
            case ALREADY_MEMBER:
               view.say("faction.lotmcraft.npc.already_member");
               break;
            case UNKNOWN_FACTION:
               return null;
         }

         rootOptions(view, player, npc);
         return view;
      } else {
         return null;
      }
   }

   private static DialogueView promote(ServerPlayer player, BeyonderNPCEntity npc) {
      DialogueView view = new DialogueView(speaker(npc));
      Faction faction = FactionManager.get(npc.getFactionId());
      FactionData data = PlayerFactions.get(player);
      if (faction != null && data.isMemberOf(faction.id())) {
         if (npc instanceof FactionNPCEntity f && f.handlesFactionBusiness()) {
            PlayerFactions.PromotionCheck check = PlayerFactions.checkPromotion(player);
            FactionRank next = check.next();
            if (next == null) {
               view.say("faction.lotmcraft.npc.promotion_top");
            } else if (PlayerFactions.tryPromote(player)) {
               view.say("faction.lotmcraft.npc.promoted", faction.rankTitle(next));
            } else {
               view.say("faction.lotmcraft.npc.promotion_not_ready", faction.rankTitle(next));
               if (!check.missions()) {
                  view.narrate("faction.lotmcraft.npc.need_missions", data.getMissionsCompleted(), next.requiredMissions());
               }

               if (!check.points()) {
                  view.narrate("faction.lotmcraft.npc.need_points", data.getTotalPointsEarned(), next.requiredPoints());
               }

               if (!check.sequence()) {
                  view.narrate("faction.lotmcraft.npc.need_sequence", next.maxSequence());
               }

               if (!check.promotionMission()) {
                  view.narrate("faction.lotmcraft.npc.need_promotion_mission");
               }
            }

            rootOptions(view, player, npc);
            return view;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static DialogueView who(ServerPlayer player, BeyonderNPCEntity npc) {
      DialogueView view = new DialogueView(speaker(npc));
      NpcPersonality.Temper temper = NpcPersonality.temper(npc);
      Faction faction = FactionTalk.factionOf(npc);
      if (faction != null) {
         view.say(FactionTalk.who(player, npc, faction));
      } else {
         view.say("lotm.npc.who." + temper.key() + "." + NpcPersonality.variant(npc, 1, 2), NpcPersonality.name(npc));
      }

      rootOptions(view, player, npc);
      return view;
   }

   private static DialogueView chat(ServerPlayer player, BeyonderNPCEntity npc) {
      DialogueView view = new DialogueView(speaker(npc));
      Faction faction = FactionTalk.factionOf(npc);
      Component factionLine = faction != null ? FactionTalk.chat(player, npc, faction) : null;
      if (factionLine != null) {
         view.say(factionLine);
         rootOptions(view, player, npc);
         return view;
      } else {
         CompoundTag data = npc.getPersistentData();
         int total = 16;
         int next = Math.floorMod(data.contains("lotm_chat") ? data.getInt("lotm_chat") : NpcPersonality.variant(npc, 4, total), total);
         view.say(next < 4 ? "lotm.npc.chat." + NpcPersonality.temper(npc).key() + "." + next : "lotm.npc.chat.any." + (next - 4));
         data.putInt("lotm_chat", next + 1 + player.getRandom().nextInt(3));
         rootOptions(view, player, npc);
         return view;
      }
   }

   private static DialogueView rumour(ServerPlayer player, BeyonderNPCEntity npc) {
      DialogueView view = new DialogueView(speaker(npc));
      if (!RumourLeads.informed(npc)) {
         return null;
      } else {
         RumourLeads.tell(player, npc, view);
         rootOptions(view, player, npc);
         return view;
      }
   }

   private static DialogueView work(ServerPlayer player, BeyonderNPCEntity npc) {
      DialogueView view = new DialogueView(speaker(npc));
      QuestComponent component = (QuestComponent)player.getData(ModAttachments.QUEST_COMPONENT);
      if (!component.getQuestProgress().isEmpty()) {
         String active = component.getQuestProgress().keySet().iterator().next();
         boolean mine = QuestHelper.isGiver(player, active, npc);
         view.say(mine ? "lotm.npc.work.yours" : "lotm.npc.work.busy." + player.getRandom().nextInt(2));
         rootOptions(view, player, npc);
         return view;
      } else {
         Quest quest = npc.getQuestId().isEmpty() ? null : QuestRegistry.getQuest(npc.getQuestId());
         if (quest == null) {
            view.say("lotm.npc.work.none");
            rootOptions(view, player, npc);
            return view;
         } else {
            view.say(quest.getPitch(npc));
            view.option("details", "lotm.npc.option.details", 1);
            view.option("back", "lotm.npc.option.not_now", 3);
            return view;
         }
      }
   }

   public static void rootOptions(DialogueView view, ServerPlayer player, BeyonderNPCEntity npc) {
      addQuestOptions(view, player, npc);
      if (!npc.getQuestId().isEmpty()) {
         view.option("work", "lotm.npc.option.work_offered", 1);
      }

      if (npc.hasTrades()) {
         view.option("trade", "lotm.npc.option.trade", 2);
      }

      if (npc instanceof ShopKeeper) {
         view.option("shop", "lotm.npc.option.shop", 2);
      }

      if (npc instanceof FactionNPCEntity factionNpc) {
         FactionData data = PlayerFactions.get(player);
         boolean concerns = !data.isMember() || data.isMemberOf(factionNpc.getFactionId());
         if (concerns && !factionNpc.handlesFactionBusiness()) {
            view.option("faction_business", "faction.lotmcraft.npc.option.business", 1);
         } else if (!data.isMember()) {
            view.option("join", "faction.lotmcraft.npc.option.join", 1);
         } else if (data.isMemberOf(factionNpc.getFactionId())) {
            view.option("missions", "faction.lotmcraft.npc.option.missions", 1);
            if (data.getRank().next() != null) {
               view.option("promote", "faction.lotmcraft.npc.option.promote", 1);
            }
         }
      }

      if (ActingLessons.offers(player, npc)) {
         view.option("acting_info", "lotm.npc.option.acting", 2);
      }

      view.option("chat", "lotm.npc.option.chat", 0);
      view.option("who", "lotm.npc.option.who", 0);
      if (RumourLeads.informed(npc)) {
         view.option("rumour", "lotm.npc.option.rumour", 1);
      }

      view.option(DialogueOption.leave());
   }

   private static void addQuestOptions(DialogueView view, ServerPlayer player, LivingEntity npc) {
      QuestComponent component = (QuestComponent)player.getData(ModAttachments.QUEST_COMPONENT);

      for (String questId : new ArrayList<>(component.getQuestProgress().keySet())) {
         Quest quest = QuestRegistry.getQuest(questId);
         if (quest != null) {
            quest.addDialogueOptions(player, npc, view);
         }
      }
   }

   @Nullable
   private static DialogueView questTakeOver(ServerPlayer player, LivingEntity npc) {
      QuestComponent component = (QuestComponent)player.getData(ModAttachments.QUEST_COMPONENT);

      for (String questId : new ArrayList<>(component.getQuestProgress().keySet())) {
         Quest quest = QuestRegistry.getQuest(questId);
         if (quest != null) {
            DialogueView view = quest.takeOverDialogue(player, npc);
            if (view != null) {
               return view;
            }
         }
      }

      return null;
   }

   public static Component speaker(LivingEntity npc) {
      return (Component)(npc.hasCustomName() && npc.getCustomName() != null ? npc.getCustomName() : Component.literal(NpcPersonality.name(npc)));
   }

   public static Component pathwayName(String pathway) {
      return Component.translatable("lotm.pathway." + pathway)
         .withColor(BeyonderData.pathwayInfos.containsKey(pathway) ? BeyonderData.pathwayInfos.get(pathway).color() : 16777215);
   }

   public static void send(ServerPlayer player, LivingEntity npc, DialogueView view) {
      List<String> ids = new ArrayList<>();
      List<Component> labels = new ArrayList<>();
      List<Integer> tones = new ArrayList<>();

      for (DialogueOption option : view.options()) {
         ids.add(option.id());
         labels.add(option.label());
         tones.add(option.tone());
      }

      if (ids.isEmpty()) {
         ids.add("close");
         labels.add(Component.translatable("lotm.npc.option.bye").withStyle(ChatFormatting.GRAY));
         tones.add(3);
      }

      PacketHandler.sendToPlayer(player, new OpenNpcDialoguePacket(npc.getId(), view.speaker(), new ArrayList<>(view.lines()), ids, labels, tones));
   }

   private static void faceAndHalt(LivingEntity npc, ServerPlayer player) {
      if (npc instanceof Mob mob) {
         mob.getNavigation().stop();
         mob.getLookControl().setLookAt(player, 30.0F, 30.0F);
      }
   }

   private static boolean hasMet(LivingEntity npc, ServerPlayer player) {
      ListTag met = npc.getPersistentData().getList("lotm_met_players", 8);
      String id = player.getUUID().toString();

      for (int i = 0; i < met.size(); i++) {
         if (met.getString(i).equals(id)) {
            return true;
         }
      }

      return false;
   }

   private static void remember(LivingEntity npc, ServerPlayer player) {
      CompoundTag data = npc.getPersistentData();
      ListTag met = data.getList("lotm_met_players", 8);
      met.add(StringTag.valueOf(player.getUUID().toString()));

      while (met.size() > 16) {
         met.remove(0);
      }

      data.put("lotm_met_players", met);
   }
}
