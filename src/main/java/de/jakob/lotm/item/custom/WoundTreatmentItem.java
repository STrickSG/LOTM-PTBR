package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.permanentWounds.InjuryType;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;

public class WoundTreatmentItem extends Item {
    private final Set<InjuryType> types;
    private final float strength;
    private final int useTime;
    private final boolean othersOnly;

    public WoundTreatmentItem(Properties properties, Set<InjuryType> types, float strength, int useTime, boolean othersOnly) {
        super(properties);
        this.types = types;
        this.strength = strength;
        this.useTime = useTime;
        this.othersOnly = othersOnly;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.BRUSH;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return useTime;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
        if (level.isClientSide()) return stack;
        LivingEntity looked = AbilityUtil.getTargetEntity(entity, 3, 1f);
        LivingEntity target = looked != null ? looked : entity;
        if (othersOnly && target == entity) {
            AbilityUtil.sendActionBar(entity, Component.translatable("item.lotmcraft.wound_treatment.needs_patient"));
            return stack;
        }
        if (!Wounds.treatTypes(target, types, strength)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("item.lotmcraft.wound_treatment.nothing"));
            return stack;
        }
        level.playSound(null, target.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        AbilityUtil.sendActionBar(entity, Component.translatable("item.lotmcraft.wound_treatment.done", target.getDisplayName()));
        if (!(entity instanceof Player player) || !player.getAbilities().instabuild) stack.shrink(1);
        return stack;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".description").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.lotmcraft.wound_treatment.time", useTime / 20f).withStyle(ChatFormatting.DARK_GRAY));
    }
}
