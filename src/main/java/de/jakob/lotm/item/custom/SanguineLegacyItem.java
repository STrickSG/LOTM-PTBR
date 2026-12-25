package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.abilities.moon.MoonMobs;
import de.jakob.lotm.beyonders.abilities.moon.MoonUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AdvancementUtil;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class SanguineLegacyItem extends Item {
   private static final String[] RANKS = new String[]{"queen", "princess", "duke", "marquis", "earl", "viscount", "baron", "adult", "juvenile", "juvenile"};

   public SanguineLegacyItem(Properties properties) {
      super(properties);
   }

   public static ItemStack of(int sequence) {
      ItemStack stack = new ItemStack((ItemLike)ModItems.SANGUINE_LEGACY.get());
      stack.set(ModDataComponents.BLOOD_SEQUENCE, sequence);
      stack.set(ModDataComponents.BLOOD_PATHWAY, "moon");
      return stack;
   }

   public static int sequence(ItemStack stack) {
      Integer seq = (Integer)stack.get(ModDataComponents.BLOOD_SEQUENCE);
      return seq == null ? 7 : Math.clamp((long)seq.intValue(), 0, 9);
   }

   @NotNull
   public Component getName(@NotNull ItemStack stack) {
      return Component.translatable(
            "item.lotmcraft.sanguine_legacy.named", new Object[]{Component.translatable("lotm.moon.sanguine." + RANKS[sequence(stack)])}
         )
         .withColor(-706485);
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.lotmcraft.sanguine_legacy.sequence", new Object[]{sequence(stack)}).withStyle(ChatFormatting.DARK_RED));
      tooltip.add(Component.translatable("item.lotmcraft.sanguine_legacy.hint").withStyle(ChatFormatting.GRAY));
   }

   @NotNull
   public InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
      player.startUsingItem(hand);
      return InteractionResultHolder.consume(player.getItemInHand(hand));
   }

   public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
      return 32;
   }

   @NotNull
   public UseAnim getUseAnimation(@NotNull ItemStack stack) {
      return UseAnim.EAT;
   }

   @NotNull
   public ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof Player player) {
         int seq = sequence(stack);
         if (!BeyonderData.isBeyonder(player) && seq == 7) {
            BeyonderData.setBeyonder(player, "moon", 7);
            AdvancementUtil.sendAscension(player, "moon", 7, 60, 1);
            serverLevel.sendParticles(MoonUtil.BLOOD_DUST, player.getX(), player.getY(1.0), player.getZ(), 60, 0.5, 1.0, 0.5, 0.05);
            MoonUtil.msg(player, "lotm.moon.sanguine.embraced");
         } else {
            AdvancementUtil.advance(player, "moon", seq);
         }

         serverLevel.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0F, 0.5F);
         if (!player.getAbilities().instabuild) {
            stack.shrink(1);
         }

         return stack;
      } else {
         return stack;
      }
   }

   @NotNull
   public InteractionResult interactLivingEntity(@NotNull ItemStack stack, @NotNull Player player, @NotNull LivingEntity target, @NotNull InteractionHand hand) {
      if (!(target instanceof Mob mob && !(target instanceof Player))) {
         return InteractionResult.PASS;
      } else if (player.level() instanceof ServerLevel level) {
         int var8 = sequence(stack);
         if (BeyonderData.isBeyonder(mob) && BeyonderData.getSequence(mob) <= var8) {
            return InteractionResult.FAIL;
         } else {
            if (var8 < 7) {
               level.sendParticles(MoonUtil.BLOOD_DUST, mob.getX(), mob.getY(0.6), mob.getZ(), 40, 0.4, 0.5, 0.4, 0.08);
               mob.hurt(ModDamageTypes.source(level, ModDamageTypes.LOOSING_CONTROL, player), Float.MAX_VALUE);
            } else {
               MoonMobs.makeBeyonder(mob, "moon", var8, false);
               level.sendParticles(MoonUtil.CRIMSON_DUST, mob.getX(), mob.getY(0.6), mob.getZ(), 30, 0.4, 0.5, 0.4, 0.04);
            }

            level.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 0.6F);
            if (!player.getAbilities().instabuild) {
               stack.shrink(1);
            }

            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }
}
