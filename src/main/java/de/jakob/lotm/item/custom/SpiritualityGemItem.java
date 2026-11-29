package de.jakob.lotm.item.custom;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class SpiritualityGemItem extends Item {
    private static final String REFERENCE_PATHWAY = "paragon";
    private static final float FRACTION = 0.1f;

    public SpiritualityGemItem(Properties properties) {
        super(properties);
    }

    public static float value(LivingEntity entity) {
        if (!BeyonderData.isBeyonder(entity)) return 0f;
        return BeyonderData.getMaxSpirituality(REFERENCE_PATHWAY, BeyonderData.getSequence(entity, false, true)) * FRACTION;
    }

    public static float chargeValue(LivingEntity entity) {
        float value = value(entity);
        return value > 0 ? value : BeyonderData.getMaxSpirituality(REFERENCE_PATHWAY, 9) * FRACTION;
    }

    public static float offhandValue(LivingEntity entity) {
        return entity.getOffhandItem().getItem() instanceof SpiritualityGemItem ? value(entity) : 0f;
    }

    public static float consumeFor(LivingEntity entity, float cost) {
        if (cost <= 0) return 0f;
        ItemStack offhand = entity.getOffhandItem();
        if (!(offhand.getItem() instanceof SpiritualityGemItem)) return 0f;
        float paid = Math.min(value(entity), cost);
        offhand.shrink(1);
        return paid;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        float restored = value(player);
        if (restored <= 0) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.spirituality_gem.useless").withStyle(ChatFormatting.GRAY));
            return InteractionResultHolder.fail(stack);
        }
        BeyonderData.incrementSpirituality(player, restored);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1f, 1.3f);
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }
}
