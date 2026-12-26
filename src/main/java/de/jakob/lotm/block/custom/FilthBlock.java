package de.jakob.lotm.block.custom;

import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.ClientBeyonderCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;

public class FilthBlock extends Block implements LiquidBlockContainer {
    public FilthBlock(Properties properties) {super(properties);}
    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
        return adjacent.is(this) || super.skipRendering(state, adjacent, direction);
    }
    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {return false;}
    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {return false;}
    // Everything sinks seq 0 abyss can stand on it unless sneaking
    @Override
    public @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        if (context instanceof EntityCollisionContext ecc && isAbyss(ecc.getEntity()) && context.isAbove(Shapes.block(), pos, false) && !context.isDescending()) {
            return Shapes.block();
        }
        return Shapes.empty();
    }
    public static boolean isAbyss(@Nullable Entity e) {
        if (!(e instanceof LivingEntity living)) return false;
        if (e.level().isClientSide) return "abyss".equals(ClientBeyonderCache.getPathway(e.getUUID())) && ClientBeyonderCache.getSequence(e.getUUID()) == 0;
        return BeyonderData.isBeyonder(living) && "abyss".equals(BeyonderData.getPathway(living)) && BeyonderData.getSequence(living) == 0;
    }
}