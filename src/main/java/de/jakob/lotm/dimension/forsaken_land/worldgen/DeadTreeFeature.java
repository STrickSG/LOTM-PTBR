package de.jakob.lotm.dimension.forsaken_land.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Leafless, twisted trees that died when the sun vanished from the land. Some of them are snapped in half.
 */
public class DeadTreeFeature extends Feature<DeadTreeConfiguration> {

    public DeadTreeFeature(Codec<DeadTreeConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<DeadTreeConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        DeadTreeConfiguration cfg = ctx.config();
        BlockPos origin = ctx.origin();

        BlockPos ground = origin.below();
        BlockState groundState = level.getBlockState(ground);
        if (!naturalGround(groundState) || !groundState.isFaceSturdy(level, ground, Direction.UP)) {
            return false;
        }
        if (!isFree(level, origin)) return false;

        int span = Math.max(0, cfg.maxHeight() - cfg.minHeight());
        int height = cfg.minHeight() + (span > 0 ? random.nextInt(span + 1) : 0);
        boolean broken = random.nextFloat() < cfg.brokenChance();
        if (broken) height = Math.max(2, height * 2 / 3);

        BlockState log = cfg.log();
        BlockState vertical = axis(log, Direction.Axis.Y);

        // exposed roots
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (random.nextInt(3) != 0) continue;
            BlockPos root = origin.relative(d);
            if (isFree(level, root) && level.getBlockState(root.below()).isFaceSturdy(level, root.below(), Direction.UP)) {
                setBlock(level, root, axis(log, d.getAxis()));
            }
        }

        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int leanAt = height > 4 && random.nextInt(3) == 0 ? 2 + random.nextInt(height - 3) : -1;

        BlockPos.MutableBlockPos pos = origin.mutable();
        int placed = 0;
        for (int i = 0; i < height; i++) {
            if (i == leanAt) {
                pos.move(lean);
                if (!isFree(level, pos)) break;
                setBlock(level, pos, axis(log, lean.getAxis()));
                pos.move(Direction.UP);
            }
            if (!isFree(level, pos)) break;
            setBlock(level, pos, vertical);
            placed++;

            if (i >= height / 3 && i < height - 1 && random.nextFloat() < cfg.branchChance()) {
                branch(level, random, pos.immutable(), log);
            }
            pos.move(Direction.UP);
        }

        if (!broken && placed >= 3) {
            BlockPos top = pos.below();
            int crown = 1 + random.nextInt(3);
            for (int b = 0; b < crown; b++) branch(level, random, top, log);
        }
        return placed > 0;
    }

    private void branch(WorldGenLevel level, RandomSource random, BlockPos from, BlockState log) {
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int len = 1 + random.nextInt(3);
        BlockPos.MutableBlockPos p = from.mutable();
        for (int j = 0; j < len; j++) {
            p.move(dir);
            if (j > 0 && random.nextBoolean()) p.move(Direction.UP);
            if (!isFree(level, p)) return;
            setBlock(level, p, axis(log, dir.getAxis()));
        }
        if (random.nextInt(3) == 0) {
            p.move(Direction.UP);
            if (isFree(level, p)) setBlock(level, p, axis(log, Direction.Axis.Y));
        }
    }

    /** Only on soil and bare rock, never on pavements, walls or roofs of the ruins and cities. */
    private static boolean naturalGround(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.BLACKSTONE) || state.is(Blocks.BASALT) || state.is(Blocks.CALCITE);
    }

    private static boolean isFree(WorldGenLevel level, BlockPos pos) {
        return level.isStateAtPosition(pos, s -> s.isAir() || (s.canBeReplaced() && s.getFluidState().isEmpty()));
    }

    private static BlockState axis(BlockState log, Direction.Axis axis) {
        return log.hasProperty(BlockStateProperties.AXIS) ? log.setValue(BlockStateProperties.AXIS, axis) : log;
    }
}
