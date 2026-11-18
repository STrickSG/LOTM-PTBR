package de.jakob.lotm.block.custom;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.block.entity.ArtifactGateBlockEntity;
import de.jakob.lotm.block.entity.SealingCaseBlockEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SealingCaseBlock extends BaseEntityBlock {
    public static final MapCodec<SealingCaseBlock> CODEC = simpleCodec(SealingCaseBlock::new);

    public SealingCaseBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new SealingCaseBlockEntity(pos, state);
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    private static void bar(Player player, String key, Object... args) {
        AbilityUtil.sendActionBar(player, Component.translatable(key, args).withStyle(ChatFormatting.AQUA));
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof SealingCaseBlockEntity sealing) || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        if (!player.isShiftKeyDown()) {
            if (sealing.locked()) {
                bar(player, "block.lotmcraft.sealing_case.is_locked");
                return InteractionResult.CONSUME;
            }
            serverPlayer.openMenu(sealing);
            return InteractionResult.CONSUME;
        }
        int sequence = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player) : SealingCaseBlockEntity.UNATTUNED;
        boolean owner = player.getUUID().equals(sealing.owner());
        boolean stronger = sequence < sealing.sealSequence();
        if (!sealing.attuned() || (!owner && stronger && sealing.gatePos() == null)) {
            if (sequence >= SealingCaseBlockEntity.UNATTUNED) {
                bar(player, "block.lotmcraft.sealing_case.needs_beyonder");
                return InteractionResult.CONSUME;
            }
            if (sealing.durability() < sealing.maxDurability()) {
                bar(player, "block.lotmcraft.sealing_case.needs_restoring");
                return InteractionResult.CONSUME;
            }
            ArtifactGateBlockEntity gate = ArtifactGateBlockEntity.gateFor(level, pos);
            if (gate != null && gate.attuned()) {
                sealing.attuneToGate(gate);
                bar(player, "block.lotmcraft.sealing_case.attuned_gate", gate.sequence());
            }
            else {
                sealing.attuneToPlayer(player);
                bar(player, "block.lotmcraft.sealing_case.attuned_self", sequence);
            }
            level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1f, 0.8f);
            return InteractionResult.CONSUME;
        }
        if (!owner && !stronger && sealing.gatePos() == null) {
            bar(player, "block.lotmcraft.sealing_case.not_yours");
            return InteractionResult.CONSUME;
        }
        sealing.setLocked(!sealing.locked());
        bar(player, sealing.locked() ? "block.lotmcraft.sealing_case.locked" : "block.lotmcraft.sealing_case.unlocked");
        level.playSound(null, pos, sealing.locked() ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1f, 0.8f);
        return InteractionResult.CONSUME;
    }

    @Override
    public @NotNull BlockState playerWillDestroy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SealingCaseBlockEntity sealing && !player.isCreative()) {
            ItemStack drop = new ItemStack(this);
            sealing.saveToItem(drop, level.registryAccess());
            sealing.clearContent();
            ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SealingCaseBlockEntity sealing) {
            Containers.dropContents(level, pos, sealing);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.SEALING_CASE_BE.get(), SealingCaseBlockEntity::tick);
    }
}
