package de.jakob.lotm.dimension.forsaken_land.worldgen;

import de.jakob.lotm.dimension.forsaken_land.ForsakenLandRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import static de.jakob.lotm.dimension.forsaken_land.worldgen.CityOfSilverStructure.*;

/**
 * Shapes the land for the City of Silver before its tiles are placed: a solid foundation under the whole city,
 * hills cut away above the streets, and an embankment that slopes from the city walls back down (or up) to the moor.
 * Must be the first piece of the structure so it runs before the tiles in every chunk.
 */
public class CityOfSilverFoundationPiece extends StructurePiece {

    private static final int DEPTH = 40;

    private final BlockPos origin;
    private final int street;

    public CityOfSilverFoundationPiece(BlockPos origin, int street) {
        super(ForsakenLandRegistries.CITY_OF_SILVER_FOUNDATION.get(), 0, new BoundingBox(
                origin.getX() - MARGIN, street - DEPTH, origin.getZ() - MARGIN,
                origin.getX() + SIZE - 1 + MARGIN, street + 24, origin.getZ() + SIZE - 1 + MARGIN));
        this.origin = origin;
        this.street = street;
    }

    public CityOfSilverFoundationPiece(CompoundTag tag) {
        super(ForsakenLandRegistries.CITY_OF_SILVER_FOUNDATION.get(), tag);
        this.origin = new BlockPos(tag.getInt("OX"), tag.getInt("OY"), tag.getInt("OZ"));
        this.street = tag.getInt("Street");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("OX", origin.getX());
        tag.putInt("OY", origin.getY());
        tag.putInt("OZ", origin.getZ());
        tag.putInt("Street", street);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int templateBottom = street - STREET_LAYER;
        int minY = level.getMinBuildHeight();
        boolean worldgen = level instanceof WorldGenRegion;
        Heightmap.Types floorType = worldgen ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.OCEAN_FLOOR;
        Heightmap.Types surfaceType = worldgen ? Heightmap.Types.WORLD_SURFACE_WG : Heightmap.Types.WORLD_SURFACE;

        for (int x = Math.max(chunkBox.minX(), boundingBox.minX()); x <= Math.min(chunkBox.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(chunkBox.minZ(), boundingBox.minZ()); z <= Math.min(chunkBox.maxZ(), boundingBox.maxZ()); z++) {
                int lx = x - origin.getX(), lz = z - origin.getZ();
                int outside = Math.max(Math.max(-lx, lx - (SIZE - 1)), Math.max(-lz, lz - (SIZE - 1)));
                int top = level.getHeight(floorType, x, z) - 1;
                int surface = level.getHeight(surfaceType, x, z) - 1;

                if (outside <= 0) {
                    // under the city: solid rock up to the template, nothing natural above the streets
                    for (int y = Math.max(top + 1, templateBottom - DEPTH); y < templateBottom; y++) {
                        set(level, pos.set(x, y, z), foundation(x, y, z));
                    }
                    for (int y = Math.max(templateBottom, minY); y < street; y++) {
                        set(level, pos.set(x, y, z), foundation(x, y, z));
                    }
                    for (int y = street + 1; y <= Math.max(top, surface); y++) {
                        set(level, pos.set(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                    continue;
                }

                if (surface > top) continue; // leave lakes and rivers around the city alone
                float t = outside / (float) MARGIN;
                t = t * t * (3f - 2f * t);
                int target = Math.round(Mth.lerp(t, street, top));
                if (top < target) {
                    for (int y = Math.max(top + 1, minY); y < target; y++) set(level, pos.set(x, y, z), Blocks.DIRT.defaultBlockState());
                    set(level, pos.set(x, target, z), moor(x, z));
                } else if (top > target) {
                    for (int y = target + 1; y <= top; y++) set(level, pos.set(x, y, z), Blocks.AIR.defaultBlockState());
                    set(level, pos.set(x, target, z), moor(x, z));
                }
            }
        }
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    private static BlockState foundation(int x, int y, int z) {
        int h = Mth.abs((x * 73856093) ^ (y * 19349663) ^ (z * 83492791)) % 10;
        return h < 6 ? Blocks.DEEPSLATE.defaultBlockState() : h < 9 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState()
                : Blocks.TUFF.defaultBlockState();
    }

    private static BlockState moor(int x, int z) {
        int h = Mth.abs((x * 73856093) ^ (z * 83492791)) % 10;
        return h < 6 ? Blocks.GRASS_BLOCK.defaultBlockState() : h < 9 ? Blocks.COARSE_DIRT.defaultBlockState()
                : Blocks.MOSS_BLOCK.defaultBlockState();
    }
}
