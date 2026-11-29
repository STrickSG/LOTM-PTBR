package de.jakob.lotm.item.custom;

import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorRoom;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorWorld;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class IceAmuletItem extends Item {

    public IceAmuletItem(Properties properties) {
        super(properties.stacksTo(1).durability(3));
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        boolean moved;
        if (MirrorWorld.isMirrorWorld(serverLevel)) {
            MirrorRoom room = MirrorWorld.roomAt(serverLevel.getServer(), player.blockPosition());
            BlockPos gate = room == null ? null : MirrorWorld.gateNear(room, player.position(), 6);
            moved = room != null && gate != null ? MirrorWorld.exit(serverPlayer, room, gate) : MirrorWorld.exitReflected(serverPlayer);
        } else {
            BlockPos mirror = DemonessUtil.nearestMirror(serverLevel, player.position().add(0, 1, 0), 6);
            if (mirror == null) {
                AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.ice_amulet.no_mirror").withColor(DemonessUtil.FROST_COLOR));
                return InteractionResultHolder.fail(stack);
            }
            MirrorWorld.enter(serverPlayer, MirrorWorld.roomForMirror(serverLevel, mirror), mirror);
            moved = true;
        }
        if (!moved) {
            AbilityUtil.sendActionBar(player, Component.translatable("item.lotmcraft.ice_amulet.no_gate").withColor(DemonessUtil.FROST_COLOR));
            return InteractionResultHolder.fail(stack);
        }
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 0.8f);
        player.getCooldowns().addCooldown(this, 40);
        stack.hurtAndBreak(1, serverPlayer, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return InteractionResultHolder.consume(stack);
    }
}
