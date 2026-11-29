package de.jakob.lotm.block.custom;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.beyonders.artifacts.SealedArtifactItem;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.block.entity.ArtifactBlockEntity;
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
import de.jakob.lotm.beyonders.artifacts.SealedArtifactData;
import de.jakob.lotm.data.ModDataComponents;
import net.minecraft.world.phys.Vec3;
import java.util.Objects;

public class ArtifactBlock extends BaseEntityBlock {
    public static final MapCodec<ArtifactBlock> CODEC = simpleCodec(ArtifactBlock::new);

    public ArtifactBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new ArtifactBlockEntity(pos, state);
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel) || !(level.getBlockEntity(pos) instanceof ArtifactBlockEntity artifact) || artifact.artifact().isEmpty()) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            SealedArtifactItem.switchAbility(artifact.artifact());
            artifact.setChanged();
            AbilityUtil.sendActionBar(player, artifact.artifact().getHoverName().copy().withStyle(ChatFormatting.GOLD));
            return InteractionResult.CONSUME;
        }
        if (artifact.suppressed()) {
            AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.artifact_block.suppressed").withStyle(ChatFormatting.AQUA));
            return InteractionResult.CONSUME;
        }
        SealedArtifactData data = artifact.artifact().get(ModDataComponents.SEALED_ARTIFACT_DATA);
        Vec3 center = Vec3.atCenterOf(pos);
        SealedArtifactItem.activate(serverLevel, player, artifact.artifact(), user -> user.level() == serverLevel && user.distanceToSqr(center) <= 64
                && serverLevel.getBlockEntity(pos) instanceof ArtifactBlockEntity current && Objects.equals(current.artifact().get(ModDataComponents.SEALED_ARTIFACT_DATA), data));
        artifact.setChanged();
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ArtifactBlockEntity artifact && !artifact.artifact().isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, artifact.artifact().copy());
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return level.getBlockEntity(pos) instanceof ArtifactBlockEntity artifact ? artifact.artifact().copy() : ItemStack.EMPTY;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.ARTIFACT_BLOCK_BE.get(), ArtifactBlockEntity::tick);
    }
}
