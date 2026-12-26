package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.abilities.black_emperor.FrenziedSwordAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class FrenziedSwordItem extends SwordItem {
   public FrenziedSwordItem(Properties properties) {
      super(Tiers.NETHERITE, properties.stacksTo(1).attributes(SwordItem.createAttributes(Tiers.NETHERITE, 8, -2.4F)));
   }

   @NotNull
   public InteractionResultHolder<ItemStack> use(Level level, Player player, @NotNull InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.success(stack);
      } else if (level instanceof ServerLevel serverLevel) {
         if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
         } else if (!FrenziedSwordAbility.slash(serverLevel, player)) {
            return InteractionResultHolder.fail(stack);
         } else {
            player.getCooldowns().addCooldown(this, 40);
            return InteractionResultHolder.consume(stack);
         }
      } else {
         return InteractionResultHolder.pass(stack);
      }
   }

   public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
      if (level.isClientSide()) {
         return;
      }
      if (!(entity instanceof Player player && FrenziedSwordAbility.owns(player, stack))) {
         stack.setCount(0);
      }
   }

   public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
      if (!entity.level().isClientSide()) {
         entity.discard();
      }

      return true;
   }

   public boolean isFoil(@NotNull ItemStack stack) {
      return true;
   }
}
