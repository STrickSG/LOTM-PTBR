package de.jakob.lotm.dimension.forsaken_land.chernobyl;

import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.HashMap;
import java.util.Map;

public class ChernobylRuinPiece extends StructurePiece {

    public enum Kind { STACK, SARCOPHAGUS, VENT, PYLON, RUBBLE, MOUTH, COOLING_TOWER, CRANE, FERRIS_WHEEL, SIGN, FENCE, TRUCK }

    private final Kind kind;
    private final int x, y, z;
    private final int facing;
    private final int size;
    private final long seed;

    public ChernobylRuinPiece(Kind kind, int x, int y, int z, int facing, int size, long seed) {
        super(ForsakenLandRegistries.CHERNOBYL_RUIN.get(), 0, box(kind, x, y, z, size));
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.facing = facing;
        this.size = size;
        this.seed = seed;
    }

    public ChernobylRuinPiece(CompoundTag tag) {
        super(ForsakenLandRegistries.CHERNOBYL_RUIN.get(), tag);
        this.kind = Kind.valueOf(tag.getString("Kind"));
        this.x = tag.getInt("X");
        this.y = tag.getInt("Y");
        this.z = tag.getInt("Z");
        this.facing = tag.getInt("Facing");
        this.size = tag.getInt("Size");
        this.seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.name());
        tag.putInt("X", x);
        tag.putInt("Y", y);
        tag.putInt("Z", z);
        tag.putInt("Facing", facing);
        tag.putInt("Size", size);
        tag.putLong("Seed", seed);
    }

    private static BoundingBox box(Kind kind, int x, int y, int z, int size) {
        return switch (kind) {
            case STACK -> new BoundingBox(x - 8, y, z - 8, x + 8, y + size + 6, z + 8);
            case SARCOPHAGUS -> new BoundingBox(x - 16, y, z - 16, x + 16, y + 26, z + 16);
            case VENT -> new BoundingBox(x - 3, y, z - 3, x + 3, y + size + 3, z + 3);
            case PYLON -> new BoundingBox(x - 7, y, z - 7, x + 7, y + 30, z + 7);
            case RUBBLE -> new BoundingBox(x - size - 8, y - 1, z - size - 8, x + size + 8, y + 6, z + size + 8);
            case MOUTH -> new BoundingBox(x - 18, y - 2, z - 18, x + 18, y + 9, z + 18);
            case COOLING_TOWER -> new BoundingBox(x - 17, y - 12, z - 17, x + 17, y + size + 2, z + 17);
            case CRANE -> new BoundingBox(x - 28, y - 12, z - 28, x + 28, y + size + 10, z + 28);
            case FERRIS_WHEEL -> new BoundingBox(x - 15, y - 12, z - 15, x + 15, y + 32, z + 15);
            case SIGN -> new BoundingBox(x - 3, y - 12, z - 3, x + 3, y + 9, z + 3);
            case FENCE -> new BoundingBox(x - size - 1, y - 40, z - size - 1, x + size + 1, y + 40, z + size + 1);
            case TRUCK -> new BoundingBox(x - 8, y - 2, z - 8, x + 8, y + 5, z + 8);
        };
    }


    private final Map<BlockPos, BlockState> blocks = new HashMap<>();

    private void put(int bx, int by, int bz, BlockState s) {
        blocks.put(new BlockPos(bx, by, bz), s);
    }

    private void put(int bx, int by, int bz, Block b) {
        put(bx, by, bz, b.defaultBlockState());
    }

    private double hash(int bx, int by, int bz, int salt) {
        long n = seed ^ (bx * 73856093L) ^ (by * 19349663L) ^ (bz * 83492791L) ^ (salt * 2654435761L);
        n = (n ^ (n >>> 13)) * 1274126177L;
        n ^= n >>> 16;
        return (n & 0xFFFFFF) / (double) 0x1000000;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        blocks.clear();
        switch (kind) {
            case STACK -> stack();
            case SARCOPHAGUS -> sarcophagus();
            case VENT -> vent();
            case PYLON -> pylon();
            case RUBBLE -> rubble(level);
            case MOUTH -> mouth(level);
            case COOLING_TOWER -> coolingTower();
            case CRANE -> crane();
            case FERRIS_WHEEL -> ferrisWheel();
            case SIGN -> sign();
            case FENCE -> fence(level, chunkBox);
            case TRUCK -> truck();
        }
        connect();
        if (kind != Kind.RUBBLE && kind != Kind.MOUTH && kind != Kind.FENCE) foundation(level, chunkBox);
        for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
            if (chunkBox.isInside(e.getKey())) level.setBlock(e.getKey(), e.getValue(), 2);
        }
        blocks.clear();
    }

    private void stack() {
        int h = size;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int k = 0; k < 5; k++) {
                    if (k == 4 && (Math.abs(dx) == 5 || Math.abs(dz) == 5) && hash(dx, k, dz, 1) < 0.5) continue;
                    put(x + dx, y + k, z + dz, hash(dx, k, dz, 2) < 0.15 ? Blocks.CRACKED_STONE_BRICKS
                            : hash(dx, k, dz, 3) < 0.1 ? Blocks.BLACK_CONCRETE : Blocks.GRAY_CONCRETE);
                }
            }
        }
        for (int k = 0; k <= h; k++) {
            double r = 3.4 - 1.3 * k / h;
            boolean red = (k / 6) % 2 == 0;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > r || d < r - 1.2) continue;
                    if (k > h - 8 && hash(dx, k, dz, 4) < (k - (h - 8)) / 10.0) continue;
                    Block b = red ? Blocks.RED_TERRACOTTA : Blocks.WHITE_TERRACOTTA;
                    if (k > h - 12 && hash(dx, k, dz, 5) < 0.3) b = Blocks.BLACK_CONCRETE;
                    else if (hash(dx, k, dz, 6) < 0.06) b = red ? Blocks.BROWN_TERRACOTTA : Blocks.LIGHT_GRAY_TERRACOTTA;
                    put(x + dx, y + 5 + k, z + dz, b);
                }
            }
        }
        int top = h - 4;
        for (int k = 0; k <= top; k++) {
            int half = (int) Math.round(Mth.lerp(k / (double) top, 6, 4));
            int yy = y + 5 + k;
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    if (hash(sx, k, sz, 7) < 0.04) continue;
                    put(x + sx * half, yy, z + sz * half, k % 8 == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : Blocks.ANDESITE_WALL.defaultBlockState());
                }
            }
            if (k % 8 == 0) {
                for (int i = -half; i <= half; i++) {
                    for (int[] p : new int[][]{{i, -half}, {i, half}, {-half, i}, {half, i}}) {
                        if (hash(p[0], k, p[1], 8) < 0.08) continue;
                        if (Math.abs(p[0]) == half && Math.abs(p[1]) == half) continue;
                        put(x + p[0], yy, z + p[1], Blocks.IRON_BARS);
                    }
                }
                if (k == 16 || k == 32) {
                    for (int dx = -half + 1; dx <= half - 1; dx++) {
                        for (int dz = -half + 1; dz <= half - 1; dz++) {
                            if (blocks.containsKey(new BlockPos(x + dx, yy, z + dz)) || hash(dx, k, dz, 9) < 0.2) continue;
                            if (Math.sqrt(dx * dx + dz * dz) < 3.4 - 1.3 * k / h) continue;
                            put(x + dx, yy, z + dz, Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                        }
                    }
                }
            } else {
                int phase = k % 8;
                for (int face = 0; face < 4; face++) {
                    int a = -half + phase * (2 * half) / 8;
                    int[] p = switch (face) {
                        case 0 -> new int[]{a, -half};
                        case 1 -> new int[]{-a, half};
                        case 2 -> new int[]{-half, -a};
                        default -> new int[]{half, a};
                    };
                    if (hash(face, k, a, 10) < 0.1) continue;
                    put(x + p[0], yy, z + p[1], Blocks.IRON_BARS);
                }
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            put(x + sx * 4, y + 5 + top + 1, z, Blocks.REDSTONE_LAMP);
        }
    }

    private void sarcophagus() {
        Direction out = Direction.from2DDataValue(facing);
        Direction side = out.getClockWise();
        int len = 22, wid = 14;
        for (int a = -len / 2; a <= len / 2; a++) {
            for (int b = -wid / 2; b <= wid / 2; b++) {
                int step = Math.max(0, (a + len / 2) / 5);
                int height = 20 - step * 4;
                if (a > len / 2 - 2) height = 4;
                for (int k = 0; k <= height; k++) {
                    int bx = x + out.getStepX() * a + side.getStepX() * b;
                    int bz = z + out.getStepZ() * a + side.getStepZ() * b;
                    boolean shell = Math.abs(b) == wid / 2 || k == height || a == -len / 2 || (a + len / 2) % 5 == 4;
                    if (!shell && k > 3) continue;
                    if (k == height && Math.abs(b) < 4 && Math.abs(a) < 5 && hash(a, k, b, 11) < 0.75) continue;
                    Block block;
                    if (k == height) {
                        double r = hash(a, k, b, 12);
                        block = r < 0.35 ? Blocks.OXIDIZED_CUT_COPPER : r < 0.6 ? Blocks.WEATHERED_CUT_COPPER : r < 0.8 ? Blocks.IRON_BLOCK : Blocks.GRAY_CONCRETE;
                    } else {
                        double r = hash(a, k, b, 13);
                        block = r < 0.12 ? Blocks.CRACKED_STONE_BRICKS : r < 0.2 ? Blocks.BLACK_CONCRETE : r < 0.3 ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAY_CONCRETE;
                    }
                    if (Math.abs(b) == wid / 2 && k % 6 == 3 && (a & 3) == 1) block = Blocks.IRON_BARS;
                    put(bx, y + k, bz, block);
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            int a = (int) (hash(i, 0, 0, 14) * 10) - 5, b = (int) (hash(i, 0, 1, 14) * 8) - 4;
            int bx = x + out.getStepX() * a + side.getStepX() * b, bz = z + out.getStepZ() * a + side.getStepZ() * b;
            int len2 = 2 + (int) (hash(i, 0, 2, 14) * 4);
            for (int k = 0; k < len2; k++) put(bx, y + 19 + k, bz, Blocks.IRON_BARS);
        }
    }

    private void vent() {
        int h = size;
        boolean lean = hash(0, 0, 0, 15) < 0.5;
        Direction dir = Direction.from2DDataValue(facing);
        for (int k = 0; k <= h; k++) {
            int off = lean && k > h / 2 ? 1 : 0;
            int cx = x + dir.getStepX() * off, cz = z + dir.getStepZ() * off;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > 2.2 || d < 1.2) continue;
                    if (k > h - 3 && hash(dx, k, dz, 16) < 0.4) continue;
                    Block b = k % 5 == 0 ? Blocks.POLISHED_DEEPSLATE : hash(dx, k, dz, 17) < 0.2 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS;
                    put(cx + dx, y + k, cz + dz, b);
                }
            }
            if (k == h) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if ((dx != 0 || dz != 0) && hash(dx, k, dz, 18) < 0.6) put(cx + dx, y + k + 1, cz + dz, Blocks.IRON_BARS);
                    }
                }
            }
        }
    }

    private void pylon() {
        int h = 22;
        Direction across = Direction.from2DDataValue(facing).getClockWise();
        for (int k = 0; k <= h; k++) {
            int half = k < 14 ? 2 : 1;
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) put(x + sx * half, y + k, z + sz * half, Blocks.ANDESITE_WALL);
            }
            if (k % 4 == 0 || k == 13) {
                for (int i = -half + 1; i <= half - 1; i++) {
                    put(x + i, y + k, z - half, Blocks.IRON_BARS);
                    put(x + i, y + k, z + half, Blocks.IRON_BARS);
                    put(x - half, y + k, z + i, Blocks.IRON_BARS);
                    put(x + half, y + k, z + i, Blocks.IRON_BARS);
                }
            }
        }
        for (int i = -6; i <= 6; i++) {
            put(x + across.getStepX() * i, y + h, z + across.getStepZ() * i, Blocks.POLISHED_ANDESITE);
            if (Math.abs(i) == 6 || Math.abs(i) == 3) {
                int drop = 2 + (int) (hash(i, 0, 0, 19) * 5);
                for (int k = 1; k <= drop; k++) {
                    put(x + across.getStepX() * i, y + h - k, z + across.getStepZ() * i, Blocks.CHAIN.defaultBlockState());
                }
            }
        }
        put(x, y + h + 1, z, Blocks.ANDESITE_WALL);
        put(x, y + h + 2, z, Blocks.LIGHTNING_ROD);
    }

    private void rubble(WorldGenLevel level) {
        Direction out = Direction.from2DDataValue(facing);
        Direction side = out.getClockWise();
        int len = size;
        for (int a = 0; a <= len; a++) {
            int halfWidth = 4 + a * 3 / 4;
            for (int b = -halfWidth - 1; b <= halfWidth + 1; b++) {
                int bx = x + out.getStepX() * a + side.getStepX() * b, bz = z + out.getStepZ() * a + side.getStepZ() * b;
                double n = hash(a / 2, 0, b / 2, 20) * 0.7 + hash(a, 0, b, 21) * 0.5;
                double falloff = 1.0 - a / (double) (len + 2);
                int pile = (int) Math.floor(n * 3.2 * falloff - 0.4);
                if (Math.abs(b) <= 1 && a < 10) pile = Math.min(pile, 1);
                if (pile <= 0) {
                    if (hash(a, 1, b, 22) < 0.12 * falloff) put(bx, y, bz, Blocks.GRAVEL);
                    continue;
                }
                for (int k = 0; k < pile; k++) put(bx, y + k, bz, debris(a, k, b, k == pile - 1));
            }
        }
        for (int i = 0; i < 3; i++) {
            int a = 3 + (int) (hash(i, 2, 0, 23) * (len - 6));
            int b0 = -3 + (int) (hash(i, 2, 1, 23) * 3);
            int length = 4 + (int) (hash(i, 2, 2, 23) * 4);
            for (int t = 0; t < length; t++) {
                int bx = x + out.getStepX() * (a + t / 3) + side.getStepX() * (b0 + t);
                int bz = z + out.getStepZ() * (a + t / 3) + side.getStepZ() * (b0 + t);
                put(bx, y + 1, bz, Blocks.IRON_BARS);
            }
        }
    }

    private BlockState debris(int a, int k, int b, boolean top) {
        double r = hash(a, k, b, 24);
        if (top && r < 0.18) {
            return Blocks.STONE_BRICK_SLAB.defaultBlockState();
        }
        if (top && r < 0.28) {
            Direction d = Direction.from2DDataValue((int) (hash(a, k, b, 25) * 4));
            return Blocks.POLISHED_DIORITE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d);
        }
        if (r < 0.4) return Blocks.POLISHED_DIORITE.defaultBlockState();
        if (r < 0.55) return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        if (r < 0.68) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (r < 0.8) return Blocks.GRAVEL.defaultBlockState();
        if (r < 0.9) return Blocks.GRAY_CONCRETE.defaultBlockState();
        return Blocks.ANDESITE.defaultBlockState();
    }

    private void mouth(WorldGenLevel level) {
        Direction out = Direction.from2DDataValue(facing);
        Direction side = out.getClockWise();
        int halfWidth = size;
        for (int s = -1; s <= 1; s += 2) {
            int height = s < 0 ? 7 : 4;
            int bx = x + side.getStepX() * s * halfWidth, bz = z + side.getStepZ() * s * halfWidth;
            for (int k = -2; k < height; k++) {
                for (int d = 0; d <= 1; d++) {
                    for (int e = 0; e <= 1; e++) {
                        int px = bx + out.getStepX() * d + side.getStepX() * e * s;
                        int pz = bz + out.getStepZ() * d + side.getStepZ() * e * s;
                        if (k == height - 1 && hash(d, k, e + s, 26) < 0.5) continue;
                        Block b = k < 0 ? Blocks.GRAY_CONCRETE : ((k + d + e) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
                        put(px, y + k, pz, b);
                    }
                }
            }
        }
        for (int b = -halfWidth + 2; b <= halfWidth - 2; b++) {
            if (Math.abs(b) <= 1) continue;
            int a = b < 0 ? 1 : -1;
            int bx = x + side.getStepX() * b + out.getStepX() * a, bz = z + side.getStepZ() * b + out.getStepZ() * a;
            put(bx, y, bz, (b & 1) == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
        }
    }


    private void coolingTower() {
        int h = size;
        for (int k = 0; k <= h; k++) {
            double t = Math.min(k / (h * 0.75), 1.0);
            double r = 13.5 - 4.5 * Math.sin(t * Math.PI / 2) + Math.max(0, k - h * 0.75) * 0.3;
            for (int dx = -15; dx <= 15; dx++) {
                for (int dz = -15; dz <= 15; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > r + 0.5 || d < r - 0.7) continue;
                    double angle = Math.atan2(dz, dx);
                    double rim = h - 9 * (0.5 + 0.5 * Math.sin(angle * 2 + seed % 7)) - 4 * hash((int) (angle * 8), 0, 0, 30);
                    if (k > rim) continue;
                    if (k < 5 && Math.abs(Math.sin(angle * 6)) < 0.25 && k < 4 - Math.abs(Math.sin(angle * 6)) * 8) continue;
                    Block b = k % 7 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : hash(dx, k, dz, 31) < 0.08 ? Blocks.CRACKED_STONE_BRICKS
                            : hash(dx, k, dz, 32) < 0.05 ? Blocks.BLACK_CONCRETE : Blocks.GRAY_CONCRETE;
                    put(x + dx, y + k, z + dz, b);
                    double arc = angle - (facing * Math.PI / 2);
                    while (arc > Math.PI) arc -= 2 * Math.PI;
                    while (arc < -Math.PI) arc += 2 * Math.PI;
                    if (Math.abs(arc) < 0.6 && k <= rim + 2) {
                        int sx = (int) Math.round(dx * (r + 1.6) / Math.max(d, 0.1)), sz = (int) Math.round(dz * (r + 1.6) / Math.max(d, 0.1));
                        if (hash(sx, k, sz, 33) > 0.12) put(x + sx, y + k, z + sz, Blocks.SCAFFOLDING);
                    }
                }
            }
        }
    }

    private void crane() {
        Direction jib = Direction.from2DDataValue(facing);
        Direction across = jib.getClockWise();
        int h = size;

        for (int k = 0; k <= h; k++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    put(x + sx, y + k, z + sz, rusty(sx, k, sz));
                }
            }
            int phase = k % 4;
            if (phase == 0) {
                put(x, y + k, z - 1, Blocks.IRON_BARS);
                put(x, y + k, z + 1, Blocks.IRON_BARS);
                put(x - 1, y + k, z, Blocks.IRON_BARS);
                put(x + 1, y + k, z, Blocks.IRON_BARS);
            } else if (phase == 2) {
                put(x, y + k, z - 1, Blocks.IRON_BARS);
                put(x + 1, y + k, z, Blocks.IRON_BARS);
            }
        }

        int deck = y + h + 1;
        for (int i = -2; i <= 2; i++) {
            for (int s = -1; s <= 1; s++) {
                put(x + jib.getStepX() * i + across.getStepX() * s, deck, z + jib.getStepZ() * i + across.getStepZ() * s,
                        Blocks.YELLOW_CONCRETE.defaultBlockState());
            }
        }
        int cx = x + across.getStepX() * 2 + jib.getStepX(), cz = z + across.getStepZ() * 2 + jib.getStepZ();
        for (int i = 0; i <= 1; i++) {
            int bx = cx + jib.getStepX() * i, bz = cz + jib.getStepZ() * i;
            put(bx, deck, bz, Blocks.YELLOW_CONCRETE.defaultBlockState());
            put(bx, deck + 1, bz, i == 1 ? Blocks.GRAY_STAINED_GLASS_PANE.defaultBlockState() : Blocks.YELLOW_CONCRETE.defaultBlockState());
            put(bx, deck + 2, bz, Blocks.YELLOW_CONCRETE.defaultBlockState());
        }

        for (int k = 1; k <= 6; k++) put(x, deck + k, z, k == 6 ? Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
        put(x, deck + 7, z, Blocks.LIGHTNING_ROD.defaultBlockState());

        int length = 22 + (int) (hash(0, 2, 0, 35) * 4);
        int broken = length - 1 - (int) (hash(0, 3, 0, 35) * 3);
        for (int i = 3; i <= broken; i++) {
            int bx = x + jib.getStepX() * i, bz = z + jib.getStepZ() * i;
            for (int s = -1; s <= 1; s += 2) {
                put(bx + across.getStepX() * s, deck, bz + across.getStepZ() * s, rusty(i, s, 0));
            }
            put(bx, deck + 2, bz, rusty(i, 2, 0));
            if ((i & 1) == 0) {
                put(bx + across.getStepX(), deck + 1, bz + across.getStepZ(), Blocks.IRON_BARS.defaultBlockState());
            } else {
                put(bx - across.getStepX(), deck + 1, bz - across.getStepZ(), Blocks.IRON_BARS.defaultBlockState());
            }
        }

        for (int i = -3; i >= -9; i--) {
            int bx = x + jib.getStepX() * i, bz = z + jib.getStepZ() * i;
            for (int s = -1; s <= 1; s += 2) put(bx + across.getStepX() * s, deck, bz + across.getStepZ() * s, rusty(i, s, 1));
            if (i % 2 == 0) put(bx, deck, bz, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int i = -7; i >= -9; i--) {
            for (int s = -1; s <= 1; s++) {
                int bx = x + jib.getStepX() * i + across.getStepX() * s, bz = z + jib.getStepZ() * i + across.getStepZ() * s;
                put(bx, deck - 1, bz, Blocks.GRAY_CONCRETE.defaultBlockState());
                put(bx, deck - 2, bz, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
            }
        }

        for (int sign = -1; sign <= 1; sign += 2) {
            int reach = sign > 0 ? 18 : 8;
            for (int i = 1; i <= reach; i++) {
                int drop = (int) Math.round(i * 4.0 / reach);
                put(x + jib.getStepX() * i * sign, deck + 6 - drop, z + jib.getStepZ() * i * sign, Blocks.CHAIN.defaultBlockState());
            }
        }

        int hookAt = 12 + (int) (hash(0, 4, 0, 36) * 6);
        int tx = x + jib.getStepX() * hookAt, tz = z + jib.getStepZ() * hookAt;
        put(tx, deck - 1, tz, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        int drop = 8 + (int) (hash(0, 1, 0, 36) * 12);
        for (int k = 2; k <= drop; k++) put(tx, deck - k, tz, Blocks.CHAIN.defaultBlockState());
        put(tx, deck - drop - 1, tz, Blocks.IRON_BLOCK.defaultBlockState());
        put(tx, deck - drop - 2, tz, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
    }

    private BlockState rusty(int a, int b, int c) {
        double r = hash(a, b, c, 34);
        return (r < 0.18 ? Blocks.ORANGE_TERRACOTTA : r < 0.24 ? Blocks.BROWN_TERRACOTTA : Blocks.YELLOW_CONCRETE).defaultBlockState();
    }

    private void ferrisWheel() {
        Direction out = Direction.from2DDataValue(facing);
        Direction side = out.getClockWise();
        int r = 12, hubY = y + r + 4;
        for (int w = -2; w <= 2; w += 4) {
            for (int k = 0; k <= hubY - y; k++) {
                for (int leg = -1; leg <= 1; leg += 2) {
                    int spread = (int) Math.round((hubY - y - k) * 0.45);
                    int bx = x + out.getStepX() * w + side.getStepX() * leg * spread;
                    int bz = z + out.getStepZ() * w + side.getStepZ() * leg * spread;
                    put(bx, y + k, bz, Blocks.WHITE_CONCRETE);
                }
            }
        }
        for (int w = -2; w <= 2; w++) put(x + out.getStepX() * w, hubY, z + out.getStepZ() * w, Blocks.IRON_BLOCK);
        for (int w = -1; w <= 1; w += 2) {
            for (int a = -r - 1; a <= r + 1; a++) {
                for (int b = -r - 1; b <= r + 1; b++) {
                    double d = Math.sqrt(a * a + b * b);
                    int bx = x + out.getStepX() * w + side.getStepX() * a, bz = z + out.getStepZ() * w + side.getStepZ() * a;
                    if (Math.abs(d - r) < 0.55) {
                        if (hash(a, b, w, 37) < 0.05) continue;
                        put(bx, hubY + b, bz, hash(a, b, w, 38) < 0.3 ? Blocks.RED_TERRACOTTA : Blocks.WHITE_TERRACOTTA);
                    } else if (d < r) {
                        double angle = Math.atan2(b, a);
                        double spoke = angle / (Math.PI / 8);
                        if (Math.abs(spoke - Math.round(spoke)) * d < 0.45) put(bx, hubY + b, bz, Blocks.IRON_BARS);
                    }
                }
            }
        }
        for (int i = 0; i < 16; i++) {
            if (hash(i, 9, 0, 39) < 0.12) continue;
            double angle = i * Math.PI / 8;
            int a = (int) Math.round(Math.cos(angle) * r), b = (int) Math.round(Math.sin(angle) * r);
            for (int da = 0; da <= 1; da++) {
                for (int w = -1; w <= 1; w++) {
                    int bx = x + out.getStepX() * w + side.getStepX() * (a + da);
                    int bz = z + out.getStepZ() * w + side.getStepZ() * (a + da);
                    put(bx, hubY + b - 1, bz, Blocks.YELLOW_CONCRETE);
                    put(bx, hubY + b - 2, bz, w == 0 ? Blocks.YELLOW_STAINED_GLASS_PANE : Blocks.YELLOW_CONCRETE);
                    put(bx, hubY + b - 3, bz, Blocks.YELLOW_TERRACOTTA);
                }
            }
        }
    }

    private void sign() {
        Direction faces = Direction.from2DDataValue(facing);
        Direction across = faces.getClockWise();
        String[] art = {
                "YBYBY",
                "BBYBB",
                "YYBYY",
                "YYBYY",
                "YBBBY"};
        boolean tilted = hash(0, 0, 0, 40) < 0.4;
        for (int p = -2; p <= 2; p += 4) {
            for (int k = 0; k < 3; k++) put(x + across.getStepX() * p, y + k, z + across.getStepZ() * p, Blocks.ANDESITE_WALL);
        }
        for (int row = 0; row < 5; row++) {
            for (int col = -2; col <= 2; col++) {
                int lean = tilted && row > 2 ? 1 : 0;
                int bx = x + across.getStepX() * col - faces.getStepX() * lean, bz = z + across.getStepZ() * col - faces.getStepZ() * lean;
                if (hash(row, col, 0, 41) < 0.06) continue;
                char c = art[4 - row].charAt(col + 2);
                put(bx, y + 3 + row, bz, c == 'B' ? Blocks.BLACK_CONCRETE : Blocks.YELLOW_CONCRETE);
            }
        }
    }

    private void fence(WorldGenLevel level, BoundingBox chunkBox) {
        Direction along = Direction.from2DDataValue(facing);
        for (int i = 0; i <= size; i++) {
            int bx = x + along.getStepX() * i, bz = z + along.getStepZ() * i;
            if (!chunkBox.isInside(new BlockPos(bx, chunkBox.minY(), bz))) continue;
            int gy = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, bx, bz);
            boolean down = hash(i / 6, 0, 0, 42) < 0.25;
            if (i % 3 == 0) {
                int ph = down ? 1 : 3;
                for (int k = 0; k < ph; k++) put(bx, gy + k, bz, Blocks.ANDESITE_WALL);
            } else if (!down) {
                for (int k = 1; k <= 2; k++) {
                    if (hash(i, k, 0, 43) < 0.15) continue;
                    put(bx, gy + k, bz, hash(i, k, 1, 44) < 0.12 ? Blocks.COBWEB : Blocks.IRON_BARS);
                }
            } else if (hash(i, 0, 2, 45) < 0.5) {
                put(bx, gy, bz, Blocks.COBWEB);
            }
        }
    }

    private void truck() {
        Direction fwd = Direction.from2DDataValue(facing);
        Direction side = fwd.getClockWise();
        for (int i = 0; i < 7; i++) {
            for (int s = -1; s <= 1; s++) {
                int bx = x + fwd.getStepX() * i + side.getStepX() * s, bz = z + fwd.getStepZ() * i + side.getStepZ() * s;
                boolean wheel = Math.abs(s) == 1 && (i == 1 || i == 5);
                put(bx, y, bz, wheel ? Blocks.BLACK_CONCRETE : Blocks.POLISHED_DEEPSLATE);
                double r = hash(i, 0, s, 46);
                Block rust = r < 0.35 ? Blocks.OXIDIZED_COPPER : r < 0.7 ? Blocks.WEATHERED_COPPER : Blocks.EXPOSED_COPPER;
                if (i >= 5) {
                    put(bx, y + 1, bz, rust);
                    put(bx, y + 2, bz, i == 6 ? Blocks.GRAY_STAINED_GLASS_PANE : (s == 0 ? Blocks.AIR : Blocks.GRAY_STAINED_GLASS_PANE));
                    put(bx, y + 3, bz, rust);
                } else {
                    if (Math.abs(s) == 1 || i == 0 || i == 4) put(bx, y + 1, bz, rust);
                    else if (hash(i, 1, s, 47) < 0.6) put(bx, y + 1, bz, Blocks.GRAVEL);
                }
            }
        }
    }

    private void foundation(WorldGenLevel level, BoundingBox chunkBox) {
        Map<Long, Integer> lowest = new HashMap<>();
        for (BlockPos p : blocks.keySet()) {
            long key = (long) p.getX() << 32 | (p.getZ() & 0xFFFFFFFFL);
            lowest.merge(key, p.getY(), Math::min);
        }
        for (Map.Entry<Long, Integer> e : lowest.entrySet()) {
            int bx = (int) (e.getKey() >> 32), bz = (int) (long) e.getKey().intValue();
            if (e.getValue() > y + 3) continue;
            BlockState base = blocks.get(new BlockPos(bx, e.getValue(), bz));
            if (base == null || !base.isSolid() && !(base.getBlock() instanceof WallBlock)) continue;
            for (int k = 1; k <= 12; k++) {
                BlockPos below = new BlockPos(bx, e.getValue() - k, bz);
                if (!chunkBox.isInside(below)) break;
                BlockState there = level.getBlockState(below);
                if (!there.isAir() && !there.canBeReplaced()) break;
                level.setBlock(below, k <= 2 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
            }
        }
    }

    private void connect() {
        for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
            BlockState s = e.getValue();
            BlockPos p = e.getKey();
            if (s.getBlock() instanceof IronBarsBlock) {
                e.setValue(s.setValue(IronBarsBlock.NORTH, joins(p.north()))
                        .setValue(IronBarsBlock.SOUTH, joins(p.south()))
                        .setValue(IronBarsBlock.EAST, joins(p.east()))
                        .setValue(IronBarsBlock.WEST, joins(p.west())));
            } else if (s.getBlock() instanceof WallBlock) {
                e.setValue(s.setValue(WallBlock.NORTH_WALL, joins(p.north()) ? WallSide.LOW : WallSide.NONE)
                        .setValue(WallBlock.SOUTH_WALL, joins(p.south()) ? WallSide.LOW : WallSide.NONE)
                        .setValue(WallBlock.EAST_WALL, joins(p.east()) ? WallSide.LOW : WallSide.NONE)
                        .setValue(WallBlock.WEST_WALL, joins(p.west()) ? WallSide.LOW : WallSide.NONE)
                        .setValue(WallBlock.UP, true));
            }
        }
    }

    private boolean joins(BlockPos p) {
        BlockState s = blocks.get(p);
        if (s == null) return false;
        return s.getBlock() instanceof IronBarsBlock || s.getBlock() instanceof WallBlock || s.isSolid();
    }
}
