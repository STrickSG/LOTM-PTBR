package de.jakob.lotm.beyonders.rituals.impl;

import de.jakob.lotm.beyonders.rituals.RitualResultHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public class RitualGiveItem implements RitualResultHandler {

    @Override
    public void perform(Map<String, Object> params, ServerPlayer player, BlockPos ritualCenter) {
        Object pathway = params.get("pathway");
        if (pathway != null) {
            int maxSequence = params.get("max_sequence") instanceof Number number ? number.intValue() : 9;
            if (!pathway.equals(BeyonderData.getPathway(player)) || BeyonderData.getSequence(player) > maxSequence) {
                AbilityUtil.sendActionBar(player, Component.translatable("ritual.lotmcraft.give_item.unworthy"));
                return;
            }
        }
        if (!(params.get("item") instanceof String id)) return;
        Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null);
        if (item == null) return;
        int count = params.get("count") instanceof Number number ? number.intValue() : 1;
        ItemStack stack = new ItemStack(item, Math.max(1, count));
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
