package de.jakob.lotm.faction;

import de.jakob.lotm.beyonders.quest.dialogue.NpcDialogue;
import de.jakob.lotm.block.ModBlocks;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.entity.custom.npc.FactionNPCEntity;
import de.jakob.lotm.faction.mission.FactionMission;
import de.jakob.lotm.faction.mission.MissionGenerator;
import de.jakob.lotm.faction.mission.MissionType;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenMissionsPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class FactionMissions {
   public static final int MAX_ACTIVE = 3;
   private static final int BOARD_SIZE = 4;
   private static final int HONORED_EXTRA = 2;
   private static final double MAX_DISTANCE_SQR = 64.0;
   private static final int ARRIVE_DISTANCE = 32;
   private static final String DISPATCH = "lotm_faction_dispatch";

   private FactionMissions() {
   }

   private static String key(String suffix) {
      return "faction.lotmcraft.mission." + suffix;
   }

   public static void open(ServerPlayer player, FactionMissions.Source source, @Nullable Faction faction) {
      FactionData data = PlayerFactions.get(player);
      if (faction != null && data.isMemberOf(faction.id())) {
         refreshBoard(player, faction);
         send(player, source, faction, Component.empty());
      } else {
         player.sendSystemMessage(
            Component.translatable(key("members_only"), new Object[]{faction != null ? faction.displayName() : Component.literal("?")})
               .withStyle(ChatFormatting.RED)
         );
      }
   }

   private static void send(ServerPlayer player, FactionMissions.Source source, Faction faction, Component notice) {
      Component title;
      if (source.isBoard()) {
         title = Component.translatable(key("board_title"), new Object[]{faction.displayName()});
      } else {
         title = player.level().getEntity(source.npcId()) instanceof BeyonderNPCEntity beyonder ? NpcDialogue.speaker(beyonder) : faction.displayName();
      }

      PacketHandler.sendToPlayer(player, new OpenMissionsPacket(source.npcId(), source.boardPos(), faction.id(), title, notice));
   }

   private static void refreshBoard(ServerPlayer player, Faction faction) {
      FactionData data = PlayerFactions.get(player);
      long day = player.server.overworld().getGameTime() / 24000L;
      if (data.getBoardDay() != day || outOfBand(data)) {
         MissionGenerator.Context ctx = new MissionGenerator.Context(player.serverLevel(), player.blockPosition(), faction, data.getRank(), player.getRandom());
         int size = 4 + (data.getStanding(faction.id()) == Standing.HONORED ? 2 : 0);
         List<FactionMission> offers = new ArrayList<>();
         FactionRank next = data.getRank().next();
         boolean promotionActive = data.getActiveMissions().stream().anyMatch(FactionMission::promotion);
         if (next != null && next.needsPromotionMission() && !data.isPromotionMissionDone() && !promotionActive) {
            offers.add(MissionGenerator.promotion(ctx, next));
         }

         offers.addAll(MissionGenerator.board(ctx, size));
         data.setBoard(offers, day);
         PlayerFactions.sync(player);
      }
   }

   private static boolean outOfBand(FactionData data) {
      int strongest = MissionGenerator.band(data.getRank()).strongest();
      return data.getBoard().stream().anyMatch(m -> !m.promotion() && m.type() == MissionType.HUNT && m.minSeq() < strongest);
   }

   public static void act(ServerPlayer player, FactionMissions.Source source, FactionMissions.Action action, String missionId) {
      Faction faction = validSource(player, source);
      if (faction != null) {
         FactionData data = PlayerFactions.get(player);
         if (data.isMemberOf(faction.id())) {
            Component notice = switch (action) {
               case ACCEPT -> accept(player, data, missionId);
               case REPORT -> report(player, data, faction, missionId);
               case ABANDON -> abandon(player, data, missionId);
            };
            PlayerFactions.sync(player);
            send(player, source, faction, notice);
         }
      }
   }

   @Nullable
   private static Faction validSource(ServerPlayer player, FactionMissions.Source source) {
      if (source.isBoard()) {
         BlockPos pos = BlockPos.of(source.boardPos());
         if (player.distanceToSqr(pos.getCenter()) > 64.0) {
            return null;
         } else {
            return !player.level().getBlockState(pos).is((Block)ModBlocks.BOUNTY_BOARD.get()) ? null : boardFaction(player.serverLevel(), pos, player);
         }
      } else {
         return player.level().getEntity(source.npcId()) instanceof FactionNPCEntity npc
               && npc.isAlive()
               && npc.handlesFactionBusiness()
               && !(player.distanceToSqr(npc) > 128.0)
            ? FactionManager.get(npc.getFactionId())
            : null;
      }
   }

   @Nullable
   public static Faction boardFaction(ServerLevel level, BlockPos pos, ServerPlayer player) {
      FactionGarrisons.Located located = FactionGarrisons.locate(level, pos);
      return located != null ? located.faction() : PlayerFactions.factionOf(player);
   }

   private static Component accept(ServerPlayer player, FactionData data, String missionId) {
      FactionMission mission = data.getBoard().stream().filter(m -> m.id().equals(missionId)).findFirst().orElse(null);
      if (mission == null) {
         return Component.empty();
      } else if (data.getActiveMissions().size() >= 3) {
         return Component.translatable(key("too_many"), new Object[]{3}).withStyle(ChatFormatting.RED);
      } else {
         data.removeFromBoard(missionId);
         data.addActive(mission);
         if (mission.type() == MissionType.DELIVER) {
            player.getInventory().placeItemBackInInventory(dispatch(mission));
         }

         return Component.translatable(key("accepted"), new Object[]{mission.title()}).withStyle(ChatFormatting.GREEN);
      }
   }

   private static Component report(ServerPlayer player, FactionData data, Faction faction, String missionId) {
      FactionMission mission = active(data, missionId);
      if (mission == null) {
         return Component.empty();
      } else if (!mission.ready(player)) {
         return Component.translatable(key("not_done")).withStyle(ChatFormatting.RED);
      } else {
         if (mission.type().handIn()) {
            take(player, mission, mission.required());
         }

         data.removeActive(missionId);
         if (mission.promotion()) {
            data.setPromotionMissionDone(true);
         }

         PlayerFactions.completeMission(player, mission.points());
         if (mission.money() > 0) {
            payOut(player, mission.money());
         }

         player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.2F);
         Component done = Component.translatable(key("completed"), new Object[]{mission.title(), mission.points()});
         if (mission.promotion()) {
            FactionRank next = data.getRank().next();
            if (next != null) {
               player.sendSystemMessage(Component.translatable(key("promotion_done"), new Object[]{faction.rankTitle(next)}).withStyle(ChatFormatting.GOLD));
            }
         }

         return done.copy().withStyle(ChatFormatting.GREEN);
      }
   }

   private static Component abandon(ServerPlayer player, FactionData data, String missionId) {
      FactionMission mission = active(data, missionId);
      if (mission == null) {
         return Component.empty();
      } else {
         data.removeActive(missionId);
         if (mission.type() == MissionType.DELIVER) {
            removeDispatch(player, mission.id());
         }

         return Component.translatable(key("abandoned"), new Object[]{mission.title()}).withStyle(ChatFormatting.GRAY);
      }
   }

   @Nullable
   private static FactionMission active(FactionData data, String missionId) {
      return data.getActiveMissions().stream().filter(m -> m.id().equals(missionId)).findFirst().orElse(null);
   }

   public static void onKill(ServerPlayer player, BeyonderNPCEntity npc) {
      FactionData data = PlayerFactions.get(player);
      if (data.isMember() && !data.getActiveMissions().isEmpty()) {
         boolean changed = false;

         for (FactionMission mission : data.getActiveMissions()) {
            if (mission.matchesKill(npc, data.getFaction())) {
               FactionMission updated = mission.withProgress(mission.progress() + 1);
               data.replaceActive(updated);
               changed = true;
               if (updated.ready(player)) {
                  objectiveDone(player, updated);
               }
            }
         }

         if (changed) {
            PlayerFactions.sync(player);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 40 == 7) {
         FactionData data = PlayerFactions.get(player);
         if (data.isMember() && !data.getActiveMissions().isEmpty()) {
            boolean changed = false;

            for (FactionMission mission : data.getActiveMissions()) {
               if (mission.progress() < mission.required() && (mission.type() == MissionType.DELIVER || mission.type() == MissionType.INVESTIGATE)) {
                  BlockPos at = mission.blockPos();
                  double dx = at.getX() - player.getX();
                  double dz = at.getZ() - player.getZ();
                  if (!(dx * dx + dz * dz > 1024.0) && (mission.type() != MissionType.DELIVER || removeDispatch(player, mission.id()))) {
                     FactionMission updated = mission.withProgress(mission.required());
                     data.replaceActive(updated);
                     changed = true;
                     objectiveDone(player, updated);
                  }
               }
            }

            if (changed) {
               PlayerFactions.sync(player);
            }
         }
      }
   }

   private static void objectiveDone(ServerPlayer player, FactionMission mission) {
      player.sendSystemMessage(Component.translatable(key("objective_done"), new Object[]{mission.title()}).withStyle(ChatFormatting.GOLD));
   }

   private static ItemStack dispatch(FactionMission mission) {
      ItemStack stack = new ItemStack(Items.PAPER);
      stack.set(DataComponents.CUSTOM_NAME, Component.translatable(key("dispatch")).withStyle(ChatFormatting.GOLD));
      stack.set(DataComponents.LORE, new ItemLore(List.of(mission.describe().copy().withStyle(ChatFormatting.GRAY))));
      stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
      CompoundTag tag = new CompoundTag();
      tag.putString("lotm_faction_dispatch", mission.id());
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      return stack;
   }

   private static boolean removeDispatch(ServerPlayer player, String missionId) {
      Inventory inv = player.getInventory();

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack stack = inv.getItem(i);
         CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
         if (data != null && missionId.equals(data.copyTag().getString("lotm_faction_dispatch"))) {
            inv.removeItem(i, stack.getCount());
            return true;
         }
      }

      return false;
   }

   private static void take(ServerPlayer player, FactionMission mission, int amount) {
      Inventory inv = player.getInventory();
      int left = amount;

      for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
         ItemStack stack = inv.getItem(i);
         if (mission.counts(stack)) {
            int n = Math.min(left, stack.getCount());
            stack.shrink(n);
            left -= n;
         }
      }

      inv.setChanged();
   }

   private static void payOut(ServerPlayer player, int soli) {
      int pounds = soli / 20;
      int rest = soli % 20;
      if (pounds > 0) {
         player.getInventory().placeItemBackInInventory(new ItemStack((ItemLike)ModItems.ONE_POUND.get(), pounds));
      }

      if (rest > 0) {
         player.getInventory().placeItemBackInInventory(new ItemStack((ItemLike)ModItems.ONE_SOLI.get(), rest));
      }
   }

   public static enum Action {
      ACCEPT,
      REPORT,
      ABANDON;
   }

   public record Source(int npcId, long boardPos) {
      public static FactionMissions.Source npc(int id) {
         return new FactionMissions.Source(id, 0L);
      }

      public static FactionMissions.Source board(BlockPos pos) {
         return new FactionMissions.Source(-1, pos.asLong());
      }

      public boolean isBoard() {
         return this.npcId < 0;
      }
   }
}
