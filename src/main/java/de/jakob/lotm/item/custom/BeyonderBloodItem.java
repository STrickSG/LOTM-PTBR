package de.jakob.lotm.item.custom;

import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class BeyonderBloodItem extends Item {
    public BeyonderBloodItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        String pathway = stack.get(ModDataComponents.BLOOD_PATHWAY);
        Integer sequence = stack.get(ModDataComponents.BLOOD_SEQUENCE);
        if (pathway == null || sequence == null) return;
        tooltip.add(Component.translatable("item.lotmcraft.beyonder_blood.owner", Component.translatable("lotm.pathway." + pathway), sequence).withStyle(ChatFormatting.DARK_RED));
    }
}
