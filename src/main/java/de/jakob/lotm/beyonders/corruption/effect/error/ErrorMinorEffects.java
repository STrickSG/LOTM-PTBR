package de.jakob.lotm.beyonders.corruption.effect.error;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;

// Kleptomania: you cannot let go of items. Anything you try to drop goes straight back into your inventory.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ErrorMinorEffects implements CorruptionEffectProvider {

    @Override public String getPathway() { return "error"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !CorruptionEffects.has(player, "error")) return;
        ItemStack stack = event.getEntity().getItem().copy();
        player.getInventory().add(stack);
        if (stack.isEmpty()) {
            event.setCanceled(true);
            player.inventoryMenu.sendAllDataToRemote();
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.error_minor_effects.you_can_t_bring_yourself_to", "You can't bring yourself to let go.")
                    .withStyle(ChatFormatting.DARK_PURPLE));
        } else {
            event.getEntity().setItem(stack);
        }
    }
}