package de.jakob.lotm.faction.shop;

import de.jakob.lotm.item.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class Money {
   public static final int SOLI_PER_POUND = 20;

   private Money() {
   }

   public static long balance(Player player) {
      return count(player, (Item)ModItems.ONE_SOLI.get()) + count(player, (Item)ModItems.ONE_POUND.get()) * 20L;
   }

   public static boolean pay(Player player, long soli) {
      if (soli <= 0L) {
         return true;
      } else if (balance(player) < soli) {
         return false;
      } else {
         long remaining = soli - remove(player, (Item)ModItems.ONE_SOLI.get(), soli);
         if (remaining > 0L) {
            long pounds = (remaining + 20L - 1L) / 20L;
            remove(player, (Item)ModItems.ONE_POUND.get(), pounds);
            long change = pounds * 20L - remaining;
            if (change > 0L) {
               player.getInventory().placeItemBackInInventory(new ItemStack((ItemLike)ModItems.ONE_SOLI.get(), (int)change));
            }
         }

         return true;
      }
   }

   public static String format(long soli) {
      long pounds = soli / 20L;
      long rest = soli % 20L;
      if (pounds == 0L) {
         return rest + "s";
      } else {
         return rest == 0L ? "£" + pounds : "£" + pounds + " " + rest + "s";
      }
   }

   private static long count(Player player, Item item) {
      Inventory inv = player.getInventory();
      long total = 0L;

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack stack = inv.getItem(i);
         if (stack.is(item)) {
            total += stack.getCount();
         }
      }

      return total;
   }

   private static long remove(Player player, Item item, long amount) {
      Inventory inv = player.getInventory();
      long removed = 0L;

      for (int i = 0; i < inv.getContainerSize() && removed < amount; i++) {
         ItemStack stack = inv.getItem(i);
         if (stack.is(item)) {
            int take = (int)Math.min((long)stack.getCount(), amount - removed);
            stack.shrink(take);
            removed += take;
         }
      }

      inv.setChanged();
      return removed;
   }
}
