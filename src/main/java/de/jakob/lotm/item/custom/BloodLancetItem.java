package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.abilities.paragon.handler.GolemHandler;
import de.jakob.lotm.beyonders.abilities.demoness.RemoveTracesAbility;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class BloodLancetItem extends Item {
    private static final int COOLDOWN = 20 * 5;
    private static final float HARVEST_DAMAGE = 2f;

    public BloodLancetItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(@NotNull ItemStack stack, @NotNull Player player, @NotNull LivingEntity target, @NotNull InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        return harvest(player, target, stack) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        return harvest(player, player, stack) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    private static boolean harvest(Player player, LivingEntity target, ItemStack lancet) {
        if (player.getCooldowns().isOnCooldown(lancet.getItem())) return false;
        if (!BeyonderData.isBeyonder(target) || GolemHandler.isParagonGolem(target)) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.blood_lancet.not_beyonder").withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (RemoveTracesAbility.erases(target)) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.remove_traces.burned").withStyle(ChatFormatting.GRAY));
            return false;
        }
        ItemStack blood = new ItemStack(ModItems.BLOOD.get());
        blood.set(ModDataComponents.BLOOD_OWNER, target.getUUID().toString());
        blood.set(ModDataComponents.BLOOD_PATHWAY, BeyonderData.getPathway(target));
        blood.set(ModDataComponents.BLOOD_SEQUENCE, BeyonderData.getSequence(target));
        target.hurt(player.damageSources().playerAttack(player), HARVEST_DAMAGE);
        if (!player.getInventory().add(blood)) player.drop(blood, false);
        player.getCooldowns().addCooldown(lancet.getItem(), COOLDOWN);
        player.level().playSound(null, target.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1f, 0.6f);
        return true;
    }
}
