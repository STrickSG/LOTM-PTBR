package de.jakob.lotm.beyonders.abilities.black_emperor.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class PortableChest {
   private static final String POSITION = "PORTABLE_CHEST_POSITION";
   private static final String PENDING = "PORTABLE_CHEST_PENDING";

   private PortableChest() {
   }

   public static void use(ServerPlayer player) {
      BlockPos pos = AbilityUtil.getTargetBlock(player, AuthoritySupport.reach(player, 8.0), false);
      BlockEntity block = pos == null ? null : player.level().getBlockEntity(pos);
      if (block instanceof Container) {
         mark(player, pos);
      } else {
         open(player);
      }
   }

   private static void mark(ServerPlayer player, BlockPos pos) {
      CompoundTag data = player.getPersistentData();
      String here = key(player.level().dimension(), pos);
      if (here.equals(data.getString("PORTABLE_CHEST_POSITION"))) {
         AuthoritySupport.bar(player, "lotm.black_emperor.portable_chest.this_storage_is_already_portable");
         AbilityUtil.refund(player, LOTMCraft.abilityHandler.getById("definition_authority_ability"));
      } else if (data.contains("PORTABLE_CHEST_POSITION") && !here.equals(data.getString("PORTABLE_CHEST_PENDING"))) {
         data.putString("PORTABLE_CHEST_PENDING", here);
         AuthoritySupport.bar(player, "lotm.black_emperor.portable_chest.use_this_again_to_move");
         AbilityUtil.refund(player, LOTMCraft.abilityHandler.getById("definition_authority_ability"));
      } else {
         data.putString("PORTABLE_CHEST_POSITION", here);
         data.remove("PORTABLE_CHEST_PENDING");
         AuthoritySupport.bar(player, "lotm.black_emperor.portable_chest.this_storage_is_portable_now");
      }
   }

   private static void open(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      String marked = data.getString("PORTABLE_CHEST_POSITION");
      if (marked.isEmpty()) {
         AuthoritySupport.bar(player, "lotm.black_emperor.portable_chest.no_storage_is_defined_as");
         AbilityUtil.refund(player, LOTMCraft.abilityHandler.getById("definition_authority_ability"));
      } else {
         BlockPos pos = blockPos(marked);
         ServerLevel level = level(player, marked);
         if (pos != null && level != null && level.isLoaded(pos)) {
            if (level.getBlockEntity(pos) instanceof Container single) {
               BlockState state = level.getBlockState(pos);
               Container container = state.getBlock() instanceof ChestBlock chest ? ChestBlock.getContainer(chest, state, level, pos, true) : single;
               openChest(player, container == null ? single : container, level, pos);
            } else {
               AuthoritySupport.bar(player, "lotm.black_emperor.portable_chest.the_portable_storage_is_gone");
               AbilityUtil.refund(player, LOTMCraft.abilityHandler.getById("definition_authority_ability"));
            }
         } else {
            AuthoritySupport.bar(player, "lotm.black_emperor.portable_chest.the_portable_storage_stands_in");
            AbilityUtil.refund(player, LOTMCraft.abilityHandler.getById("definition_authority_ability"));
         }
      }
   }

   private static Container current(ServerLevel level, BlockPos pos) {
      if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof Container single) {
         BlockState state = level.getBlockState(pos);
         Container container = state.getBlock() instanceof ChestBlock chest ? ChestBlock.getContainer(chest, state, level, pos, true) : single;
         return container == null ? single : container;
      } else {
         return null;
      }
   }

   private static void openChest(ServerPlayer player, Container container, ServerLevel level, BlockPos pos) {
      int rows = Math.max(1, Math.min(6, (container.getContainerSize() + 8) / 9));
      PortableChest.View view = new PortableChest.View(container, level, pos, rows * 9);

      MenuType<ChestMenu> type = switch (rows) {
         case 1 -> MenuType.GENERIC_9x1;
         case 2 -> MenuType.GENERIC_9x2;
         default -> MenuType.GENERIC_9x3;
         case 4 -> MenuType.GENERIC_9x4;
         case 5 -> MenuType.GENERIC_9x5;
         case 6 -> MenuType.GENERIC_9x6;
      };
      player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> {
         ChestMenu menu = new ChestMenu(type, id, inventory, view, rows);

         for (int i = 0; i < rows * 9; i++) {
            Slot old = (Slot)menu.slots.get(i);
            final boolean real = i < container.getContainerSize();
            Slot locked = new Slot(view, i, old.x, old.y) {
               public boolean mayPlace(ItemStack stack) {
                  return real && view.valid();
               }

               public boolean mayPickup(Player player) {
                  return real && view.valid();
               }
            };
            locked.index = i;
            menu.slots.set(i, locked);
         }

         return menu;
      }, Component.translatable("lotm.black_emperor.portable_chest.portable_chest")));
   }

   private static String key(ResourceKey<Level> dimension, BlockPos pos) {
      return dimension.location() + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
   }

   private static ServerLevel level(ServerPlayer player, String key) {
      try {
         ResourceLocation name = ResourceLocation.parse(key.substring(0, key.indexOf(32)));
         return player.server.getLevel(ResourceKey.create(Registries.DIMENSION, name));
      } catch (RuntimeException e) {
         return null;
      }
   }

   private static BlockPos blockPos(String key) {
      try {
         String[] parts = key.substring(key.indexOf(32) + 1).split(" ");
         return new BlockPos(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
      } catch (RuntimeException e) {
         return null;
      }
   }

   private static final class View implements Container {
      private final Container real;
      private final ServerLevel level;
      private final BlockPos pos;
      private final BlockEntity anchor;
      private final int size;

      View(Container real, ServerLevel level, BlockPos pos, int size) {
         this.real = real;
         this.level = level;
         this.pos = pos;
         this.anchor = level.getBlockEntity(pos);
         this.size = Math.max(size, real.getContainerSize());
      }

      private boolean valid() {
         if (this.anchor != null && !this.anchor.isRemoved() && this.level.isLoaded(this.pos)) {
            if (this.level.getBlockEntity(this.pos) != this.anchor) {
               return false;
            } else {
               Container now = PortableChest.current(this.level, this.pos);
               return now != null && now.getContainerSize() == this.real.getContainerSize();
            }
         } else {
            return false;
         }
      }

      public int getContainerSize() {
         return this.size;
      }

      public boolean isEmpty() {
         return this.real.isEmpty();
      }

      public ItemStack getItem(int slot) {
         return this.inside(slot) && this.valid() ? this.real.getItem(slot) : ItemStack.EMPTY;
      }

      public ItemStack removeItem(int slot, int amount) {
         return this.inside(slot) && this.valid() ? this.real.removeItem(slot, amount) : ItemStack.EMPTY;
      }

      public ItemStack removeItemNoUpdate(int slot) {
         return this.inside(slot) && this.valid() ? this.real.removeItemNoUpdate(slot) : ItemStack.EMPTY;
      }

      public void setItem(int slot, ItemStack stack) {
         if (this.inside(slot) && this.valid()) {
            this.real.setItem(slot, stack);
         }
      }

      public boolean canPlaceItem(int slot, ItemStack stack) {
         return this.inside(slot) && this.valid() && this.real.canPlaceItem(slot, stack);
      }

      public void setChanged() {
         this.real.setChanged();
      }

      public void clearContent() {
         if (this.valid()) {
            this.real.clearContent();
         }
      }

      public boolean stillValid(Player player) {
         return this.valid();
      }

      private boolean inside(int slot) {
         return slot >= 0 && slot < this.real.getContainerSize();
      }
   }
}
