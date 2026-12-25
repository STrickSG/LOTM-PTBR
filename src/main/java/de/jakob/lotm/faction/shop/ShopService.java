package de.jakob.lotm.faction.shop;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.QuestComponent;
import de.jakob.lotm.beyonders.quest.dialogue.NpcDialogue;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.faction.Faction;
import de.jakob.lotm.faction.FactionData;
import de.jakob.lotm.faction.FactionLoans;
import de.jakob.lotm.faction.FactionRank;
import de.jakob.lotm.faction.PlayerFactions;
import de.jakob.lotm.faction.Standing;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenShopPacket;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class ShopService {
   private static final double MAX_DISTANCE_SQR = 100.0;

   private ShopService() {
   }

   private static String key(String suffix) {
      return "faction.lotmcraft.shop." + suffix;
   }

   public static boolean open(ServerPlayer player, BeyonderNPCEntity npc) {
      if (npc instanceof ShopKeeper keeper) {
         Faction faction = keeper.shopFaction();
         if (faction != null && !PlayerFactions.get(player).getStanding(faction.id()).canTrade()) {
            player.sendSystemMessage(
               Component.translatable(key("refused"), new Object[]{NpcDialogue.speaker(npc), faction.displayName()}).withStyle(ChatFormatting.RED)
            );
            return false;
         } else {
            send(player, npc, keeper, Component.empty());
            return true;
         }
      } else {
         return false;
      }
   }

   public static void buy(ServerPlayer player, int npcId, String offerKey, ShopCurrency currency) {
      Entity entity = player.level().getEntity(npcId);
      if (!(entity instanceof BeyonderNPCEntity npc) || !(entity instanceof ShopKeeper keeper)) {
         return;
      }
      if (!npc.isAlive() || player.distanceToSqr(npc) > 100.0) {
         return;
      }

      Faction faction = keeper.shopFaction();
      if (faction != null && !PlayerFactions.get(player).getStanding(faction.id()).canTrade()) {
         return;
      }

      ShopOffer offer = offers(player, keeper).stream().filter(o -> o.key().equals(offerKey)).findFirst().orElse(null);
      if (offer == null || offer.stock() == 0) {
         send(player, npc, keeper, Component.translatable(key("sold_out")).withStyle(ChatFormatting.RED));
         return;
      }

      boolean paid = switch (currency) {
         case MONEY -> offer.money() >= 0 && Money.pay(player, offer.money());
         case QUESTS -> {
            QuestComponent quests = (QuestComponent)player.getData(ModAttachments.QUEST_COMPONENT);
            if (offer.quests() >= 0 && quests.getQuestCredits() >= offer.quests()) {
               quests.addQuestCredits(-offer.quests());
               yield true;
            } else {
               yield false;
            }
         }
         case POINTS -> {
            if (faction != null && offer.points() >= 0 && !offer.pointsLocked()) {
               if (PlayerFactions.get(player).getPoints() < offer.points()) {
                  yield false;
               } else {
                  PlayerFactions.addPoints(player, -offer.points());
                  yield true;
               }
            } else {
               yield false;
            }
         }
         case LOAN -> {
            if (faction != null && offer.loan() >= 0 && !offer.pointsLocked()) {
               if (PlayerFactions.get(player).getPoints() < offer.loan()) {
                  yield false;
               } else {
                  PlayerFactions.addPoints(player, -offer.loan());
                  yield true;
               }
            } else {
               yield false;
            }
         }
      };
      if (!paid) {
         send(player, npc, keeper, Component.translatable(key("cannot_afford")).withStyle(ChatFormatting.RED));
         return;
      }

      ItemStack bought = offer.item().copy();
      keeper.onSold(offer.key());
      if (currency == ShopCurrency.LOAN) {
         FactionLoans.lend(player, faction, bought);
         player.level().playSound(null, npc.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.6F, 0.8F);
         send(
            player,
            npc,
            keeper,
            Component.translatable(key("borrowed"), new Object[]{bought.getHoverName(), 3L}).withStyle(ChatFormatting.GREEN)
         );
      } else {
         player.getInventory().placeItemBackInInventory(bought.copy());
         player.level().playSound(null, npc.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.6F, 0.8F);
         send(player, npc, keeper, Component.translatable(key("bought"), new Object[]{bought.getHoverName()}).withStyle(ChatFormatting.GREEN));
      }
   }

   public static List<ShopOffer> offers(ServerPlayer player, ShopKeeper keeper) {
      Faction faction = keeper.shopFaction();
      FactionData data = PlayerFactions.get(player);
      boolean member = faction != null && data.isMemberOf(faction.id());
      float discount = faction != null && data.getStanding(faction.id()) == Standing.HONORED ? 0.15F : 0.0F;
      List<ShopOffer> out = new ArrayList<>();

      for (ShopListing listing : keeper.shopListings(player)) {
         if (withinWorldLimits(listing)) {
            int points = faction != null ? listing.points() : -1;
            Component lock = Component.empty();
            if (points >= 0) {
               FactionRank needed = listing.pointsRank() != null ? listing.pointsRank() : FactionRank.INFORMANT;
               if (!member) {
                  lock = Component.translatable(key("members_only"));
               } else if (!data.getRank().atLeast(needed)) {
                  lock = Component.translatable(key("requires_rank"), new Object[]{faction.rankTitle(needed)});
               }
            }

            boolean locked = !lock.getString().isEmpty();
            if (!listing.pointsOnly() || points >= 0 && (!locked || keeper.showsLockedGoods())) {
               int loan = points >= 0 && listing.key().startsWith("vault:") ? Math.max(1, Math.round(discounted(points, discount) * 0.25F)) : -1;
               out.add(
                  new ShopOffer(
                     listing.key(),
                     listing.item(),
                     discounted(listing.money(), discount),
                     listing.quests(),
                     discounted(points, discount),
                     listing.stock(),
                     listing.sequence(),
                     lock,
                     loan
                  )
               );
            }
         }
      }

      return out;
   }

   public static boolean hiddenFrom(ServerPlayer player, @Nullable Faction faction, ShopListing listing) {
      if (!withinWorldLimits(listing)) {
         return true;
      } else if (!listing.pointsOnly()) {
         return false;
      } else if (faction != null && listing.points() >= 0) {
         FactionData data = PlayerFactions.get(player);
         FactionRank needed = listing.pointsRank() != null ? listing.pointsRank() : FactionRank.INFORMANT;
         return !data.isMemberOf(faction.id()) || !data.getRank().atLeast(needed);
      } else {
         return true;
      }
   }

   private static int discounted(int price, float discount) {
      return price > 0 && !(discount <= 0.0F) ? Math.max(1, Math.round(price * (1.0F - discount))) : price;
   }

   private static boolean withinWorldLimits(ShopListing listing) {
      if (listing.pathway().isEmpty() || listing.sequence() > 9 || BeyonderData.playerMap == null) {
         return true;
      }
      if (listing.sequence() >= 6) {
         return true;
      }
      return BeyonderData.playerMap.check(listing.pathway(), listing.sequence());
   }

   private static void send(ServerPlayer player, BeyonderNPCEntity npc, ShopKeeper keeper, Component notice) {
      Faction faction = keeper.shopFaction();
      FactionData data = PlayerFactions.get(player);
      String pathway = BeyonderData.getPathway(npc);
      int accent = BeyonderData.pathwayInfos.containsKey(pathway) ? BeyonderData.pathwayInfos.get(pathway).color() & 16777215 : 14264655;
      Component standing = Component.empty();
      int points = -1;
      Component subtitle;
      if (faction != null) {
         subtitle = (Component)(data.isMemberOf(faction.id())
            ? Component.translatable(key("subtitle_member"), new Object[]{faction.displayName(), faction.rankTitle(data.getRank())})
            : faction.displayName());
         Standing s = data.getStanding(faction.id());
         standing = s.title().copy().append(" (" + data.getReputation(faction.id()) + ")");
         if (data.isMemberOf(faction.id())) {
            points = data.getPoints();
         }
      } else {
         subtitle = Component.translatable(key("subtitle_rogue"));
      }

      int quests = ((QuestComponent)player.getData(ModAttachments.QUEST_COMPONENT)).getQuestCredits();
      PacketHandler.sendToPlayer(
         player,
         new OpenShopPacket(
            npc.getId(), NpcDialogue.speaker(npc), subtitle, accent, Money.balance(player), quests, points, standing, notice, offers(player, keeper)
         )
      );
   }
}
