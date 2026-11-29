package de.jakob.lotm.item.custom;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CharmEvents {
    private CharmEvents() {
    }

    private static boolean activeCharm(ItemStack stack) {
        return stack.getItem() instanceof CharmItem && stack.getOrDefault(ModDataComponents.CHARM_ACTIVE, false);
    }

    private static void removeActiveCharms(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (activeCharm(inventory.getItem(i))) inventory.setItem(i, ItemStack.EMPTY);
        }
        if (activeCharm(player.containerMenu.getCarried())) player.containerMenu.setCarried(ItemStack.EMPTY);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!event.getEntity().level().isClientSide()) removeActiveCharms(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!event.getEntity().level().isClientSide()) removeActiveCharms(event.getEntity());
    }
}
