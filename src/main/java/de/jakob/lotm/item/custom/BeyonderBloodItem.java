package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.abilities.moon.blood.MoonBlood;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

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
        if ("none".equals(pathway)) {
            tooltip.add(Component.translatable("item.lotmcraft.beyonder_blood.mortal").withStyle(ChatFormatting.DARK_RED));
        } else {
            tooltip.add(Component.translatable("item.lotmcraft.beyonder_blood.owner", Component.translatable("lotm.pathway." + pathway), sequence).withStyle(ChatFormatting.DARK_RED));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!MoonBlood.canDrink(player, stack)) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 20;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player && MoonBlood.canDrink(player, stack)) {
            if (!level.isClientSide) MoonBlood.drink(player, stack);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return stack;
    }
}
