package de.jakob.lotm.story.engine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

final class StoryTerrainBlend {

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private StoryTerrainBlend() {}

    record Column(int ground, BlockState top, BlockState under, boolean snowy) {}

    static Column sample(ServerLevel level, int x, int z) {
        ChunkAccess chunk = level.getChunk(x >> 4, z >> 4);
        int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        boolean snowy = false;
        int min = level.getMinBuildHeight();
        for (; y > min; y--) {
            pos.setY(y);
            BlockState s = chunk.getBlockState(pos);
            if (s.is(Blocks.SNOW)) snowy = true;
            if (isTerrain(s)) break;
        }
        pos.setY(y);
        BlockState top = chunk.getBlockState(pos);
        pos.setY(y - 1);
        BlockState under = chunk.getBlockState(pos);
        if (!isTerrain(top)) top = Blocks.GRASS_BLOCK.defaultBlockState();
        if (!isTerrain(under) || under.is(Blocks.GRASS_BLOCK) || under.is(Blocks.PODZOL) || under.is(Blocks.MYCELIUM)) {
            under = top.is(BlockTags.SAND) ? top : top.is(BlockTags.BASE_STONE_OVERWORLD) ? top : Blocks.DIRT.defaultBlockState();
        }
        if (top.hasProperty(SnowyDirtBlock.SNOWY)) top = top.setValue(SnowyDirtBlock.SNOWY, false);
        return new Column(y, top, under, snowy);
    }

    static boolean isTerrain(BlockState s) {
        if (s.isAir() || !s.getFluidState().isEmpty() || s.canBeReplaced()) return false;
        if (s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS)) return false;
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.TERRACOTTA)
                || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.SANDSTONE)
                || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.ICE) || s.is(Blocks.PACKED_ICE) || s.is(Blocks.DIRT_PATH)
                || s.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    static boolean isTemplateGround(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.DIRT_PATH);
    }

    static double distance(BoundingBox box, int x, int z) {
        int dx = Math.max(Math.max(box.minX() - x, 0), x - box.maxX());
        int dz = Math.max(Math.max(box.minZ() - z, 0), z - box.maxZ());
        return Math.sqrt(dx * dx + dz * dz);
    }

    static int inset(BoundingBox box, int x, int z) {
        return Math.min(Math.min(x - box.minX(), box.maxX() - x), Math.min(z - box.minZ(), box.maxZ() - z));
    }

    private static double noise(int x, int z) {
        return Mth.sin(x * 0.31f + z * 0.07f) * 0.5 + Mth.cos(z * 0.27f - x * 0.11f) * 0.35 + Mth.sin((x + z) * 0.53f) * 0.15;
    }

    static void shape(ServerLevel level, BoundingBox box, int x, int z, int floor, int margin, Column c, BlockState foundation) {
        double d = distance(box, x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, floor, z);
        if (d <= 0) {
            int top = Math.max(box.maxY() + 8, c.ground() + 1);
            for (int y = floor + 1; y <= top; y++) {
                pos.setY(y);
                if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            }
            fillDown(level, pos, x, z, floor, c, foundation, 32);
            return;
        }
        if (margin <= 0) return;
        double t = Mth.clamp((d + noise(x, z) * margin * 0.25) / margin, 0, 1);
        t = t * t * (3 - 2 * t); // smoothstep
        int target = (int) Math.round(Mth.lerp(t, floor, c.ground()));
        if (target == c.ground()) return;
        if (c.ground() > target) {
            int top = level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
            for (int y = top; y > target; y--) {
                pos.setY(y);
                BlockState s = level.getBlockState(pos);
                if (s.isAir()) continue;
                if (y > c.ground() && !(s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.canBeReplaced())) continue;
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            }
            pos.setY(target);
            level.setBlock(pos, c.top(), FLAGS);
        } else {
            for (int y = c.ground() + 1; y < target; y++) {
                pos.setY(y);
                level.setBlock(pos, c.under(), FLAGS);
            }
            pos.setY(target);
            level.setBlock(pos, c.top(), FLAGS);
            pos.setY(target + 1);
            BlockState above = level.getBlockState(pos);
            if (!above.isAir() && above.canBeReplaced() && above.getFluidState().isEmpty()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
        }
        if (c.snowy()) {
            pos.setY(target + 1);
            if (level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.SNOW.defaultBlockState(), FLAGS);
        }
    }

    private static void fillDown(ServerLevel level, BlockPos.MutableBlockPos pos, int x, int z, int from, Column c, BlockState foundation, int depth) {
        int min = level.getMinBuildHeight();
        for (int y = from; y >= from - depth && y > min; y--) {
            pos.set(x, y, z);
            BlockState s = level.getBlockState(pos);
            boolean soft = s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS);
            if (!soft && y < from) break;
            level.setBlock(pos, y == from ? c.top() : from - y < 4 ? c.under() : foundation, FLAGS);
        }
    }

    static void dress(ServerLevel level, BoundingBox box, int x, int z, int floor, Column c, RandomSource random) {
        BlockPos pos = new BlockPos(x, floor, z);
        BlockState s = level.getBlockState(pos);
        if (!isTemplateGround(s) || s.is(c.top().getBlock())) return;
        boolean localGrass = c.top().is(Blocks.GRASS_BLOCK);
        boolean naturalTop = c.top().is(BlockTags.DIRT) || c.top().is(BlockTags.SAND) || c.top().is(Blocks.GRAVEL)
                || c.top().is(Blocks.SNOW_BLOCK) || c.top().is(Blocks.CLAY) || c.top().is(BlockTags.TERRACOTTA);
        if (!naturalTop) return;
        int in = inset(box, x, z);
        double chance = in == 0 ? 0.8 : in == 1 ? 0.55 : in == 2 ? 0.3 : in == 3 ? 0.12 : 0;
        if (s.is(Blocks.GRASS_BLOCK) && !localGrass) chance = 1;
        if (chance <= 0 || random.nextDouble() >= chance) return;
        level.setBlock(pos, c.top(), FLAGS);
        BlockPos up = pos.above();
        BlockState above = level.getBlockState(up);
        if (!localGrass && (above.is(Blocks.SHORT_GRASS) || above.is(Blocks.FERN) || above.is(BlockTags.SMALL_FLOWERS))) {
            level.setBlock(up, c.top().is(BlockTags.SAND) ? Blocks.DEAD_BUSH.defaultBlockState() : Blocks.AIR.defaultBlockState(), FLAGS);
        }
        if (c.snowy() && level.getBlockState(up).isAir()) level.setBlock(up, Blocks.SNOW.defaultBlockState(), FLAGS);
    }
}
