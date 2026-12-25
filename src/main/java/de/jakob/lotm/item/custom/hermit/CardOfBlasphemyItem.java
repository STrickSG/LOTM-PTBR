package de.jakob.lotm.item.custom.hermit;

import de.jakob.lotm.beyonders.abilities.hermit.high.HermitWorldData;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.source.HermitPryingSource;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.item.HermitItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.PathwayInfos;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class CardOfBlasphemyItem extends Item {
   public CardOfBlasphemyItem(Properties properties) {
      super(properties);
   }

   public static ItemStack of(String pathway) {
      ItemStack stack = new ItemStack((ItemLike)HermitItems.CARD_OF_BLASPHEMY.get());
      stack.set(ModDataComponents.CARD_PATHWAY, pathway);
      return stack;
   }

   public static String pathway(ItemStack stack) {
      return (String)stack.getOrDefault(ModDataComponents.CARD_PATHWAY, "");
   }

   public static String heldPathway(Player player) {
      for (ItemStack stack : player.getInventory().items) {
         if (stack.getItem() instanceof CardOfBlasphemyItem && !pathway(stack).isEmpty()) {
            return pathway(stack);
         }
      }

      ItemStack off = player.getOffhandItem();
      return off.getItem() instanceof CardOfBlasphemyItem && !pathway(off).isEmpty() ? pathway(off) : null;
   }

   public static boolean carriesCard(Player player) {
      return heldPathway(player) != null;
   }

   public static int color(String pathway) {
      PathwayInfos info = BeyonderData.pathwayInfos.get(pathway);
      return info == null ? 10181872 : info.color();
   }

   @NotNull
   public Component getName(@NotNull ItemStack stack) {
      String p = pathway(stack);
      return (Component)(p.isEmpty()
         ? super.getName(stack)
         : Component.translatable("item.lotmcraft.card_of_blasphemy.named", new Object[]{Component.translatable("lotm.pathway." + p)}).withColor(color(p)));
   }

   public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
      tooltip.add(
         Component.translatable("item.lotmcraft.card_of_blasphemy.tooltip").withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC})
      );
      if ("mother".equals(pathway(stack))) {
         tooltip.add(
            Component.translatable("item.lotmcraft.card_of_blasphemy.mother").withStyle(new ChatFormatting[]{ChatFormatting.DARK_GREEN, ChatFormatting.ITALIC})
         );
      }
   }

   public boolean isFoil(@NotNull ItemStack stack) {
      return !pathway(stack).isEmpty();
   }

   public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
      if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player && player.tickCount % 40 == 0) {
         String p = pathway(stack);
         if (!p.isEmpty()) {
            if (!p.equals(BeyonderData.getPathway(player))) {
               for (Mob mob : serverLevel.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12.0))) {
                  if (mob instanceof Enemy && !BeyonderData.isBeyonder(mob)) {
                     mob.addEffect(new MobEffectInstance(ModEffects.FEAR, 60, 0, false, false));
                     if (mob.getTarget() == player) {
                        mob.setTarget(null);
                     }
                  }
               }
            }

            if ("mother".equals(p) && player.tickCount % 1200 == 0) {
               CorruptionManager.applyCorruption(player, new HermitPryingSource("mother", 3, 0.5F), false);
            }
         }
      }
   }

   public boolean onEntityItemUpdate(@NotNull ItemStack stack, @NotNull ItemEntity item) {
      if (item.level() instanceof ServerLevel level) {
         item.setUnlimitedLifetime();
         if (item.tickCount % 100 != 0) {
            return false;
         } else {
            String p = pathway(stack);
            if (p.isEmpty()) {
               return false;
            } else {
               for (Mob mob : level.getEntitiesOfClass(Mob.class, item.getBoundingBox().inflate(64.0))) {
                  if (BeyonderData.isBeyonder(mob) && p.equals(BeyonderData.getPathway(mob)) && mob.getTarget() == null && !(mob.distanceToSqr(item) < 16.0)) {
                     mob.getNavigation().moveTo(item.getX(), item.getY(), item.getZ(), 0.8);
                  }
               }

               return false;
            }
         }
      } else {
         return false;
      }
   }

   public void onDestroyed(@NotNull ItemEntity item) {
      String p = pathway(item.getItem());
      if (!p.isEmpty() && item.level() instanceof ServerLevel level) {
         HermitWorldData.get(level.getServer()).releaseCard(p);
      }
   }

   public static boolean isCard(LivingEntity entity) {
      return entity instanceof Player p && carriesCard(p);
   }
}
