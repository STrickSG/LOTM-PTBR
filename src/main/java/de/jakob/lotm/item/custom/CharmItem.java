package de.jakob.lotm.item.custom;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;

import java.util.Arrays;
import java.util.List;

public class CharmItem extends Item {
    public CharmItem(Properties properties) {
        super(properties);
    }

    public static boolean isExpired(ItemStack stack, Level level) {
        Long expires = stack.get(ModDataComponents.MYTHICAL_EXPIRES);
        return expires != null && level.getGameTime() > expires;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        String abilityId = stack.get(ModDataComponents.CHARM_ABILITY);
        String pathway = stack.get(ModDataComponents.BLOOD_PATHWAY);
        Integer sequence = stack.get(ModDataComponents.BLOOD_SEQUENCE);
        Ability ability = abilityId == null ? null : LOTMCraft.abilityHandler.getById(abilityId);
        if (ability instanceof ToggleAbility toggle && stack.getOrDefault(ModDataComponents.CHARM_ACTIVE, false)) {
            if (toggle.isActiveForEntity(player) && pathway != null && sequence != null) {
                AbilityUtil.setArtifactScaling(player, pathway, sequence);
                toggle.useAbility((ServerLevel) level, player, false, false, true, false);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.4f);
            if (player.isCreative()) stack.remove(ModDataComponents.CHARM_ACTIVE);
            else stack.shrink(1);
            return InteractionResultHolder.consume(stack);
        }
        if (ability == null || !ability.canBeUsedInCharm || pathway == null || sequence == null || isExpired(stack, level)) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.charm.faded").withStyle(ChatFormatting.GRAY));
            return InteractionResultHolder.fail(stack);
        }
        Integer sub = stack.get(ModDataComponents.CHARM_SUB);
        if (sub != null && ability instanceof SelectableAbility selectable) {
            String[] bloodSubs = selectable.getSequenceDependantAbilityNames(sequence);
            int index = sub;
            if (sub < bloodSubs.length) {
                int found = Arrays.asList(selectable.getSequenceDependantAbilityNames(BeyonderData.getSequence(player))).indexOf(bloodSubs[sub]);
                if (found >= 0) index = found;
            }
            selectable.addSubAbilityOverride(player, index);
        }
        AbilityUtil.setArtifactScaling(player, pathway, sequence);
        ability.useAbility((ServerLevel) level, player, false, false, true, false);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.6f);
        if (ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(player)) {
            if (stack.getCount() > 1 && !player.isCreative()) {
                ItemStack active = stack.split(1);
                active.set(ModDataComponents.CHARM_ACTIVE, true);
                if (!player.getInventory().add(active)) player.drop(active, false);
            }
            else stack.set(ModDataComponents.CHARM_ACTIVE, true);
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.charm.active").withStyle(ChatFormatting.GOLD));
            return InteractionResultHolder.consume(stack);
        }
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    private static Component abilityName(ItemStack stack) {
        String abilityId = stack.get(ModDataComponents.CHARM_ABILITY);
        if (abilityId == null) return null;
        Component name = Component.translatable("lotmcraft." + abilityId);
        Integer sub = stack.get(ModDataComponents.CHARM_SUB);
        Integer sequence = stack.get(ModDataComponents.BLOOD_SEQUENCE);
        if (sub != null && sequence != null && LOTMCraft.abilityHandler.getById(abilityId) instanceof SelectableAbility selectable) {
            String[] subs = selectable.getSequenceDependantAbilityNames(sequence);
            if (sub < subs.length) name = Component.translatable("gui.lotmcraft.manufacturing.sub_ability", name, Component.translatable(subs[sub]));
        }
        return name;
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CHARM_ACTIVE, false) || super.isFoil(stack);
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        Component name = abilityName(stack);
        return name == null ? super.getName(stack) : Component.translatable("item.lotmcraft.charm.named", name);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        Component name = abilityName(stack);
        if (name == null) return;
        tooltip.add(Component.translatable("item.lotmcraft.charm.ability", name).withStyle(ChatFormatting.GOLD));
        if (stack.getOrDefault(ModDataComponents.CHARM_ACTIVE, false)) tooltip.add(Component.translatable("item.lotmcraft.charm.active_tooltip").withStyle(ChatFormatting.YELLOW));
    }
}
