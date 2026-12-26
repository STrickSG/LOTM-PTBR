package de.jakob.lotm.beyonders.quest.impl;

import de.jakob.lotm.beyonders.quest.Quest;
import de.jakob.lotm.beyonders.quest.QuestHelper;
import de.jakob.lotm.beyonders.quest.QuestManager;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueOption;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueView;
import de.jakob.lotm.beyonders.quest.dialogue.NpcDialogue;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class FetchItemsQuest extends Quest {
   private final Item item;
   private final int amount;

   public FetchItemsQuest(String id, int sequence, Item item, int amount) {
      super(id, sequence);
      this.item = item;
      this.amount = amount;
   }

   @Override
   public List<ItemStack> getRewards(ServerPlayer player) {
      return new ArrayList<>(this.currencyRewardForSequence(this.sequence, new Random()));
   }

   @Override
   public float getDigestionReward() {
      return 0.15F;
   }

   @Override
   public boolean needsGiver() {
      return true;
   }

   private Component itemName() {
      return this.item.getDescription();
   }

   @Override
   public MutableComponent getDescription() {
      return Component.translatable("lotm.quest.impl." + this.id + ".description", new Object[]{this.amount, this.itemName()});
   }

   @Override
   public MutableComponent getDescription(ServerPlayer player) {
      MutableComponent text = this.getDescription();
      if (QuestHelper.data(player, this.id).hasUUID("Giver")) {
         text.append(" ")
            .append(
               Component.translatable("lotm.quest.return_to", new Object[]{QuestHelper.giverName(player, this.id), QuestHelper.giverCoords(player, this.id)})
            );
      }

      return text;
   }

   @Override
   public MutableComponent getPitch(BeyonderNPCEntity npc) {
      return Component.translatable("lotm.quest.impl." + this.id + ".pitch", new Object[]{this.amount, this.itemName()});
   }

   @Override
   public void addDialogueOptions(ServerPlayer player, LivingEntity talker, DialogueView view) {
      if (QuestHelper.isGiver(player, this.id, talker)) {
         view.option(this.option("hand_in"), "lotm.quest.fetch.hand_in", 1, this.amount, this.itemName());
      }
   }

   @Nullable
   @Override
   public DialogueView onDialogue(ServerPlayer player, LivingEntity talker, String node) {
      if (node.equals("hand_in") && QuestHelper.isGiver(player, this.id, talker)) {
         DialogueView view = new DialogueView(NpcDialogue.speaker(talker));
         Predicate<ItemStack> plain = stack -> stack.is(this.item) && !stack.has(DataComponents.CUSTOM_NAME);
         if (QuestHelper.take(player, plain, this.amount)) {
            view.say("lotm.quest.impl." + this.id + ".thanks");
            view.option(DialogueOption.leave());
            QuestManager.progressQuest(player, this.id, 1.0F);
         } else {
            int have = QuestHelper.count(player, plain);
            view.say("lotm.quest.fetch.short", this.amount - have, this.itemName());
            if (talker instanceof BeyonderNPCEntity npc) {
               NpcDialogue.rootOptions(view, player, npc);
            } else {
               view.option(DialogueOption.leave());
            }
         }

         return view;
      } else {
         return null;
      }
   }
}
