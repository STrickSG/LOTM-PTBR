package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.abilities.white_tower.MysticArtsAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtCaster;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.ArtModifier;
import de.jakob.lotm.beyonders.abilities.white_tower.arts.MysticArt;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class SpellParchmentItem extends Item {
   public static final String ART = "lotmcraft_art";
   public static final float POWER = 0.3F;
   public static final int INCANTATION = 40;

   public SpellParchmentItem(Properties properties) {
      super(properties);
   }

   public static ItemStack write(ItemStack stack, MysticArt art) {
      CompoundTag tag = new CompoundTag();
      tag.put("lotmcraft_art", art.save());
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(art.getName()).withStyle(ChatFormatting.AQUA));
      return stack;
   }

   public static MysticArt read(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (data == null) {
         return null;
      } else {
         CompoundTag tag = data.copyTag();
         return tag.contains("lotmcraft_art") ? MysticArt.load(tag.getCompound("lotmcraft_art")) : null;
      }
   }

   private static float cost(MysticArt art) {
      return MysticArt.cost(art.complexity(0.0F)) * 0.3F;
   }

   @NotNull
   public InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (read(stack) == null) {
         return InteractionResultHolder.fail(stack);
      } else {
         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      }
   }

   public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
      return 40;
   }

   @NotNull
   public UseAnim getUseAnimation(@NotNull ItemStack stack) {
      return UseAnim.BOW;
   }

   @NotNull
   public ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
         MysticArt art = read(stack);
         if (art == null) {
            return stack;
         } else {
            boolean free = player.hasInfiniteMaterials();
            if (art.has(ArtModifier.INCANTATION) && !free && !MysticArtsAbility.material(player, art.getMaterial())) {
               AbilityUtil.sendActionBar(
                  player,
                  Component.translatable(
                        "ability.lotmcraft.mystic_arts.no_material",
                        new Object[]{Component.translatable("gui.lotmcraft.grimoire.material." + art.getMaterial())}
                     )
                     .withStyle(ChatFormatting.GRAY)
               );
               return stack;
            } else {
               float cost = cost(art);
               int levels = Math.max(1, Math.round(cost / 20.0F));
               if (!free) {
                  if (BeyonderData.isBeyonder(player)) {
                     if (BeyonderData.getSpirituality(player) < cost) {
                        AbilityUtil.sendActionBar(
                           player,
                           Component.translatable("ability.lotmcraft.mystic_arts.no_spirituality", new Object[]{Math.round(cost)})
                              .withStyle(ChatFormatting.GRAY)
                        );
                        return stack;
                     }
                  } else if (player.experienceLevel < levels) {
                     AbilityUtil.sendActionBar(
                        player, Component.translatable("item.lotmcraft.spell_parchment.no_experience", new Object[]{levels}).withStyle(ChatFormatting.GRAY)
                     );
                     return stack;
                  }
               }

               if (!ArtCaster.cast(serverLevel, player, art, 0.0F, 0.3F, art.has(ArtModifier.INCANTATION))) {
                  AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.mystic_arts.no_target").withStyle(ChatFormatting.GRAY));
                  return stack;
               } else {
                  if (!free) {
                     if (BeyonderData.isBeyonder(player)) {
                        BeyonderData.reduceSpirituality(player, cost);
                     } else {
                        player.giveExperienceLevels(-levels);
                     }
                  }

                  serverLevel.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.6F);
                  stack.consume(1, player);
                  return stack;
               }
            }
         }
      } else {
         return stack;
      }
   }

   public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
      MysticArt art = read(stack);
      if (art == null) {
         tooltip.add(Component.translatable("item.lotmcraft.spell_parchment.blank").withStyle(ChatFormatting.GRAY));
      } else {
         tooltip.add(
            Component.translatable(
                  "item.lotmcraft.spell_parchment.art",
                  new Object[]{Component.translatable(art.getShape().key()), Component.translatable(art.getComponent().key())}
               )
               .withStyle(ChatFormatting.GRAY)
         );
         tooltip.add(Component.translatable("item.lotmcraft.spell_parchment.usage", new Object[]{2}).withStyle(ChatFormatting.DARK_GRAY));
      }
   }
}
