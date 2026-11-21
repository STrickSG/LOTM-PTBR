package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MedicineItem extends Item {
    public MedicineItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(float physical, float disease) {
        ItemStack stack = new ItemStack(ModItems.MEDICINE.get());
        CompoundTag tag = new CompoundTag();
        tag.putFloat("physical", physical);
        tag.putFloat("disease", disease);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    private static CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return 32;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
        if (!level.isClientSide()) {
            CompoundTag tag = tag(stack);
            Wounds.treat(entity, tag.getFloat("physical"), tag.getFloat("disease"));
        }
        if (entity instanceof Player player && !player.getAbilities().instabuild) {
            stack.shrink(1);
            if (stack.isEmpty()) return new ItemStack(Items.GLASS_BOTTLE);
            player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE));
        }
        return stack;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        CompoundTag tag = tag(stack);
        tooltip.add(Component.translatable("item.lotmcraft.medicine.physical", Math.round(tag.getFloat("physical") * 100)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.lotmcraft.medicine.disease", Math.round(tag.getFloat("disease") * 100)).withStyle(ChatFormatting.GRAY));
    }
}
