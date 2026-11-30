package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicData;
import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicHandler;
import de.jakob.lotm.beyonders.abilities.paragon.handler.SchematicPlacement;
import de.jakob.lotm.data.ModDataComponents;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenSchematicScreenPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

public class ParagonSchematicItem extends Item {
    private static final int TOOLTIP_LINES = 12;

    public ParagonSchematicItem(Properties properties) {
        super(properties);
    }

    private static void openMenu(ServerPlayer player, InteractionHand hand) {
        PacketHandler.sendToPlayer(player, new OpenSchematicScreenPacket(hand == InteractionHand.OFF_HAND ? 1 : 0));
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        if (!(context.getPlayer() instanceof Player player)) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            openMenu(serverPlayer, context.getHand());
            return InteractionResult.CONSUME;
        }
        if (!context.getItemInHand().has(ModDataComponents.SCHEMATIC_DATA)) return InteractionResult.FAIL;
        SchematicHandler.place(serverPlayer, context.getItemInHand(), context.getClickedPos().relative(context.getClickedFace()));
        return InteractionResult.CONSUME;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (player instanceof ServerPlayer serverPlayer) openMenu(serverPlayer, hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return stack.has(ModDataComponents.SCHEMATIC_PLACEMENT);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        SchematicData data = stack.get(ModDataComponents.SCHEMATIC_DATA);
        if (data == null) {
            tooltip.add(Component.translatable("item.lotmcraft.paragon_schematic.empty").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.translatable("item.lotmcraft.paragon_schematic.size", data.sizeX(), data.sizeY(), data.sizeZ(), data.blockCount()).withStyle(ChatFormatting.GRAY));
        SchematicPlacement placement = stack.get(ModDataComponents.SCHEMATIC_PLACEMENT);
        if (placement != null) {
            tooltip.add(Component.translatable("item.lotmcraft.paragon_schematic.placement", placement.anchor().getX(), placement.anchor().getY(), placement.anchor().getZ(),
                    placement.rotation() * 90).withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("item.lotmcraft.paragon_schematic.materials").withStyle(ChatFormatting.GOLD));
        int shown = 0;
        for (Map.Entry<Item, Integer> entry : data.materials().entrySet()) {
            if (shown++ >= TOOLTIP_LINES) {
                tooltip.add(Component.translatable("item.lotmcraft.paragon_schematic.more", data.materials().size() - TOOLTIP_LINES).withStyle(ChatFormatting.DARK_GRAY));
                break;
            }
            tooltip.add(Component.literal(" " + entry.getValue() + " x ").append(entry.getKey().getDescription()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.lotmcraft.paragon_schematic.hint_place").withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("item.lotmcraft.paragon_schematic.hint_menu").withStyle(ChatFormatting.DARK_AQUA));
    }
}
