package de.jakob.lotm.beyonders.quest.impl.staged;

import de.jakob.lotm.beyonders.acting.method.ActingDetectors;
import de.jakob.lotm.beyonders.quest.QuestHelper;
import de.jakob.lotm.beyonders.quest.QuestManager;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueOption;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueView;
import de.jakob.lotm.beyonders.quest.dialogue.NpcPersonality;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class InformantQuest extends StagedQuest {
   private static final String SUSPECT = "suspect";
   private static final String CULPRIT_KEY = "lotm_informant_culprit";
   private static final String ALIBI_KEY = "lotm_informant_alibi";
   private static final String DETAIL_KEY = "lotm_informant_detail";
   private static final String[] PLACES = new String[]{"docks", "cathedral", "cemetery", "tavern", "market", "foundry"};
   private static final int FAILED = 9;

   public InformantQuest(String id, int sequence) {
      super(id, sequence, 6, 0.4F);
   }

   @Override
   public boolean needsGiver() {
      return true;
   }

   @Override
   public boolean canGiveQuest(BeyonderNPCEntity npc) {
      return BeyonderData.getSequence(npc) <= 8 && !QuestHelper.isQuestNpc(npc);
   }

   @Override
   public void startQuest(ServerPlayer player, @Nullable BeyonderNPCEntity giver) {
      this.data(player).putInt("Clue", player.getRandom().nextInt(PLACES.length));
      QuestHelper.pickDestination(player, this.id, 60, 120);
   }

   private Component place(int index) {
      return Component.translatable(this.key("place." + PLACES[index])).withStyle(ChatFormatting.YELLOW);
   }

   @Override
   protected Object[] stageArgs(ServerPlayer player, int stage) {
      CompoundTag data = this.data(player);

      return switch (stage) {
         case 0 -> new Object[]{QuestHelper.coords(QuestHelper.destination(player, this.id)), this.place(data.getInt("Clue"))};
         case 1 -> new Object[]{this.place(data.getInt("Clue"))};
         case 2 -> new Object[]{Component.literal(data.getString("CulpritName")).withStyle(ChatFormatting.DARK_RED)};
         case 3 -> new Object[]{QuestHelper.giverName(player, this.id), QuestHelper.giverCoords(player, this.id)};
         default -> new Object[0];
      };
   }

   @Override
   protected void slowTick(ServerPlayer player, int stage) {
      CompoundTag data = this.data(player);
      if (stage == 9) {
         if (player.level().getGameTime() >= data.getLong("FailAt")) {
            QuestManager.discardQuest(player, this.id);
         }
      } else {
         Vec3 dest = QuestHelper.destination(player, this.id);
         if (stage == 0 && dest != null && QuestHelper.nearLoaded(player, dest, 40.0)) {
            this.spawnSuspects(player, dest);
            this.narrate(player, this.key("arrive"), new Object[0]);
            this.setStage(player, 1);
         } else if (stage == 1 && dest != null && QuestHelper.nearLoaded(player, dest, 24.0) && QuestHelper.questNpcs(player, this.id, "suspect").isEmpty()) {
            this.spawnSuspects(player, dest);
         }
      }
   }

   private void spawnSuspects(ServerPlayer player, Vec3 dest) {
      ServerLevel level = player.serverLevel();
      RandomSource random = player.getRandom();
      int clue = this.data(player).getInt("Clue");
      List<Integer> others = new ArrayList<>();

      for (int i = 0; i < PLACES.length; i++) {
         if (i != clue) {
            others.add(i);
         }
      }

      Collections.shuffle(others, new Random(random.nextLong()));
      int culprit = random.nextInt(3);

      for (int ix = 0; ix < 3; ix++) {
         Vec3 at = QuestHelper.surface(level, dest, 4, random);
         BeyonderNPCEntity suspect = QuestHelper.spawnNpc(
            level, at, false, QuestHelper.randomPathway(random), 7 + random.nextInt(3), player, this.id, "suspect"
         );
         suspect.setInvulnerable(false);
         CompoundTag tag = suspect.getPersistentData();
         boolean guilty = ix == culprit;
         tag.putBoolean("lotm_informant_culprit", guilty);
         tag.putInt("lotm_informant_alibi", others.get(ix));
         tag.putInt("lotm_informant_detail", guilty ? clue : others.get(ix));
         suspect.setCustomName(Component.literal(NpcPersonality.name(suspect)).withStyle(ChatFormatting.GRAY));
         if (guilty) {
            this.data(player).putString("CulpritName", NpcPersonality.name(suspect));
         }
      }
   }

   @Nullable
   @Override
   public DialogueView takeOverDialogue(ServerPlayer player, LivingEntity talker) {
      if (!QuestHelper.hasRole(talker, player, this.id, "suspect")) {
         return null;
      } else {
         DialogueView view = this.view(talker);
         if (this.stage(player) != 1) {
            view.say(this.key("suspect.dismiss"));
            view.option(DialogueOption.leave());
            return view;
         } else {
            view.say(this.key("suspect.greet." + NpcPersonality.variant(talker, 5, 3)));
            this.suspectOptions(view);
            return view;
         }
      }
   }

   private void suspectOptions(DialogueView view) {
      view.option(this.option("alibi"), this.key("option.alibi"), 0);
      view.option(this.option("detail"), this.key("option.detail"), 0);
      view.option(this.option("accuse"), this.key("option.accuse"), 4);
      view.option(DialogueOption.leave());
   }

   @Override
   public void addDialogueOptions(ServerPlayer player, LivingEntity talker, DialogueView view) {
      if (this.stage(player) == 3 && QuestHelper.isGiver(player, this.id, talker)) {
         view.option(this.option("report"), this.key("option.report"), 1);
      }
   }

   @Nullable
   @Override
   public DialogueView onDialogue(ServerPlayer player, LivingEntity talker, String node) {
      DialogueView view = this.view(talker);
      if (node.equals("report")) {
         if (this.stage(player) == 3 && QuestHelper.isGiver(player, this.id, talker)) {
            view.say(this.key("giver.thanks"), this.data(player).getString("CulpritName"));
            view.option(DialogueOption.leave());
            QuestManager.progressQuest(player, this.id, 1.0F);
            return view;
         } else {
            return null;
         }
      } else if (this.stage(player) == 1 && QuestHelper.hasRole(talker, player, this.id, "suspect")) {
         CompoundTag tag = talker.getPersistentData();
         switch (node) {
            case "alibi":
               view.say(this.key("alibi." + PLACES[tag.getInt("lotm_informant_alibi") % PLACES.length]));
               this.suspectOptions(view);
               break;
            case "detail":
               view.say(this.key("detail." + PLACES[tag.getInt("lotm_informant_detail") % PLACES.length]));
               this.suspectOptions(view);
               break;
            case "accuse":
               if (tag.getBoolean("lotm_informant_culprit")) {
                  view.say(this.key("culprit.reveal"));
                  view.option(DialogueOption.leave());
                  ActingDetectors.event(player, "case_solved", talker);
                  this.reveal(player, (BeyonderNPCEntity)talker);
               } else {
                  view.say(this.key("innocent.offended"));
                  view.option(DialogueOption.leave());
                  ActingDetectors.event(player, "case_wrong", talker);
                  this.fail(player);
               }
               break;
            default:
               return null;
         }

         return view;
      } else {
         return null;
      }
   }

   private void reveal(ServerPlayer player, BeyonderNPCEntity culprit) {
      for (LivingEntity other : QuestHelper.questNpcs(player, this.id, "suspect")) {
         if (other != culprit) {
            QuestHelper.vanishLater(other, 40);
         }
      }

      int sequence = QuestHelper.enemySequence(player, 8, 3);
      culprit.setPathwayAndSequence(BeyonderData.getPathway(culprit), sequence);
      culprit.setCustomName(Component.translatable(this.key("culprit_name"), new Object[]{NpcPersonality.name(culprit)}).withStyle(ChatFormatting.DARK_RED));
      culprit.setHostile(true);
      culprit.setTarget(player);
      this.data(player).putInt("Stage", 2);
      player.sendSystemMessage(Component.translatable("lotm.quest.new_objective").withColor(5025616).append(this.getDescription(player).withColor(10868391)));
   }

   private void fail(ServerPlayer player) {
      this.narrate(player, this.key("failed"), new Object[]{this.data(player).getString("CulpritName")});

      for (LivingEntity other : QuestHelper.questNpcs(player, this.id, "suspect")) {
         QuestHelper.vanishLater(other, 60);
      }

      this.data(player).putInt("Stage", 9);
      this.data(player).putLong("FailAt", player.level().getGameTime() + 80L);
   }

   @Override
   protected void onLivingDeath(ServerPlayer player, LivingEntity entity) {
      int stage = this.stage(player);
      if ((stage == 1 || stage == 2) && QuestHelper.hasRole(entity, player, this.id, "suspect")) {
         if (entity.getPersistentData().getBoolean("lotm_informant_culprit")) {
            this.narrate(player, this.key("culprit_down"), new Object[0]);

            for (LivingEntity other : QuestHelper.questNpcs(player, this.id, "suspect")) {
               if (other != entity) {
                  QuestHelper.vanishLater(other, 40);
               }
            }

            this.setStage(player, 3);
         } else if (stage == 1) {
            this.fail(player);
         }
      }
   }
}
