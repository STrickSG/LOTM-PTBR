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
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import de.jakob.lotm.item.custom.SpiritualityGemItem;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;

public class SealingCaseBlock extends BaseEntityBlock {
    public static final MapCodec<SealingCaseBlock> CODEC = simpleCodec(SealingCaseBlock::new);

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final float SPIRITUALITY_PER_DURABILITY = 50f;
    private static final VoxelShape NORTH_SHAPE = Block.box(2.5, 0, 0, 12.5, 10.5, 16);
    private static final VoxelShape SOUTH_SHAPE = Block.box(3.5, 0, 0, 13.5, 10.5, 16);
    private static final VoxelShape EAST_SHAPE = Block.box(0, 0, 2.5, 16, 10.5, 12.5);
    private static final VoxelShape WEST_SHAPE = Block.box(0, 0, 3.5, 16, 10.5, 13.5);

    public SealingCaseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, @NotNull Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH_SHAPE;
            case EAST -> EAST_SHAPE;
            case WEST -> WEST_SHAPE;
            default -> NORTH_SHAPE;
        };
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
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (!(stack.getItem() instanceof SpiritualityGemItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof SealingCaseBlockEntity sealing)) return ItemInteractionResult.SUCCESS;
        int missing = sealing.maxDurability() - sealing.durability();
        if (missing <= 0) {
            bar(player, "block.lotmcraft.sealing_case.full", sealing.durability(), sealing.maxDurability());
            return ItemInteractionResult.CONSUME;
        }
        sealing.restore(Math.max(1, Math.round(SpiritualityGemItem.chargeValue(player) / SPIRITUALITY_PER_DURABILITY)));
        if (!player.isCreative()) stack.shrink(1);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1f, 1.2f);
        bar(player, "block.lotmcraft.sealing_case.restored", sealing.durability(), sealing.maxDurability());
        return ItemInteractionResult.CONSUME;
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
        return createTickerHelper(type, ModBlockEntities.SEALING_CASE_BE.get(), level.isClientSide() ? SealingCaseBlockEntity::clientTick : SealingCaseBlockEntity::tick);
    }
}
