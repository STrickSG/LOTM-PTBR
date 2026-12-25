package de.jakob.lotm.block.custom;

import com.mojang.serialization.MapCodec;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.block.entity.ArtifactGateBlockEntity;
import de.jakob.lotm.block.entity.SealingCaseBlockEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import de.jakob.lotm.item.custom.SpiritualityGemItem;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;

public class ArtifactGateBlock extends BaseEntityBlock {
    public static final MapCodec<ArtifactGateBlock> CODEC = simpleCodec(ArtifactGateBlock::new);
    public static final int WIDTH = 2;
    public static final int HEIGHT = 3;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, WIDTH * HEIGHT - 1);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final VoxelShape NORTH = Block.box(0, 0, 10, 16, 16, 16);
    private static final VoxelShape SOUTH = Block.box(0, 0, 0, 16, 16, 6);
    private static final VoxelShape WEST = Block.box(10, 0, 0, 16, 16, 16);
    private static final VoxelShape EAST = Block.box(0, 0, 0, 6, 16, 16);

    public ArtifactGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0).setValue(OPEN, false));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, OPEN);
    }

    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    private static BlockPos partPos(BlockPos master, Direction facing, int part) {
        return master.relative(facing.getClockWise(), part % WIDTH).above(part / WIDTH);
    }

    public static BlockPos masterPos(BlockPos pos, BlockState state) {
        int part = state.getValue(PART);
        return pos.relative(state.getValue(FACING).getCounterClockWise(), part % WIDTH).below(part / WIDTH);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockPos master = context.getClickedPos();
        Level level = context.getLevel();
        for (int part = 0; part < WIDTH * HEIGHT; part++) {
            BlockPos pos = partPos(master, facing, part);
            if (!level.getBlockState(pos).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(pos)) return null;
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        for (int part = 1; part < WIDTH * HEIGHT; part++) {
            level.setBlock(partPos(pos, state.getValue(FACING), part), state.setValue(PART, part), 3);
        }
    }

    private void setOpen(Level level, BlockPos master, BlockState masterState, boolean open) {
        Direction facing = masterState.getValue(FACING);
        for (int part = 0; part < WIDTH * HEIGHT; part++) {
            BlockPos pos = partPos(master, facing, part);
            BlockState state = level.getBlockState(pos);
            if (state.is(this)) level.setBlock(pos, state.setValue(OPEN, open), 3);
        }
    }

    @Override
    public @NotNull BlockState playerWillDestroy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!level.isClientSide()) {
            BlockPos master = masterPos(pos, state);
            Direction facing = state.getValue(FACING);
            for (int part = 0; part < WIDTH * HEIGHT; part++) {
                BlockPos other = partPos(master, facing, part);
                if (!other.equals(pos) && level.getBlockState(other).is(this)) level.setBlock(other, Blocks.AIR.defaultBlockState(), 35);
            }
            if (!player.isCreative()) {
                ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this));
                drop.setDefaultPickUpDelay();
                level.addFreshEntity(drop);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    private static final VoxelShape OPEN_NORTH = Block.box(0, 0, 0, 16, 16, 8);
    private static final VoxelShape OPEN_SOUTH = Block.box(0, 0, 8, 16, 16, 16);
    private static final VoxelShape OPEN_WEST = Block.box(0, 0, 0, 8, 16, 16);
    private static final VoxelShape OPEN_EAST = Block.box(8, 0, 0, 16, 16, 16);

    private static VoxelShape edge(Direction side) {
        return switch (side) {
            case SOUTH -> OPEN_SOUTH;
            case WEST -> OPEN_WEST;
            case EAST -> OPEN_EAST;
            default -> OPEN_NORTH;
        };
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        if (state.getValue(OPEN)) {
            Direction facing = state.getValue(FACING);
            return edge(state.getValue(PART) % WIDTH == 0 ? facing.getCounterClockWise() : facing.getClockWise());
        }
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : getShape(state, level, pos, context);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return state.getValue(PART) == 0 ? new ArtifactGateBlockEntity(pos, state) : null;
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (!(stack.getItem() instanceof SpiritualityGemItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide() || !(level.getBlockEntity(masterPos(pos, state)) instanceof ArtifactGateBlockEntity gate)) return ItemInteractionResult.SUCCESS;
        float amount = SpiritualityGemItem.chargeValue(player);
        gate.charge(amount);
        if (!player.isCreative()) stack.shrink(1);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1f, 1.2f);
        AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.artifact_gate.charged", Math.round(amount), Math.round(gate.stored())).withStyle(ChatFormatting.AQUA));
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        BlockPos master = masterPos(pos, state);
        if (level.isClientSide() || !(level.getBlockEntity(master) instanceof ArtifactGateBlockEntity gate)) return InteractionResult.SUCCESS;
        if (!player.isShiftKeyDown()) {
            boolean open = !state.getValue(OPEN);
            setOpen(level, master, level.getBlockState(master), open);
            level.playSound(null, pos, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1f, 0.6f);
            return InteractionResult.CONSUME;
        }
        int sequence = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player) : SealingCaseBlockEntity.UNATTUNED;
        if (sequence >= SealingCaseBlockEntity.UNATTUNED) {
            AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.sealing_case.needs_beyonder").withStyle(ChatFormatting.RED));
            return InteractionResult.CONSUME;
        }
        if (gate.attuned() && !player.getUUID().equals(gate.owner()) && sequence >= gate.sequence()) {
            AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.artifact_gate.too_weak").withStyle(ChatFormatting.RED));
            return InteractionResult.CONSUME;
        }
        gate.attune(player);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1f, 0.7f);
        AbilityUtil.sendActionBar(player, Component.translatable("block.lotmcraft.artifact_gate.attuned", sequence).withStyle(ChatFormatting.AQUA));
        return InteractionResult.CONSUME;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        if (level.isClientSide() || state.getValue(PART) != 0) return null;
        return createTickerHelper(type, ModBlockEntities.ARTIFACT_GATE_BE.get(), ArtifactGateBlockEntity::tick);
    }
}
