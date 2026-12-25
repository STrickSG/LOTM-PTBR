package de.jakob.lotm.beyonders.quest.impl.staged;

import de.jakob.lotm.beyonders.quest.QuestHelper;
import de.jakob.lotm.beyonders.quest.QuestManager;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueOption;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueView;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SealedArtifactQuest extends StagedQuest {
   private static final String ARTIFACT = "artifact";
   private static final String TRUE_CONTACT = "contact_true";
   private static final String FALSE_CONTACT = "contact_false";
   private static final String COLLECTOR = "collector";
   private static final String HOLDS = "lotm_holds_artifact";
   private static final int PHRASES = 6;

   public SealedArtifactQuest(String id, int sequence) {
      super(id, sequence, 6, 0.4F);
   }

   @Override
   public boolean canGiveQuest(BeyonderNPCEntity npc) {
      return BeyonderData.getSequence(npc) <= 7 && !QuestHelper.isQuestNpc(npc);
   }

   @Override
   public void startQuest(ServerPlayer player, @Nullable BeyonderNPCEntity giver) {
      CompoundTag data = this.data(player);
      RandomSource random = player.getRandom();
      int phrase = random.nextInt(6);
      data.putInt("Phrase", phrase);
      data.putInt("FalseCounter", (phrase + 1 + random.nextInt(5)) % 6);
      QuestHelper.pickDestination(player, this.id, 140, 220);
      Vec3 dest = QuestHelper.destination(player, this.id);
      data.putDouble("StartDist", dest == null ? 180.0 : QuestHelper.horizontalDistance(player, dest));
      data.putLong("NextLeak", player.level().getGameTime() + 600L);
      QuestHelper.give(player, this.artifact());
   }

   private ItemStack artifact() {
      return QuestHelper.questItem(Items.ECHO_SHARD, this.id, "artifact", this.key("artifact_name"), this.key("artifact_lore"));
   }

   private boolean carrying(ServerPlayer player) {
      return QuestHelper.hasItem(player, s -> QuestHelper.isQuestItem(s, this.id, "artifact"));
   }

   private Component phrase(int index) {
      return Component.translatable(this.key("phrase." + index)).withStyle(ChatFormatting.AQUA);
   }

   private Component counter(int index) {
      return Component.translatable(this.key("counter." + index)).withStyle(ChatFormatting.AQUA);
   }

   @Override
   protected Object[] stageArgs(ServerPlayer player, int stage) {
      CompoundTag data = this.data(player);

      return switch (stage) {
         case 0 -> new Object[]{
            QuestHelper.coords(QuestHelper.destination(player, this.id)), this.phrase(data.getInt("Phrase")), this.counter(data.getInt("Phrase"))
         };
         case 1 -> new Object[]{this.phrase(data.getInt("Phrase")), this.counter(data.getInt("Phrase"))};
         default -> new Object[0];
      };
   }

   @Override
   protected void slowTick(ServerPlayer player, int stage) {
      CompoundTag data = this.data(player);
      Vec3 dest = QuestHelper.destination(player, this.id);
      if (dest != null) {
         boolean carrying = this.carrying(player);
         if (carrying && player.level().getGameTime() >= data.getLong("NextLeak")) {
            this.leak(player);
            data.putLong("NextLeak", player.level().getGameTime() + 600L + player.getRandom().nextInt(700));
         }

         if (stage == 0) {
            double distance = QuestHelper.horizontalDistance(player, dest);
            if (!data.getBoolean("Ambushed") && carrying && distance < data.getDouble("StartDist") * 0.55) {
               this.ambush(player);
               data.putBoolean("Ambushed", true);
            }

            if (QuestHelper.nearLoaded(player, dest, 40.0)) {
               this.spawnContacts(player, dest);
               this.narrate(player, this.key("arrive"), new Object[0]);
               this.setStage(player, 1);
            }
         } else if (stage == 1 && QuestHelper.nearLoaded(player, dest, 24.0) && QuestHelper.questNpcs(player, this.id, "contact_true").isEmpty()) {
            this.spawnContacts(player, dest);
         }

         if (!carrying && stage < 2 && player.tickCount % 200 == 0) {
            this.actionbar(player, Component.translatable(this.key("lost_artifact")).withColor(16733986));
         }
      }
   }

   private void leak(ServerPlayer player) {
      switch (player.getRandom().nextInt(4)) {
         case 0:
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
            break;
         case 1:
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
            break;
         case 2:
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            break;
         default:
            player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 0));
      }

      player.playNotifySound(SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.AMBIENT, 0.4F, 1.6F);
      this.narrate(player, this.key("whisper." + player.getRandom().nextInt(4)), new Object[0]);
   }

   private void ambush(ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      Vec3 back = player.position().subtract(player.getLookAngle().multiply(12.0, 0.0, 12.0));
      int sequence = QuestHelper.enemySequence(player, 9, 4);
      String pathway = QuestHelper.randomPathway(player.getRandom());

      for (int i = 0; i < 2; i++) {
         Vec3 at = QuestHelper.surface(level, back, 3, player.getRandom());
         BeyonderNPCEntity collector = QuestHelper.spawnNpc(level, at, true, pathway, sequence, player, this.id, "collector");
         collector.setCustomName(Component.translatable(this.key("collector_name")).withStyle(ChatFormatting.DARK_RED));
         collector.setTarget(player);
      }

      this.narrate(player, this.key("ambush"), new Object[0]);
   }

   private void spawnContacts(ServerPlayer player, Vec3 dest) {
      ServerLevel level = player.serverLevel();
      RandomSource random = player.getRandom();

      for (String role : new String[]{"contact_true", "contact_false"}) {
         Vec3 at = QuestHelper.surface(level, dest, 4, random);
         BeyonderNPCEntity contact = QuestHelper.spawnNpc(
            level,
            at,
            false,
            QuestHelper.randomPathway(random),
            role.equals("contact_true") ? 7 : QuestHelper.enemySequence(player, 8, 4),
            player,
            this.id,
            role
         );
         contact.setCustomName(Component.translatable(this.key("contact_name")).withStyle(ChatFormatting.GRAY));
      }
   }

   private boolean isContact(ServerPlayer player, LivingEntity talker) {
      return QuestHelper.hasRole(talker, player, this.id, "contact_true") || QuestHelper.hasRole(talker, player, this.id, "contact_false");
   }

   @Nullable
   @Override
   public DialogueView takeOverDialogue(ServerPlayer player, LivingEntity talker) {
      if (!this.isContact(player, talker)) {
         return null;
      } else {
         DialogueView view = this.view(talker);
         view.say(this.key("contact.greet"));
         this.contactOptions(player, view);
         return view;
      }
   }

   private void contactOptions(ServerPlayer player, DialogueView view) {
      view.option(this.option("phrase"), this.key("option.phrase"), 0, this.phrase(this.data(player).getInt("Phrase")));
      if (this.carrying(player)) {
         view.option(this.option("hand"), this.key("option.hand"), 1);
      }

      view.option(this.option("accuse"), this.key("option.accuse"), 4);
      view.option(DialogueOption.leave());
   }

   @Nullable
   @Override
   public DialogueView onDialogue(ServerPlayer player, LivingEntity talker, String node) {
      if (this.stage(player) == 1 && this.isContact(player, talker) && talker instanceof BeyonderNPCEntity contact) {
         boolean real = QuestHelper.hasRole(talker, player, this.id, "contact_true");
         CompoundTag data = this.data(player);
         DialogueView view = this.view(talker);
         switch (node) {
            case "phrase":
               int counter = real ? data.getInt("Phrase") : data.getInt("FalseCounter");
               view.say(this.key("contact.counter"), this.counter(counter));
               this.contactOptions(player, view);
               break;
            case "hand":
               if (!QuestHelper.take(player, s -> QuestHelper.isQuestItem(s, this.id, "artifact"), 1)) {
                  return null;
               }

               if (real) {
                  view.say(this.key("contact.thanks"));
                  view.option(DialogueOption.leave());
                  QuestManager.progressQuest(player, this.id, 1.0F);
               } else {
                  view.say(this.key("impostor.gloat"));
                  view.option(DialogueOption.leave());
                  contact.getPersistentData().putBoolean("lotm_holds_artifact", true);
                  this.turnHostile(player, contact);
               }
               break;
            case "accuse":
               if (real) {
                  view.say(this.key("contact.offended"));
                  this.contactOptions(player, view);
               } else {
                  view.say(this.key("impostor.caught"));
                  view.option(DialogueOption.leave());
                  this.turnHostile(player, contact);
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

   private void turnHostile(ServerPlayer player, BeyonderNPCEntity impostor) {
      impostor.setCustomName(Component.translatable(this.key("impostor_name")).withStyle(ChatFormatting.DARK_RED));
      impostor.setHostile(true);
      impostor.setTarget(player);
      this.data(player).putInt("Stage", 2);
      player.sendSystemMessage(Component.translatable("lotm.quest.new_objective").withColor(5025616).append(this.getDescription(player).withColor(10868391)));
   }

   @Override
   protected void onLivingDeath(ServerPlayer player, LivingEntity entity) {
      if (this.stage(player) == 2 && QuestHelper.hasRole(entity, player, this.id, "contact_false")) {
         if (entity.getPersistentData().getBoolean("lotm_holds_artifact")) {
            entity.spawnAtLocation(this.artifact());
            this.narrate(player, this.key("recovered"), new Object[0]);
         }

         this.setStage(player, 1);
      }
   }

   @Override
   public void onEnd(ServerPlayer player, boolean completed) {
      super.onEnd(player, completed);
      QuestHelper.removeAll(player, s -> QuestHelper.isQuestItem(s, this.id, "artifact"));
   }
}
