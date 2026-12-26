package de.jakob.lotm.beyonders.quest.impl.staged;

import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import de.jakob.lotm.beyonders.quest.QuestHelper;
import de.jakob.lotm.beyonders.quest.QuestManager;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueOption;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueView;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class MissingApprenticeQuest extends StagedQuest {
   private static final String APPRENTICE = "apprentice";
   private static final String CAPTOR = "captor";
   private static final String PAGE = "page";

   public MissingApprenticeQuest(String id, int sequence) {
      super(id, sequence, 7, 0.35F);
   }

   @Override
   public boolean needsGiver() {
      return true;
   }

   @Override
   public void startQuest(ServerPlayer player, @Nullable BeyonderNPCEntity giver) {
      CompoundTag data = this.data(player);
      String[] names = new String[]{"Benedict", "Clara", "Eliot", "Greta", "Hugo", "Iris", "Jonah", "Lottie", "Milo", "Nell", "Otto", "Pippa"};
      data.putString("Apprentice", names[player.getRandom().nextInt(names.length)]);
      QuestHelper.pickDestination(player, this.id, 90, 160);
   }

   @Override
   protected Object[] stageArgs(ServerPlayer player, int stage) {
      Component apprentice = Component.literal(this.data(player).getString("Apprentice")).withStyle(ChatFormatting.AQUA);

      return switch (stage) {
         case 0 -> new Object[]{apprentice, QuestHelper.coords(QuestHelper.destination(player, this.id))};
         case 1 -> new Object[]{this.data(player).getInt("Captors")};
         case 2 -> new Object[]{apprentice};
         default -> new Object[]{QuestHelper.giverName(player, this.id), QuestHelper.giverCoords(player, this.id)};
      };
   }

   @Override
   protected void slowTick(ServerPlayer player, int stage) {
      Vec3 dest = QuestHelper.destination(player, this.id);
      if (dest == null) {
         return;
      }

      if (stage == 0 && QuestHelper.nearLoaded(player, dest, 40.0)) {
         this.spawnScene(player, dest);
         return;
      }

      if ((stage == 1 || stage == 2) && QuestHelper.nearLoaded(player, dest, 32.0)) {
         if (QuestHelper.questNpcs(player, this.id, "apprentice").isEmpty()) {
            this.spawnApprentice(player, QuestHelper.surface(player.serverLevel(), dest, 2, player.getRandom()));
         }

         if (stage == 1 && QuestHelper.questNpcs(player, this.id, "captor").isEmpty()) {
            this.setStage(player, 2);
         }
      }
   }

   private void spawnScene(ServerPlayer player, Vec3 dest) {
      ServerLevel level = player.serverLevel();
      this.spawnApprentice(player, QuestHelper.surface(level, dest, 0, player.getRandom()));
      int captors = 3;
      int sequence = QuestHelper.enemySequence(player, 9, 4);
      String cult = QuestHelper.randomPathway(player.getRandom());

      for (int i = 0; i < captors; i++) {
         Vec3 at = QuestHelper.surface(level, dest, 5, player.getRandom());
         BeyonderNPCEntity captor = QuestHelper.spawnNpc(level, at, true, cult, sequence + (i == 0 ? 0 : 1), player, this.id, "captor");
         captor.setCustomName(Component.translatable(this.key("captor_name")).withStyle(ChatFormatting.DARK_RED));
      }

      this.data(player).putInt("Captors", captors);
      this.narrate(player, this.key("arrive"), new Object[0]);
      this.setStage(player, 1);
   }

   private void spawnApprentice(ServerPlayer player, Vec3 at) {
      CompoundTag data = this.data(player);
      String pathway = data.getString("GiverPathway");
      if (pathway.isEmpty() || !BeyonderData.implementedPathways.contains(pathway)) {
         pathway = QuestHelper.randomPathway(player.getRandom());
      }

      BeyonderNPCEntity apprentice = QuestHelper.spawnNpc(player.serverLevel(), at, false, pathway, 9, player, this.id, "apprentice");
      apprentice.setInvulnerable(true);
      apprentice.setNoAi(this.stage(player) < 2 || !data.getBoolean("Freed"));
      apprentice.setCustomName(Component.translatable(this.key("apprentice_name"), new Object[]{data.getString("Apprentice")}).withStyle(ChatFormatting.AQUA));
   }

   @Override
   protected void onLivingDeath(ServerPlayer player, LivingEntity entity) {
      if (this.stage(player) == 1 && QuestHelper.hasRole(entity, player, this.id, "captor")) {
         int left = this.data(player).getInt("Captors") - 1;
         this.data(player).putInt("Captors", Math.max(0, left));
         if (left <= 0) {
            this.narrate(player, this.key("captors_down"), new Object[0]);
            this.setStage(player, 2);
         } else {
            this.actionbar(player, Component.translatable(this.key("captors_left"), new Object[]{left}).withColor(2201331));
         }
      }
   }

   @Nullable
   @Override
   public DialogueView takeOverDialogue(ServerPlayer player, LivingEntity talker) {
      if (!QuestHelper.hasRole(talker, player, this.id, "apprentice")) {
         return null;
      } else {
         DialogueView view = this.view(talker);
         int stage = this.stage(player);
         if (stage < 2) {
            view.narrate(this.key("bound"));
            view.say(this.key("apprentice.wait"));
            view.option(DialogueOption.leave());
         } else if (!this.data(player).getBoolean("Freed")) {
            view.narrate(this.key("bound"));
            view.say(this.key("apprentice.hello"), QuestHelper.giverName(player, this.id));
            view.option(this.option("free"), this.key("option.free"), 1);
         } else {
            view.say(this.key("apprentice.story"));
            view.option(this.option("ask_page"), this.key("option.ask_page"), 0);
            view.option(this.option("send_home"), this.key("option.send_home"), 1, QuestHelper.giverName(player, this.id));
         }

         return view;
      }
   }

   @Override
   public void addDialogueOptions(ServerPlayer player, LivingEntity talker, DialogueView view) {
      if (this.stage(player) == 3 && QuestHelper.isGiver(player, this.id, talker)) {
         view.option(this.option("report"), this.key("option.report"), 1, this.data(player).getString("Apprentice"));
      }
   }

   @Nullable
   @Override
   public DialogueView onDialogue(ServerPlayer player, LivingEntity talker, String node) {
      CompoundTag data = this.data(player);
      boolean apprentice = QuestHelper.hasRole(talker, player, this.id, "apprentice");
      boolean giver = QuestHelper.isGiver(player, this.id, talker);
      DialogueView view = this.view(talker);
      switch (node) {
         case "free":
            if (!apprentice || this.stage(player) != 2) {
               return null;
            }

            data.putBoolean("Freed", true);
            if (talker instanceof BeyonderNPCEntity npc) {
               npc.setNoAi(false);
            }

            QuestHelper.give(player, QuestHelper.questItem(Items.PAPER, this.id, "page", this.key("page_name"), this.key("page_lore")));
            view.narrate(this.key("freed"));
            view.say(this.key("apprentice.story"));
            view.option(this.option("ask_page"), this.key("option.ask_page"), 0);
            view.option(this.option("send_home"), this.key("option.send_home"), 1, QuestHelper.giverName(player, this.id));
            break;
         case "ask_page":
            if (!apprentice) {
               return null;
            }

            view.say(this.key("apprentice.page"));
            view.option(this.option("send_home"), this.key("option.send_home"), 1, QuestHelper.giverName(player, this.id));
            break;
         case "send_home":
            if (!apprentice || !data.getBoolean("Freed")) {
               return null;
            }

            view.say(this.key("apprentice.bye"), QuestHelper.giverName(player, this.id));
            view.option(DialogueOption.leave());
            QuestHelper.vanishLater(talker, 80);
            this.setStage(player, 3);
            break;
         case "report":
            if (!giver || this.stage(player) != 3) {
               return null;
            }

            boolean hasPage = QuestHelper.hasItem(player, s -> QuestHelper.isQuestItem(s, this.id, "page"));
            view.say(this.key("giver.relief"), data.getString("Apprentice"));
            if (hasPage) {
               view.say(this.key("giver.page_question"));
               view.option(this.option("give_page"), this.key("option.give_page"), 1);
               view.option(this.option("keep_page"), this.key("option.keep_page"), 4);
            } else {
               view.option(DialogueOption.leave());
               QuestManager.progressQuest(player, this.id, 1.0F);
            }
            break;
         case "give_page":
            if (!giver || this.stage(player) != 3) {
               return null;
            }

            QuestHelper.removeAll(player, s -> QuestHelper.isQuestItem(s, this.id, "page"));
            view.say(this.key("giver.thanks"));
            view.option(DialogueOption.leave());
            QuestManager.progressQuest(player, this.id, 1.0F);
            break;
         case "keep_page":
            if (!giver || this.stage(player) != 3) {
               return null;
            }

            QuestHelper.removeAll(player, s -> QuestHelper.isQuestItem(s, this.id, "page"));
            String pathway = data.getString("GiverPathway");
            int seq = Mth.clamp(BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player) - 1 : 9, 3, 9);
            PotionRecipeItem recipe = pathway.isEmpty() ? null : PotionRecipeItemHandler.selectRecipeOfPathwayAndSequence(pathway, seq);
            if (recipe != null) {
               QuestHelper.component(player).getLockedQuestRewards().put(this.id, List.of(new ItemStack(recipe)));
               this.narrate(player, this.key("page_formula"), new Object[0]);
            }

            view.say(this.key("giver.suspicious"));
            view.option(DialogueOption.leave());
            QuestManager.progressQuest(player, this.id, 1.0F);
            break;
         default:
            return null;
      }

      return view;
   }

   @Override
   public void onEnd(ServerPlayer player, boolean completed) {
      super.onEnd(player, completed);
      if (!completed) {
         QuestHelper.removeAll(player, s -> QuestHelper.isQuestItem(s, this.id, "page"));
      }
   }
}
