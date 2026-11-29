package de.jakob.lotm.beyonders.corruption.characteristic;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CharacteristicStamper {
    private CharacteristicStamper() {}
    @SubscribeEvent
    public static void onItemJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item)) return;
        stampIfNeeded(item.getItem());
    }
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        for (ItemStack stack : player.getInventory().items) stampIfNeeded(stack);
        for (ItemStack stack : player.getInventory().offhand) stampIfNeeded(stack);
    }
    private static void stampIfNeeded(ItemStack stack) {if (stack.getItem() instanceof BeyonderCharacteristicItem) CorruptedCharacteristics.stamp(stack);}
}