package de.jakob.lotm.beyonders.abilities.moon.potion;

import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import de.jakob.lotm.gui.ModMenuTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public class MoonLabMenu extends AbstractContainerMenu {
   public static final int BLOOD = 0;
   public static final int THIMBLE = 1;
   public static final int ALEMBIC = 2;
   public static final int COIL = 3;
   public static final int BOTTLE = 4;
   public static final int OUTPUT = 5;
   public static final int WIDTH = 236;
   public static final int HEIGHT = 222;
   private static final int CAULDRON_TICKS = 60;
   private static final int LAB_TICKS = 110;
   public final boolean professor;
   private final SimpleContainer container = new SimpleContainer(6);
   private final ContainerData data;
   private final Player player;
   private ItemStack pending = ItemStack.EMPTY;

   public MoonLabMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
      this(id, inventory, buf.readBoolean());
   }

   public MoonLabMenu(int id, Inventory inventory, boolean professor) {
      super((MenuType)ModMenuTypes.MOON_LAB_MENU.get(), id);
      this.professor = professor;
      this.player = inventory.player;
      this.data = new SimpleContainerData(5);
      this.addDataSlots(this.data);
      if (professor) {
         this.addSlot(new Slot(this.container, 0, 19, 104) {
            public boolean mayPlace(ItemStack stack) {
               return MoonBlood.isBlood(stack);
            }
         });
         this.addSlot(new Slot(this.container, 1, 110, 18));
         this.addSlot(new Slot(this.container, 2, 201, 104));
         this.addSlot(new Slot(this.container, 3, 163, 58));
      } else {
         this.addSlot(new Slot(this.container, 1, 86, 20) {
            public boolean mayPlace(ItemStack stack) {
               return !MoonBlood.isBlood(stack);
            }
         });
         this.addSlot(new Slot(this.container, 2, 134, 20) {
            public boolean mayPlace(ItemStack stack) {
               return !MoonBlood.isBlood(stack);
            }
         });
      }

      this.addSlot(new Slot(this.container, 4, professor ? 88 : 40, professor ? 104 : 100) {
         public boolean mayPlace(ItemStack stack) {
            return stack.is(Items.GLASS_BOTTLE);
         }
      });
      this.addSlot(new Slot(this.container, 5, professor ? 138 : 192, professor ? 104 : 100) {
         public boolean mayPlace(ItemStack stack) {
            return false;
         }
      });

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 38 + col * 18, 140 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.addSlot(new Slot(inventory, col, 38 + col * 18, 198));
      }
   }

   public static void open(ServerPlayer player, boolean professor) {
      player.openMenu(
         new SimpleMenuProvider(
            (id, inventory, p) -> new MoonLabMenu(id, inventory, professor),
            Component.translatable(professor ? "container.lotmcraft.potion_making" : "container.lotmcraft.medicinal_concoction")
         ),
         buf -> buf.writeBoolean(professor)
      );
   }

   public float progress() {
      int total = this.data.get(1);
      return total <= 0 ? 0.0F : (float)this.data.get(0) / total;
   }

   public boolean brewing() {
      return this.data.get(1) > 0;
   }

   public int liquidColor() {
      return (this.data.get(2) & 65535) << 16 | this.data.get(3) & 65535;
   }

   public int essenceColor() {
      return this.data.get(4);
   }

   @Nullable
   private MoonLabRecipes.Recipe match() {
      return this.professor
         ? MoonLabRecipes.matchLab(
            this.container.getItem(0), this.container.getItem(1), this.container.getItem(2), this.container.getItem(3), this.player.getUUID()
         )
         : MoonLabRecipes.matchCauldron(this.container.getItem(1), this.container.getItem(2));
   }

   public boolean clickMenuButton(Player player, int id) {
      if (id == 0 && !this.brewing() && this.container.getItem(5).isEmpty()) {
         MoonLabRecipes.Recipe recipe = this.match();
         if (recipe == null) {
            if (player instanceof ServerPlayer sp) {
               sp.displayClientMessage(Component.translatable("lotm.moon.lab.nothing").withColor(-6645072), true);
            }

            return false;
         } else if (recipe.bottled() && !this.container.getItem(4).is(Items.GLASS_BOTTLE)) {
            if (player instanceof ServerPlayer sp) {
               sp.displayClientMessage(Component.translatable("lotm.moon.lab.no_bottle").withColor(-6645072), true);
            }

            return false;
         } else {
            int potency = this.professor ? MoonLabRecipes.potency(MoonBlood.sequence(this.container.getItem(0))) : 1;
            this.pending = MoonLabRecipes.result(recipe, potency, this.container.getItem(1), this.container.getItem(2), player.getUUID());
            if (this.professor) {
               this.container.getItem(0).shrink(1);
               if (recipe.coil()) {
                  this.container.setItem(3, new ItemStack(Items.GLASS_BOTTLE));
               }
            }

            this.consume(1);
            this.consume(2);
            if (recipe.bottled()) {
               this.container.getItem(4).shrink(1);
            }

            int total = this.professor ? 110 : 60;
            this.data.set(0, 0);
            this.data.set(1, total);
            this.data.set(2, recipe.color() >> 16 & 65535);
            this.data.set(3, recipe.color() & 65535);
            this.data.set(4, this.professor ? essenceShade(recipe.essence()) : 0);
            player.level()
               .playSound(
                  null,
                  player.blockPosition(),
                  this.professor ? SoundEvents.BREWING_STAND_BREW : SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT,
                  SoundSource.PLAYERS,
                  0.8F,
                  1.0F
               );
            return true;
         }
      } else {
         return false;
      }
   }

   private void consume(int slot) {
      ItemStack stack = this.container.getItem(slot);
      if (!stack.isEmpty()) {
         boolean honey = stack.is(Items.HONEY_BOTTLE);
         stack.shrink(1);
         if (honey && !this.player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) {
            this.player.drop(new ItemStack(Items.GLASS_BOTTLE), false);
         }
      }
   }

   private static int essenceShade(@Nullable String path) {
      return path == null ? 0 : Math.abs(path.hashCode()) % 360;
   }

   public void broadcastChanges() {
      if (!this.player.level().isClientSide && this.brewing()) {
         int now = this.data.get(0) + 1;
         this.data.set(0, now);
         if (now % 20 == 0) {
            this.player
               .level()
               .playSound(
                  null,
                  this.player.blockPosition(),
                  SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                  SoundSource.PLAYERS,
                  0.4F,
                  0.8F + this.player.getRandom().nextFloat() * 0.4F
               );
         }

         if (now >= this.data.get(1)) {
            this.finish();
         }
      }

      super.broadcastChanges();
   }

   private void finish() {
      this.data.set(0, 0);
      this.data.set(1, 0);
      if (!this.pending.isEmpty()) {
         if (this.container.getItem(5).isEmpty()) {
            this.container.setItem(5, this.pending);
         } else if (!this.player.getInventory().add(this.pending)) {
            this.player.drop(this.pending, false);
         }

         this.pending = ItemStack.EMPTY;
         this.player.level().playSound(null, this.player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 0.9F);
      }
   }

   public void removed(Player player) {
      super.removed(player);
      if (!player.level().isClientSide) {
         if (this.brewing()) {
            this.finish();
         }

         this.clearContainer(player, this.container);
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      Slot slot = (Slot)this.slots.get(index);
      if (!slot.hasItem()) {
         return ItemStack.EMPTY;
      } else {
         ItemStack stack = slot.getItem();
         ItemStack copy = stack.copy();
         int labSlots = this.professor ? 6 : 4;
         if (index < labSlots) {
            if (!this.moveItemStackTo(stack, labSlots, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }
         } else {
            boolean moved = false;

            for (int i = 0; i < labSlots && !moved; i++) {
               Slot target = (Slot)this.slots.get(i);
               if (target.mayPlace(stack) && !target.hasItem()) {
                  moved = this.moveItemStackTo(stack, i, i + 1, false);
               }
            }

            if (!moved) {
               return ItemStack.EMPTY;
            }
         }

         if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
         } else {
            slot.setChanged();
         }

         return copy;
      }
   }

   public boolean stillValid(Player player) {
      return player.isAlive();
   }
}
