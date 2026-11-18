package de.jakob.lotm.block.custom;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.block.entity.RelicBlockEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RelicBlock extends BaseEntityBlock {
    public static final MapCodec<RelicBlock> CODEC = simpleCodec(RelicBlock::new);

    public RelicBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new RelicBlockEntity(pos, state);
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel) || !(level.getBlockEntity(pos) instanceof RelicBlockEntity relic) || relic.relic().isEmpty()) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            SealedArtifactItem.switchAbility(relic.relic());
            relic.setChanged();
            AbilityUtil.sendActionBar(player, relic.relic().getHoverName().copy().withStyle(ChatFormatting.GOLD));
            return InteractionResult.CONSUME;
        }
        if (relic.suppressed()) {
            AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.relic_block.suppressed").withStyle(ChatFormatting.AQUA));
            return InteractionResult.CONSUME;
        }
        SealedArtifactItem.activate(serverLevel, player, relic.relic());
        relic.setChanged();
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof RelicBlockEntity relic && !relic.relic().isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, relic.relic().copy());
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return level.getBlockEntity(pos) instanceof RelicBlockEntity relic ? relic.relic().copy() : ItemStack.EMPTY;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.RELIC_BLOCK_BE.get(), RelicBlockEntity::tick);
    }
}
