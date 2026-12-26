package de.jakob.lotm.beyonders.quest.impl.staged;

import de.jakob.lotm.beyonders.potions.PotionRecipeItem;
import de.jakob.lotm.beyonders.potions.PotionRecipeItemHandler;
import de.jakob.lotm.beyonders.quest.QuestHelper;
import de.jakob.lotm.beyonders.quest.QuestManager;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueOption;
import de.jakob.lotm.beyonders.quest.dialogue.DialogueView;
import de.jakob.lotm.beyonders.quest.dialogue.NpcPersonality;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.util.BeyonderData;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public class NextSequenceQuest extends StagedQuest {
   private static final String LOST = "lost";
   private static final float SUCCESS_CHANCE = 0.65F;
   private static final Map<String, NextSequenceQuest.Need[]> NEEDS = Map.ofEntries(
      Map.entry("sun", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.GLOWSTONE_DUST, 8), new NextSequenceQuest.Need(Items.HONEYCOMB, 4)}),
      Map.entry(
         "tyrant",
         new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.PRISMARINE_SHARD, 6), new NextSequenceQuest.Need(Items.PRISMARINE_CRYSTALS, 4)}
      ),
      Map.entry(
         "visionary", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.AMETHYST_SHARD, 6), new NextSequenceQuest.Need(Items.ENDER_PEARL, 2)}
      ),
      Map.entry("hanged_man", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.INK_SAC, 6), new NextSequenceQuest.Need(Items.ROTTEN_FLESH, 10)}),
      Map.entry("darkness", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.INK_SAC, 8), new NextSequenceQuest.Need(Items.PHANTOM_MEMBRANE, 2)}),
      Map.entry("fool", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.FEATHER, 8), new NextSequenceQuest.Need(Items.AMETHYST_SHARD, 4)}),
      Map.entry("door", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.ENDER_PEARL, 3), new NextSequenceQuest.Need(Items.REDSTONE, 8)}),
      Map.entry("error", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.SPIDER_EYE, 4), new NextSequenceQuest.Need(Items.GOLD_NUGGET, 16)}),
      Map.entry("demoness", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.SPIDER_EYE, 6), new NextSequenceQuest.Need(Items.STRING, 12)}),
      Map.entry("red_priest", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.BLAZE_POWDER, 4), new NextSequenceQuest.Need(Items.IRON_INGOT, 6)}),
      Map.entry("mother", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.GLOW_BERRIES, 8), new NextSequenceQuest.Need(Items.BONE_MEAL, 12)}),
      Map.entry(
         "abyss", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.ROTTEN_FLESH, 12), new NextSequenceQuest.Need(Items.FERMENTED_SPIDER_EYE, 2)}
      ),
      Map.entry(
         "wheel_of_fortune", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.RABBIT_FOOT, 1), new NextSequenceQuest.Need(Items.GOLD_INGOT, 4)}
      ),
      Map.entry("death", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.BONE, 12), new NextSequenceQuest.Need(Items.SOUL_SAND, 4)}),
      Map.entry("justiciar", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.IRON_INGOT, 8), new NextSequenceQuest.Need(Items.PAPER, 8)}),
      Map.entry("black_emperor", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.GOLD_INGOT, 6), new NextSequenceQuest.Need(Items.EMERALD, 2)}),
      Map.entry(
         "twilight_giant", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.IRON_INGOT, 10), new NextSequenceQuest.Need(Items.COPPER_INGOT, 8)}
      ),
      Map.entry("paragon", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.COPPER_INGOT, 10), new NextSequenceQuest.Need(Items.REDSTONE, 12)}),
      Map.entry("hermit", new NextSequenceQuest.Need[]{new NextSequenceQuest.Need(Items.PAPER, 10), new NextSequenceQuest.Need(Items.AMETHYST_SHARD, 4)})
   );
   private static final NextSequenceQuest.Need[] DEFAULT_NEEDS = new NextSequenceQuest.Need[]{
      new NextSequenceQuest.Need(Items.GLOWSTONE_DUST, 6), new NextSequenceQuest.Need(Items.AMETHYST_SHARD, 4)
   };

   public NextSequenceQuest(String id, int sequence) {
      super(id, sequence, 6, 0.4F);
   }

   @Override
   public boolean needsGiver() {
      return true;
   }

   @Override
   public boolean canGiveQuest(BeyonderNPCEntity npc) {
      int seq = BeyonderData.getSequence(npc);
      return seq >= 4 && seq <= 8 && !QuestHelper.isQuestNpc(npc);
   }

   @Override
   public void startQuest(ServerPlayer player, @Nullable BeyonderNPCEntity giver) {
      String pathway = giver == null ? "" : BeyonderData.getPathway(giver);
      NextSequenceQuest.Need[] needs = NEEDS.getOrDefault(pathway, DEFAULT_NEEDS);
      CompoundTag data = this.data(player);

      for (int i = 0; i < 2; i++) {
         data.putString("Item" + i, BuiltInRegistries.ITEM.getKey(needs[i].item()).toString());
         data.putInt("Count" + i, needs[i].count());
      }
   }

   private Item item(CompoundTag data, int i) {
      return (Item)BuiltInRegistries.ITEM.get(ResourceLocation.parse(data.getString("Item" + i).isEmpty() ? "minecraft:air" : data.getString("Item" + i)));
   }

   private static Predicate<ItemStack> plain(Item item) {
      return stack -> stack.is(item) && !stack.has(DataComponents.CUSTOM_NAME);
   }

   @Override
   protected Object[] stageArgs(ServerPlayer player, int stage) {
      CompoundTag data = this.data(player);
      return stage == 0
         ? new Object[]{
            data.getInt("Count0"),
            this.item(data, 0).getDescription(),
            data.getInt("Count1"),
            this.item(data, 1).getDescription(),
            QuestHelper.giverName(player, this.id),
            QuestHelper.giverCoords(player, this.id)
         }
         : new Object[]{Component.literal(data.getString("GiverName")).withStyle(ChatFormatting.DARK_RED)};
   }

   @Override
   public void addDialogueOptions(ServerPlayer player, LivingEntity talker, DialogueView view) {
      if (this.stage(player) == 0 && QuestHelper.isGiver(player, this.id, talker)) {
         view.option(this.option("hand_in"), this.key("option.hand_in"), 1);
      }
   }

   @Nullable
   @Override
   public DialogueView onDialogue(ServerPlayer player, LivingEntity talker, String node) {
      if (this.stage(player) == 0 && QuestHelper.isGiver(player, this.id, talker) && talker instanceof BeyonderNPCEntity giver) {
         CompoundTag data = this.data(player);
         DialogueView view = this.view(talker);
         switch (node) {
            case "hand_in":
               Item a = this.item(data, 0);
               Item b = this.item(data, 1);
               int ca = data.getInt("Count0");
               int cb = data.getInt("Count1");
               if (QuestHelper.count(player, plain(a)) < ca || QuestHelper.count(player, plain(b)) < cb) {
                  view.say(this.key("giver.short"), ca, a.getDescription(), cb, b.getDescription());
                  view.option(DialogueOption.leave());
                  return view;
               }

               QuestHelper.take(player, plain(a), ca);
               QuestHelper.take(player, plain(b), cb);
               data.putBoolean("Delivered", true);
               view.narrate(this.key("brewing"));
               view.say(this.key("giver.ask_guard"));
               view.option(this.option("stay"), this.key("option.stay"), 1);
               view.option(this.option("stop"), this.key("option.stop"), 0);
               break;
            case "stop":
               if (!data.getBoolean("Delivered")) {
                  return null;
               }

               view.say(this.key("giver.wait"));
               view.option(DialogueOption.leave());
               QuestManager.progressQuest(player, this.id, 1.0F);
               break;
            case "stay":
               if (!data.getBoolean("Delivered")) {
                  return null;
               }

               view.narrate(this.key("drinks"));
               if (player.getRandom().nextFloat() < 0.65F) {
                  this.advance(player, giver, view);
               } else {
                  this.loseControl(player, giver, view);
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

   private void advance(ServerPlayer player, BeyonderNPCEntity giver, DialogueView view) {
      String pathway = BeyonderData.getPathway(giver);
      int old = BeyonderData.getSequence(giver);
      giver.setPathwayAndSequence(pathway, old - 1);
      if (giver.level() instanceof ServerLevel level) {
         level.sendParticles(ParticleTypes.END_ROD, giver.getX(), giver.getY() + 1.0, giver.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
         level.playSound(null, giver.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0F, 0.7F);
      }

      String sequenceName = BeyonderData.pathwayInfos.containsKey(pathway) ? BeyonderData.pathwayInfos.get(pathway).getSequenceName(old - 1) : "";
      view.say(this.key("giver.success"), sequenceName);
      PotionRecipeItem recipe = PotionRecipeItemHandler.selectRecipeOfPathwayAndSequence(pathway, old);
      if (recipe != null) {
         List<ItemStack> rewards = new ArrayList<>(QuestHelper.component(player).getLockedQuestRewards().getOrDefault(this.id, List.of()));
         rewards.add(new ItemStack(recipe));
         QuestHelper.component(player).getLockedQuestRewards().put(this.id, rewards);
      }

      view.option(DialogueOption.leave());
      QuestManager.progressQuest(player, this.id, 1.0F);
   }

   private void loseControl(ServerPlayer player, BeyonderNPCEntity giver, DialogueView view) {
      view.narrate(this.key("lost_control"));
      view.option(DialogueOption.leave());
      CompoundTag data = this.data(player);
      data.remove("Giver");
      QuestHelper.markQuestNpc(giver, player, this.id, "lost");
      giver.setQuestId("");
      giver.setTrades(new CompoundTag());
      giver.setCustomName(Component.translatable(this.key("lost_name"), new Object[]{NpcPersonality.name(giver)}).withStyle(ChatFormatting.DARK_RED));
      giver.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 12000, 1));
      giver.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12000, 0));
      giver.setHostile(true);
      giver.setTarget(player);
      if (giver.level() instanceof ServerLevel level) {
         level.sendParticles(ParticleTypes.SQUID_INK, giver.getX(), giver.getY() + 1.0, giver.getZ(), 50, 0.4, 0.8, 0.4, 0.05);
         level.playSound(null, giver.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 0.8F, 1.3F);
      }

      data.putInt("Stage", 1);
      player.sendSystemMessage(Component.translatable("lotm.quest.new_objective").withColor(5025616).append(this.getDescription(player).withColor(10868391)));
   }

   @Override
   protected void onLivingDeath(ServerPlayer player, LivingEntity entity) {
      if (this.stage(player) == 1 && QuestHelper.hasRole(entity, player, this.id, "lost")) {
         this.narrate(player, this.key("at_rest"), new Object[0]);
         QuestManager.progressQuest(player, this.id, 1.0F);
      }
   }

   @Override
   public void onEnd(ServerPlayer player, boolean completed) {
      for (LivingEntity npc : QuestHelper.questNpcs(player, this.id, null)) {
         npc.getPersistentData().remove("lotm_quest_owner");
         npc.getPersistentData().remove("lotm_quest_keep");
      }
   }

   private record Need(Item item, int count) {
   }
}
