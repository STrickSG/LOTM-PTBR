package de.jakob.lotm.beyonders.quest.impl.staged;

import de.jakob.lotm.beyonders.quest.Quest;
import de.jakob.lotm.beyonders.quest.QuestHelper;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueView;
import de.jakob.lotm.beyonders.quest.dialogue.NpcDialogue;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public abstract class StagedQuest extends Quest {
   private final int rewardSequence;
   private final float digestion;

   protected StagedQuest(String id, int sequence, int rewardSequence, float digestion) {
      super(id, sequence);
      this.rewardSequence = rewardSequence;
      this.digestion = digestion;
   }

   @Override
   public List<ItemStack> getRewards(ServerPlayer player) {
      return new ArrayList<>(this.currencyRewardForSequence(this.rewardSequence, new Random()));
   }

   @Override
   public float getDigestionReward() {
      return this.digestion;
   }

   protected CompoundTag data(ServerPlayer player) {
      return QuestHelper.data(player, this.id);
   }

   protected int stage(ServerPlayer player) {
      return this.data(player).getInt("Stage");
   }

   protected void setStage(ServerPlayer player, int stage) {
      this.data(player).putInt("Stage", stage);
      player.sendSystemMessage(Component.translatable("lotm.quest.new_objective").withColor(5025616).append(this.getDescription(player).withColor(10868391)));
      player.playNotifySound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.8F, 1.2F);
   }

   protected abstract Object[] stageArgs(ServerPlayer var1, int var2);

   @Override
   public MutableComponent getDescription(ServerPlayer player) {
      int stage = this.stage(player);
      return Component.translatable("lotm.quest.impl." + this.id + ".stage" + stage, this.stageArgs(player, stage));
   }

   protected void narrate(ServerPlayer player, String key, Object... args) {
      player.sendSystemMessage(Component.translatable(key, args).withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}));
   }

   protected void actionbar(ServerPlayer player, Component text) {
      player.connection.send(new ClientboundSetActionBarTextPacket(text));
   }

   protected DialogueView view(LivingEntity talker) {
      return new DialogueView(NpcDialogue.speaker(talker));
   }

   protected String key(String suffix) {
      return "lotm.quest.impl." + this.id + "." + suffix;
   }

   @Override
   public final void tick(ServerPlayer player) {
      if (player.tickCount % 20 == 0) {
         this.slowTick(player, this.stage(player));
      }
   }

   protected void slowTick(ServerPlayer player, int stage) {
   }

   @Override
   public void onEnd(ServerPlayer player, boolean completed) {
      QuestHelper.removeQuestNpcs(player, this.id);
   }
}
