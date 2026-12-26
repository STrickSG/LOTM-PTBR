package de.jakob.lotm.faction;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.acting.method.ActingState;
import de.jakob.lotm.beyonders.acting.method.ActingSync;
import de.jakob.lotm.beyonders.acting.method.ActingText;
import de.jakob.lotm.beyonders.acting.method.PrincipleRegistry;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueView;
import de.jakob.lotm.beyonders.quest.dialogue.FactionTalk;
import de.jakob.lotm.beyonders.quest.dialogue.NpcDialogue;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.faction.shop.Money;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ActingLessons {
   public static final String OPTION = "acting_info";
   public static final String BUY = "acting_buy:";
   public static final int REACH = 3;
   public static final float MEMBER_DISCOUNT = 0.3F;
   private static final int[] SOLI = new int[]{5000, 600, 250, 175, 145, 90, 70, 55, 40, 20};

   private ActingLessons() {
   }

   public static boolean offers(ServerPlayer player, BeyonderNPCEntity npc) {
      if (!BeyonderData.isBeyonder(player)) {
         return false;
      } else {
         Faction faction = FactionTalk.factionOf(npc);
         String pathway = BeyonderData.getPathway(player);
         return faction != null && faction.pathways().contains(pathway) && pathway.equals(npc.getPathway());
      }
   }

   public static boolean isKnown(ActingState st, String principleId) {
      return st.miscSet("known").contains(principleId);
   }

   public static DialogueView menu(ServerPlayer player, BeyonderNPCEntity npc) {
      if (!offers(player, npc)) {
         return null;
      } else {
         DialogueView view = new DialogueView(NpcDialogue.speaker(npc));
         Faction faction = FactionTalk.factionOf(npc);
         if (refused(player, npc, faction, view)) {
            NpcDialogue.rootOptions(view, player, npc);
            return view;
         } else {
            List<PrincipleRegistry.Principle> open = unknown(player);
            if (open.isEmpty()) {
               view.say("lotm.npc.acting.nothing", seqName(player));
               NpcDialogue.rootOptions(view, player, npc);
               return view;
            } else {
               view.say("lotm.npc.acting.offer", seqName(player));
               float discount = discount(player, faction);
               if (discount > 0.0F) {
                  view.narrate("lotm.npc.acting.discount", Math.round(discount * 100.0F), faction.displayName());
               }

               for (PrincipleRegistry.Principle pr : open) {
                  view.option(
                     "acting_buy:" + pr.id(),
                     "lotm.npc.acting.option." + pr.tier().name().toLowerCase(Locale.ROOT),
                     2,
                     Money.format(price(player, faction, pr))
                  );
               }

               view.option("back", "lotm.npc.option.not_now", 3);
               return view;
            }
         }
      }
   }

   public static DialogueView buy(ServerPlayer player, BeyonderNPCEntity npc, String principleId) {
      if (!offers(player, npc)) {
         return null;
      } else {
         DialogueView view = new DialogueView(NpcDialogue.speaker(npc));
         Faction faction = FactionTalk.factionOf(npc);
         if (refused(player, npc, faction, view)) {
            NpcDialogue.rootOptions(view, player, npc);
            return view;
         } else {
            PrincipleRegistry.Principle pr = unknown(player).stream().filter(p -> p.id().equals(principleId)).findFirst().orElse(null);
            if (pr == null) {
               return menu(player, npc);
            } else {
               long price = price(player, faction, pr);
               if (!Money.pay(player, price)) {
                  view.say("lotm.npc.acting.poor", Money.format(price));
                  view.option("acting_info", "lotm.npc.option.acting", 2);
                  view.option("back", "lotm.npc.option.not_now", 3);
                  return view;
               } else {
                  ActingState st = (ActingState)player.getData(ModAttachments.ACTING_STATE);
                  st.miscAdd("known", pr.id());
                  ActingSync.send(player);
                  view.say("lotm.npc.acting.sold");

                  // the rule is translated on the reader's client, so it is sent whole: its "\n" still breaks the lines
                  // (font.split in NpcDialogueScreen), they just share one paragraph
                  view.say(ActingText.rule(pr));

                  view.narrate("lotm.npc.acting.journal");
                  if (unknown(player).isEmpty()) {
                     NpcDialogue.rootOptions(view, player, npc);
                  } else {
                     view.option("acting_info", "lotm.npc.acting.more", 2);
                     view.option("back", "lotm.npc.option.not_now", 3);
                  }

                  return view;
               }
            }
         }
      }
   }

   private static boolean refused(ServerPlayer player, BeyonderNPCEntity npc, Faction faction, DialogueView view) {
      FactionData data = PlayerFactions.get(player);
      if (data.isMember() && !data.isMemberOf(faction.id()) && FactionManager.areEnemies(data.getFaction(), faction.id())) {
         Faction own = FactionManager.get(data.getFaction());
         view.say("lotm.npc.acting.enemy", own != null ? own.displayName() : Component.literal(data.getFaction()));
         return true;
      } else if (!data.getStanding(faction.id()).canTrade()) {
         view.say("lotm.npc.acting.hostile");
         return true;
      } else {
         int mine = BeyonderData.getSequence(player);
         int theirs = BeyonderData.getSequence(npc);
         if (theirs > mine) {
            view.say("lotm.npc.acting.too_low");
            return true;
         } else if (mine - theirs > 3) {
            view.say("lotm.npc.acting.too_far");
            return true;
         } else {
            return false;
         }
      }
   }

   private static List<PrincipleRegistry.Principle> unknown(ServerPlayer player) {
      ActingState st = (ActingState)player.getData(ModAttachments.ACTING_STATE);
      List<PrincipleRegistry.Principle> out = new ArrayList<>();

      for (PrincipleRegistry.Principle pr : PrincipleRegistry.principles(BeyonderData.getPathway(player), BeyonderData.getSequence(player))) {
         if (!pr.rule().isEmpty() && !st.realized.contains(pr.id()) && st.evidence.getOrDefault(pr.id(), 0) <= 0 && !isKnown(st, pr.id())) {
            out.add(pr);
         }
      }

      return out;
   }

   private static Component seqName(ServerPlayer player) {
      PathwayInfos infos = BeyonderData.pathwayInfos.get(BeyonderData.getPathway(player));
      int seq = BeyonderData.getSequence(player);
      return infos != null && seq >= 0 && seq < infos.sequenceNames().length
         ? Component.translatable("lotm.sequence." + infos.sequenceNames()[seq])
         : Component.literal("?");
   }

   private static float discount(ServerPlayer player, Faction faction) {
      FactionData data = PlayerFactions.get(player);
      float d = data.isMemberOf(faction.id()) ? 0.3F : 0.0F;
      if (data.getStanding(faction.id()) == Standing.HONORED) {
         d += 0.15F;
      }

      return d;
   }

   private static long price(ServerPlayer player, Faction faction, PrincipleRegistry.Principle pr) {
      int seq = Math.clamp((long)pr.sequence(), 0, 9);

      float tier = switch (pr.tier()) {
         case SURFACE -> 1.0F;
         case DEEPER -> 1.5F;
         case CORE, HOLD -> 2.0F;
      };
      return Math.max(1, Math.round(SOLI[seq] * tier * (1.0F - discount(player, faction))));
   }
}
