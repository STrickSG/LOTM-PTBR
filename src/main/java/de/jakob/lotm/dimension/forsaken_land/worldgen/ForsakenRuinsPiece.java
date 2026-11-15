package de.jakob.lotm.dimension.forsaken_land.worldgen;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLand;
import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Procedural ruin piece. The whole layout is driven by a random source seeded with {@link #seed}, which is recreated
 * for every chunk the piece intersects, so all chunks agree on the layout. Only ground-dependent things (foundations
 * and fallen debris) look at the terrain, and they only ever look at columns of the chunk currently being decorated.
 */
public class ForsakenRuinsPiece extends StructurePiece {

    public static final int VARIANTS = 4;

    public static final ResourceKey<LootTable> CHEST_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "chests/forsaken_land/ruins"));
    public static final ResourceKey<LootTable> ARCHAEOLOGY_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "archaeology/forsaken_ruins"));

    private static final int RADIUS = 10;

    private final BlockPos anchor;
    private final int variant;
    private final Rotation rotation;
    private final long seed;

    public ForsakenRuinsPiece(BlockPos anchor, int variant, Rotation rotation, long seed) {
        super(ForsakenLandRegistries.RUINS_PIECE.get(), 0, bounds(anchor));
        this.anchor = anchor;
        this.variant = variant;
        this.rotation = rotation;
        this.seed = seed;
    }

    public ForsakenRuinsPiece(CompoundTag tag) {
        super(ForsakenLandRegistries.RUINS_PIECE.get(), tag);
        this.anchor = new BlockPos(tag.getInt("AX"), tag.getInt("AY"), tag.getInt("AZ"));
        this.variant = tag.getInt("Variant");
        this.rotation = Rotation.values()[Mth.clamp(tag.getInt("Rot"), 0, Rotation.values().length - 1)];
        this.seed = tag.getLong("Seed");
    }

    private static BoundingBox bounds(BlockPos a) {
        return new BoundingBox(a.getX() - RADIUS, a.getY() - 10, a.getZ() - RADIUS,
                a.getX() + RADIUS, a.getY() + 16, a.getZ() + RADIUS);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("AX", anchor.getX());
        tag.putInt("AY", anchor.getY());
        tag.putInt("AZ", anchor.getZ());
        tag.putInt("Variant", variant);
        tag.putInt("Rot", rotation.ordinal());
        tag.putLong("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource chunkRandom, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        RandomSource r = RandomSource.create(seed);
        Builder b = new Builder(level, chunkBox, chunkRandom, r, Palette.choose(level, anchor, r));
        switch (variant) {
            case 0 -> house(b, r);
            case 1 -> shrine(b, r);
            case 2 -> tower(b, r);
            default -> obelisk(b, r);
        }
    }

    // =========================================================================
    // Variants
    // =========================================================================

    /** A collapsed house: broken walls, a doorway, debris and sometimes a forgotten chest. */
    private void house(Builder b, RandomSource r) {
        int hx = 3 + r.nextInt(2);
        int hz = 4 + r.nextInt(2);
        int maxH = 3 + r.nextInt(3);
        int intactX = r.nextBoolean() ? hx : -hx;
        int intactZ = r.nextBoolean() ? hz : -hz;
        float diag = Mth.sqrt(4f * hx * hx + 4f * hz * hz);

        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                b.foundation(dx, dz, b.p.rubble);
            }
        }
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean missing = r.nextFloat() < 0.2f;
                BlockState floor = r.nextFloat() < 0.4f ? b.p.rubble : b.weathered(r);
                if (!missing) b.set(dx, 0, dz, floor);
            }
        }

        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean edgeX = Math.abs(dx) == hx, edgeZ = Math.abs(dz) == hz;
                if (!edgeX && !edgeZ) continue;

                float dist = Mth.sqrt((dx - intactX) * (dx - intactX) + (dz - intactZ) * (dz - intactZ)) / diag;
                int h = Math.round(maxH * (1.15f - dist * 1.1f)) + r.nextInt(3) - 1;
                if (edgeX && edgeZ) h += 1;
                h = Mth.clamp(h, 0, maxH + 1);
                boolean window = !edgeZ && dz == 0 && r.nextFloat() < 0.6f;

                for (int dy = 1; dy <= h; dy++) {
                    BlockState s = edgeX && edgeZ ? b.p.pillar : b.weathered(r);
                    boolean door = dz == -hz && dx == 0 && dy <= 2;
                    if (door || (window && dy == 2)) continue;
                    b.set(dx, dy, dz, s);
                }
                if (h > 0 && h <= maxH && r.nextFloat() < 0.25f) b.set(dx, h + 1, dz, b.p.slab);
            }
        }

        int debris = 4 + r.nextInt(5);
        for (int i = 0; i < debris; i++) {
            int dx = r.nextInt(hx * 2 - 1) - hx + 1;
            int dz = r.nextInt(hz * 2 - 1) - hz + 1;
            b.set(dx, 1, dz, b.debris(r));
        }

        if (r.nextFloat() < 0.55f) b.chest(hx - 1, 1, hz - 1, Direction.WEST);
        if (r.nextFloat() < 0.5f) b.set(-hx + 1, Math.max(1, maxH - 1), hz - 1, Blocks.COBWEB.defaultBlockState());
        int gravel = 1 + r.nextInt(2);
        for (int i = 0; i < gravel; i++) {
            b.suspicious(r.nextInt(hx * 2 - 1) - hx + 1, 0, r.nextInt(hz * 2 - 1) - hz + 1);
        }

        b.scatterOnGround(r, 4 + r.nextInt(4), Math.max(hx, hz) + 1, Math.max(hx, hz) + 4);
    }

    /** A ring of broken pillars around an old altar where unlit candles still stand. */
    private void shrine(Builder b, RandomSource r) {
        int radius = 4 + r.nextInt(2);
        int r2 = radius * radius + 1;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= r2) b.foundation(dx, dz, b.p.rubble);
            }
        }
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r2) continue;
                boolean missing = r.nextFloat() < 0.18f;
                BlockState s = d2 <= 2 ? b.p.chiseled : (d2 >= (radius - 1) * (radius - 1) ? b.weathered(r) : b.p.brick);
                if (!missing) b.set(dx, 0, dz, s);
            }
        }

        int pillars = 6 + r.nextInt(3);
        float offset = r.nextFloat() * Mth.TWO_PI;
        for (int k = 0; k < pillars; k++) {
            float angle = offset + Mth.TWO_PI * k / pillars;
            float cx = Mth.cos(angle), cz = Mth.sin(angle);
            int px = Math.round(cx * (radius + 1));
            int pz = Math.round(cz * (radius + 1));
            boolean toppled = r.nextFloat() < 0.35f;
            int height = toppled ? 0 : 1 + r.nextInt(6);
            int fallen = 2 + r.nextInt(3);

            b.foundation(px, pz, b.p.rubble);
            b.set(px, 0, pz, b.p.brick);
            for (int dy = 1; dy <= height; dy++) b.set(px, dy, pz, dy == 1 ? b.p.brick : b.p.pillar);
            if (height >= 5) b.set(px, height + 1, pz, b.p.chiseled);

            if (toppled) {
                for (int i = 0; i < fallen; i++) {
                    int fx = Math.round(cx * (radius + 2 + i));
                    int fz = Math.round(cz * (radius + 2 + i));
                    b.onGround(fx, fz, b.p.pillar);
                }
            }
        }

        b.set(0, 1, 0, b.p.accent);
        b.set(0, 2, 0, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1 + r.nextInt(4)));
        if (r.nextFloat() < 0.45f) b.chest(0, 1, 2, Direction.NORTH);
        b.suspicious(r.nextInt(5) - 2, 0, -2 - r.nextInt(2));
        b.scatterOnGround(r, 3 + r.nextInt(4), radius + 2, radius + 5);
    }

    /** The stump of a watchtower with a collapsed upper floor. */
    private void tower(Builder b, RandomSource r) {
        int half = 2;
        int height = 6 + r.nextInt(6);
        int collapsedSide = r.nextInt(4);

        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                b.foundation(dx, dz, b.p.rubble);
            }
        }
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                BlockState floor = r.nextFloat() < 0.5f ? b.p.rubble : b.weathered(r);
                b.set(dx, 0, dz, floor);
            }
        }

        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                boolean edgeX = Math.abs(dx) == half, edgeZ = Math.abs(dz) == half;
                if (!edgeX && !edgeZ) continue;
                boolean corner = edgeX && edgeZ;
                int side = dz == -half ? 0 : dx == half ? 1 : dz == half ? 2 : 3;

                int h = corner ? height - r.nextInt(3) : height - r.nextInt(height / 2 + 1);
                if (side == collapsedSide && !corner) h -= r.nextInt(height / 2 + 1);
                h = Math.max(0, h);

                for (int dy = 1; dy <= h; dy++) {
                    boolean door = side == 0 && dx == 0 && dy <= 2;
                    boolean slit = !corner && (dx == 0 || dz == 0) && (dy == 4 || dy == 8) && r.nextFloat() < 0.7f;
                    if (door || slit) continue;
                    b.set(dx, dy, dz, corner ? b.p.pillar : b.weathered(r));
                }
            }
        }

        for (int dx = -half + 1; dx <= half - 1; dx++) {
            for (int dz = -half + 1; dz <= half - 1; dz++) {
                if (r.nextFloat() < 0.45f) b.set(dx, 5, dz, b.p.slab);
            }
        }
        for (int i = 0; i < 3; i++) b.set(r.nextInt(3) - 1, 1, r.nextInt(3) - 1, b.debris(r));
        if (r.nextFloat() < 0.4f) b.chest(1, 1, 1, Direction.NORTH);

        b.scatterOnGround(r, 6 + r.nextInt(6), half + 1, half + 6);
    }

    /** A toppled obelisk on its pedestal, the broken tip lying in the dirt. */
    private void obelisk(Builder b, RandomSource r) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                b.foundation(dx, dz, b.p.rubble);
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (rim && r.nextFloat() < 0.35f) continue;
                b.set(dx, 0, dz, rim ? b.weathered(r) : b.p.brick);
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                b.set(dx, 1, dz, dx == 0 && dz == 0 ? b.p.chiseled : b.weathered(r));
            }
        }

        boolean intact = r.nextFloat() < 0.25f;
        int column = intact ? 5 + r.nextInt(3) : 2 + r.nextInt(3);
        for (int dy = 2; dy < 2 + column; dy++) b.set(0, dy, 0, b.p.pillar);
        if (intact) {
            b.set(0, 2 + column, 0, b.p.accent);
            b.set(0, 3 + column, 0, b.p.wall);
        } else {
            Direction fall = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int length = 2 + r.nextInt(3);
            for (int i = 0; i < length; i++) {
                b.onGround(fall.getStepX() * (3 + i), fall.getStepZ() * (3 + i), i == length - 1 ? b.p.accent : b.p.pillar);
            }
        }

        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            int h = r.nextInt(3);
            for (int dy = 1; dy <= h; dy++) b.set(c[0], dy, c[1], b.p.wall);
        }
        if (r.nextFloat() < 0.6f) b.suspicious(r.nextBoolean() ? 2 : -2, 0, 0);
        b.scatterOnGround(r, 2 + r.nextInt(3), 3, 6);
    }

    // =========================================================================
    // Palette
    // =========================================================================

    private record Palette(BlockState brick, BlockState cracked, BlockState mossy, BlockState chiseled,
                           BlockState rubble, BlockState slab, BlockState wall, BlockState pillar, BlockState accent) {

        static final Palette STONE = new Palette(
                s(Blocks.STONE_BRICKS), s(Blocks.CRACKED_STONE_BRICKS), s(Blocks.MOSSY_STONE_BRICKS),
                s(Blocks.CHISELED_STONE_BRICKS), s(Blocks.COBBLESTONE), s(Blocks.STONE_BRICK_SLAB),
                s(Blocks.STONE_BRICK_WALL), s(Blocks.STONE_BRICKS), s(Blocks.CHISELED_STONE_BRICKS));

        static final Palette DEEPSLATE = new Palette(
                s(Blocks.DEEPSLATE_BRICKS), s(Blocks.CRACKED_DEEPSLATE_BRICKS), s(Blocks.CRACKED_DEEPSLATE_TILES),
                s(Blocks.CHISELED_DEEPSLATE), s(Blocks.COBBLED_DEEPSLATE), s(Blocks.DEEPSLATE_BRICK_SLAB),
                s(Blocks.DEEPSLATE_BRICK_WALL), s(Blocks.POLISHED_DEEPSLATE), s(Blocks.CHISELED_DEEPSLATE));

        static final Palette TUFF = new Palette(
                s(Blocks.TUFF_BRICKS), s(Blocks.TUFF), s(Blocks.POLISHED_TUFF),
                s(Blocks.CHISELED_TUFF_BRICKS), s(Blocks.TUFF), s(Blocks.TUFF_BRICK_SLAB),
                s(Blocks.TUFF_BRICK_WALL), s(Blocks.POLISHED_TUFF), s(Blocks.CHISELED_TUFF));

        static final Palette BLACKSTONE = new Palette(
                s(Blocks.POLISHED_BLACKSTONE_BRICKS), s(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS), s(Blocks.BLACKSTONE),
                s(Blocks.CHISELED_POLISHED_BLACKSTONE), s(Blocks.BLACKSTONE), s(Blocks.POLISHED_BLACKSTONE_BRICK_SLAB),
                s(Blocks.POLISHED_BLACKSTONE_BRICK_WALL), s(Blocks.POLISHED_BLACKSTONE), s(Blocks.GILDED_BLACKSTONE));

        /** The scorched barrens remember the Ancient Sun God; the highlands were built from their dark rock. */
        static Palette choose(WorldGenLevel level, BlockPos anchor, RandomSource r) {
            float roll = r.nextFloat();
            var biome = level.getBiome(anchor);
            if (biome.is(ForsakenLand.ASHEN_BARRENS)) return roll < 0.65f ? BLACKSTONE : TUFF;
            if (biome.is(ForsakenLand.SHADOWED_HIGHLANDS)) return roll < 0.5f ? DEEPSLATE : roll < 0.8f ? TUFF : STONE;
            if (roll < 0.40f) return STONE;
            if (roll < 0.68f) return DEEPSLATE;
            if (roll < 0.92f) return TUFF;
            return BLACKSTONE;
        }

        private static BlockState s(Block block) {
            return block.defaultBlockState();
        }
    }

    // =========================================================================
    // Placement helper
    // =========================================================================

    private final class Builder {
        final WorldGenLevel level;
        final BoundingBox box;
        final RandomSource chunkRandom;
        final RandomSource layout;
        final Palette p;

        Builder(WorldGenLevel level, BoundingBox box, RandomSource chunkRandom, RandomSource layout, Palette p) {
            this.level = level;
            this.box = box;
            this.chunkRandom = chunkRandom;
            this.layout = layout;
            this.p = p;
        }

        BlockPos pos(int dx, int dy, int dz) {
            int x, z;
            switch (rotation) {
                case CLOCKWISE_90 -> { x = -dz; z = dx; }
                case CLOCKWISE_180 -> { x = -dx; z = -dz; }
                case COUNTERCLOCKWISE_90 -> { x = dz; z = -dx; }
                default -> { x = dx; z = dz; }
            }
            return anchor.offset(x, dy, z);
        }

        boolean columnInside(BlockPos pos) {
            return pos.getX() >= box.minX() && pos.getX() <= box.maxX()
                    && pos.getZ() >= box.minZ() && pos.getZ() <= box.maxZ();
        }

        BlockState weathered(RandomSource r) {
            float f = r.nextFloat();
            return f < 0.55f ? p.brick : f < 0.82f ? p.cracked : p.mossy;
        }

        BlockState debris(RandomSource r) {
            float f = r.nextFloat();
            return f < 0.45f ? p.rubble : f < 0.7f ? p.slab : f < 0.85f ? Blocks.GRAVEL.defaultBlockState() : p.cracked;
        }

        void set(int dx, int dy, int dz, BlockState state) {
            setAbs(pos(dx, dy, dz), state);
        }

        void setAbs(BlockPos pos, BlockState state) {
            if (!box.isInside(pos)) return;
            BlockState s = state.rotate(rotation);
            if (s.hasProperty(BlockStateProperties.WATERLOGGED)) {
                s = s.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
            }
            level.setBlock(pos, s, 2);
        }

        /** Fills the gap between the terrain and the floor (dy = 0) of this column. */
        void foundation(int dx, int dz, BlockState state) {
            BlockPos top = pos(dx, 0, dz);
            if (!columnInside(top)) return;
            int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, top.getX(), top.getZ());
            int from = Math.max(ground, anchor.getY() - 8);
            for (int y = from; y < anchor.getY(); y++) {
                setAbs(new BlockPos(top.getX(), y, top.getZ()), state);
            }
        }

        /** Places a block resting on the terrain of the given column. */
        void onGround(int dx, int dz, BlockState state) {
            BlockPos column = pos(dx, 0, dz);
            if (!columnInside(column)) return;
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, column.getX(), column.getZ());
            if (Math.abs(y - anchor.getY()) > 8) return;
            setAbs(new BlockPos(column.getX(), y, column.getZ()), state);
        }

        void scatterOnGround(RandomSource r, int count, int minDist, int maxDist) {
            for (int i = 0; i < count; i++) {
                float a = r.nextFloat() * Mth.TWO_PI;
                float d = minDist + r.nextFloat() * (maxDist - minDist);
                BlockState s = debris(r);
                onGround(Math.round(Mth.cos(a) * d), Math.round(Mth.sin(a) * d), s);
            }
        }

        void chest(int dx, int dy, int dz, Direction facing) {
            BlockPos pos = pos(dx, dy, dz);
            BlockState chest = Blocks.CHEST.defaultBlockState()
                    .setValue(ChestBlock.FACING, rotation.rotate(facing))
                    .setValue(ChestBlock.WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
            createChest(level, box, chunkRandom, pos, CHEST_LOOT, chest);
        }

        void suspicious(int dx, int dy, int dz) {
            BlockPos pos = pos(dx, dy, dz);
            if (!box.isInside(pos)) return;
            level.setBlock(pos, Blocks.SUSPICIOUS_GRAVEL.defaultBlockState(), 2);
            if (level.getBlockEntity(pos) instanceof BrushableBlockEntity brushable) {
                brushable.setLootTable(ARCHAEOLOGY_LOOT, pos.asLong() ^ seed);
            }
        }
    }
}
