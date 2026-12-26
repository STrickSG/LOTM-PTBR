package de.jakob.lotm.beyonders.rituals;

import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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

import javax.annotation.Nullable;
import java.util.List;

public class RitualBookItem extends Item {

    public RitualBookItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(ResourceLocation ritualId) {
        ItemStack stack = new ItemStack(de.jakob.lotm.item.ModItems.RITUAL_BOOK.get());
        stack.set(ModDataComponents.RITUAL_ID.get(), ritualId.toString());
        return stack;
    }

    @Nullable
    public static ResourceLocation getRitualId(ItemStack stack) {
        String id = stack.get(ModDataComponents.RITUAL_ID.get());
        return id == null ? null : ResourceLocation.tryParse(id);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        ResourceLocation id = getRitualId(stack);
        RitualRecipe ritual = id == null ? null : RitualManager.getRituals().get(id);
        if (ritual == null) {
            AbilityUtil.sendActionBar(player, Component.translatable("ritual.lotmcraft.book.illegible").withStyle(ChatFormatting.GRAY));
            return InteractionResultHolder.fail(stack);
        }

        if (player instanceof ServerPlayer serverPlayer && RitualMemory.memorize(serverPlayer, id)) {
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
            level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.6F, 1.2F);
        } else {
            AbilityUtil.sendActionBar(player, Component.translatable("ritual.lotmcraft.book.already_memorized", RitualMemory.getDisplayName(id))
                    .withStyle(ChatFormatting.GRAY));
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        ResourceLocation id = getRitualId(stack);
        RitualRecipe ritual = id == null ? null : RitualMemory.lookup(id);
        if (ritual == null || ritual.discoveredFrom() == null) {
            return super.getName(stack);
        }
        ChatFormatting color = ChatFormatting.getByName(ritual.bookColor());
        return Component.translatable("ritual.lotmcraft." + ritual.discoveredFrom().split(":")[1])
                .withStyle(color == null ? ChatFormatting.WHITE : color);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        ResourceLocation id = getRitualId(stack);
        if (id != null) {
            tooltip.add(Component.translatable("ritual.lotmcraft.book.teaches", RitualMemory.getDisplayName(id)).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("ritual.lotmcraft.book.hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
