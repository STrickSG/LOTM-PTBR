package de.jakob.lotm.beyonders.quest.impl;

import de.jakob.lotm.beyonders.quest.Quest;
import de.jakob.lotm.beyonders.quest.QuestManager;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class KillMobsQuest extends Quest {
   private final int amount;
   private final Class<? extends LivingEntity> target;
   private final int weakestGiver;

   public KillMobsQuest(String id, int amount, int sequence, Class<? extends LivingEntity> target, int weakestGiver) {
      super(id, sequence);
      this.amount = amount;
      this.target = target;
      this.weakestGiver = weakestGiver;
   }

   @Override
   public List<ItemStack> getRewards(ServerPlayer player) {
      return new ArrayList<>(this.currencyRewardForSequence(this.sequence, new Random()));
   }

   @Override
   public float getDigestionReward() {
      return 0.18F;
   }

   @Override
   public boolean canGiveQuest(BeyonderNPCEntity npc) {
      return BeyonderData.getSequence(npc) >= this.weakestGiver;
   }

   @Override
   public MutableComponent getDescription() {
      return Component.translatable("lotm.quest.impl." + this.id + ".description", new Object[]{this.amount});
   }

   @Override
   public MutableComponent getPitch(BeyonderNPCEntity npc) {
      return Component.translatable("lotm.quest.impl." + this.id + ".pitch", new Object[]{this.amount});
   }

   @Override
   protected void onPlayerKillLiving(ServerPlayer player, LivingEntity victim) {
      if (this.target.isInstance(victim)) {
         QuestManager.progressQuest(player, this.id, 1.0F / this.amount);
      }
   }
}
