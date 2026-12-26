package de.jakob.lotm.beyonders.corruption.effect.black_emperor;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffects;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;


//Compulsive spending: every villager trade costs an extra 25% of the price.
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MinorBlackEmperorCorruptionEffects implements CorruptionEffectProvider {
    private static final float SURCHARGE_FRACTION = 0.25f;
    private static final int XP_LOSS = 5;
    @Override public String getPathway() { return "black_emperor"; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }
    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CorruptionEffects.has(player, "black_emperor")) return;
        MerchantOffer offer = event.getMerchantOffer();
        ItemStack price = offer.getCostA();
        int extra = Math.max(1, Math.round(price.getCount() * SURCHARGE_FRACTION));
        removeUpTo(player, price, extra);
        player.giveExperiencePoints(-XP_LOSS);
        AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.minor_black_emperor_corruption_effects.you_couldn_t_resist_overpaying", "You couldn't resist overpaying.").withStyle(ChatFormatting.DARK_PURPLE));
    }
    private static void removeUpTo(ServerPlayer player, ItemStack type, int amount) {
        for (ItemStack stack : player.getInventory().items) {
            if (amount <= 0) return;
            if (ItemStack.isSameItem(stack, type)) {
                int take = Math.min(amount, stack.getCount());
                stack.shrink(take);
                amount -= take;
            }
        }
    }
}