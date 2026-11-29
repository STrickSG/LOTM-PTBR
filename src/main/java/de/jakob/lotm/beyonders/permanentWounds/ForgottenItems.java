package de.jakob.lotm.beyonders.permanentWounds;

import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.world.item.ItemStack;

public final class ForgottenItems {
    private ForgottenItems() {
    }

    public static boolean isForgotten(ItemStack stack) {
        return !stack.isEmpty() && stack.getOrDefault(ModDataComponents.FORGOTTEN_ITEM, false);
    }

    public static void forget(ItemStack stack) {
        if (!stack.isEmpty()) stack.set(ModDataComponents.FORGOTTEN_ITEM, true);
    }

    public static void uncover(ItemStack stack) {
        stack.remove(ModDataComponents.FORGOTTEN_ITEM);
    }
}
