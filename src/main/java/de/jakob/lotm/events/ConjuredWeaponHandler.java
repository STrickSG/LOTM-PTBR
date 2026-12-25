package de.jakob.lotm.events;

import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.item.custom.ConjuredWeaponItem;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Close;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public class ConjuredWeaponHandler {
   private static final String CREATOR_TAG = "lotm_conjured_creator";

   public static void bind(ItemStack stack, Player creator) {
      CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putUUID("lotm_conjured_creator", creator.getUUID()));
   }

   public static boolean isConjured(ItemStack stack) {
      return stack.is((Item)ModItems.SWORD_OF_DARKNESS.get())
         || stack.is((Item)ModItems.CONJURED_SWORD.get())
         || stack.is((Item)ModItems.CONJURED_WHIP.get())
         || stack.is((Item)ModItems.LAVA_SWORD.get())
         || ConjuredWeaponItem.isConjured(stack);
   }

   private static boolean misplaced(ItemStack stack, UUID holder) {
      if (!isConjured(stack)) {
         return false;
      } else {
         CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
         if (holder != null && data != null) {
            CompoundTag tag = data.copyTag();
            return !tag.hasUUID("lotm_conjured_creator") || !tag.getUUID("lotm_conjured_creator").equals(holder);
         } else {
            return true;
         }
      }
   }

   private static boolean clear(Container container, UUID holder) {
      boolean changed = false;

      for (int i = 0; i < container.getContainerSize(); i++) {
         if (misplaced(container.getItem(i), holder)) {
            container.setItem(i, ItemStack.EMPTY);
            changed = true;
         }
      }

      if (changed) {
         container.setChanged();
      }

      return changed;
   }

   private static void sweep(ServerPlayer player, AbstractContainerMenu menu) {
      boolean changed = clear(player.getInventory(), player.getUUID());
      if (misplaced(menu.getCarried(), player.getUUID())) {
         menu.setCarried(ItemStack.EMPTY);
         changed = true;
      }

      for (Slot slot : menu.slots) {
         if (misplaced(slot.getItem(), slot.container instanceof Inventory inventory ? inventory.player.getUUID() : null)) {
            slot.set(ItemStack.EMPTY);
            changed = true;
         }
      }

      if (changed) {
         menu.broadcastChanges();
         menu.sendAllDataToRemote();
      }
   }

   @SubscribeEvent
   public static void onContainerOpen(Open event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sweep(player, event.getContainer());
      }
   }

   @SubscribeEvent
   public static void onContainerClose(Close event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sweep(player, event.getContainer());
      }
   }

   @SubscribeEvent
   public static void onServerTick(Post event) {
      if (event.getServer().getTickCount() % 20 == 0) {
         for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            sweep(player, player.containerMenu);
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         clear(player.getEnderChestInventory(), null);
      }
   }

   @SubscribeEvent
   public static void onEntityJoin(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide() && event.getEntity() instanceof ItemEntity item && isConjured(item.getItem())) {
         event.setCanceled(true);
      }
   }

   private static boolean stores(Entity target) {
      return target instanceof ItemFrame || target instanceof ArmorStand || target instanceof Allay;
   }

   @SubscribeEvent
   public static void onInteract(EntityInteract event) {
      if (isConjured(event.getItemStack()) && stores(event.getTarget())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onInteractSpecific(EntityInteractSpecific event) {
      if (isConjured(event.getItemStack()) && stores(event.getTarget())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRightClickBlock(RightClickBlock event) {
      if (isConjured(event.getItemStack()) && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof DecoratedPotBlock) {
         event.setCanceled(true);
      }
   }
}
