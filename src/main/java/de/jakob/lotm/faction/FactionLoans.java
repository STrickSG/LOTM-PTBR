package de.jakob.lotm.faction;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(
   modid = "lotmcraft"
)
public final class FactionLoans {
   private static final String LOAN = "lotm_faction_loan";

   private FactionLoans() {
   }

   private static String key(String suffix) {
      return "faction.lotmcraft.loan." + suffix;
   }

   public static void lend(ServerPlayer player, Faction faction, ItemStack stack) {
      String id = Long.toString(player.getRandom().nextLong() & Long.MAX_VALUE, 36);
      long due = player.level().getGameTime() + 72000L;
      ItemStack lent = stack.copy();
      CompoundTag tag = ((CustomData)lent.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag();
      tag.putString("lotm_faction_loan", id);
      lent.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      List<Component> lore = new ArrayList<>(((ItemLore)lent.getOrDefault(DataComponents.LORE, ItemLore.EMPTY)).lines());
      lore.add(
         Component.translatable(key("lore"), new Object[]{faction.displayName(), 3L})
            .withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.ITALIC})
      );
      lent.set(DataComponents.LORE, new ItemLore(lore));
      PlayerFactions.get(player).addLoan(new FactionLoan(id, faction.id(), due));
      PlayerFactions.sync(player);
      player.getInventory().placeItemBackInInventory(lent);
   }

   @SubscribeEvent
   public static void onPlayerTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 100 == 13) {
         FactionData data = PlayerFactions.get(player);
         if (!data.getLoans().isEmpty()) {
            long now = player.level().getGameTime();
            boolean changed = false;

            for (FactionLoan loan : data.getLoans()) {
               if (now >= loan.due()) {
                  Faction faction = FactionManager.get(loan.faction());
                  Component name = (Component)(faction != null ? faction.displayName() : Component.literal(loan.faction()));
                  ItemStack returned = take(player, loan.id());
                  if (!returned.isEmpty()) {
                     player.sendSystemMessage(
                        Component.translatable(key("returned"), new Object[]{returned.getHoverName(), name}).withStyle(ChatFormatting.GRAY)
                     );
                  } else {
                     player.sendSystemMessage(Component.translatable(key("lost"), new Object[]{name}).withStyle(ChatFormatting.RED));
                     PlayerFactions.changeReputation(player, loan.faction(), -60);
                  }

                  data.removeLoan(loan.id());
                  changed = true;
               }
            }

            if (changed) {
               PlayerFactions.sync(player);
            }
         }
      }
   }

   private static ItemStack take(ServerPlayer player, String id) {
      Inventory inv = player.getInventory();

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack stack = inv.getItem(i);
         CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
         if (data != null && id.equals(data.copyTag().getString("lotm_faction_loan"))) {
            ItemStack copy = stack.copy();
            inv.removeItem(i, stack.getCount());
            return copy;
         }
      }

      return ItemStack.EMPTY;
   }
}
