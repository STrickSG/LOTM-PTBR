package de.jakob.lotm.beyonders.abilities.paragon.handler;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public final class SchematicData {
    public static final Codec<SchematicData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("palette").forGetter(SchematicData::palette),
            Codec.INT.fieldOf("sx").forGetter(SchematicData::sizeX),
            Codec.INT.fieldOf("sy").forGetter(SchematicData::sizeY),
            Codec.INT.fieldOf("sz").forGetter(SchematicData::sizeZ),
            Codec.INT_STREAM.xmap(IntStream::toArray, Arrays::stream).fieldOf("runs").forGetter(SchematicData::runs)
    ).apply(instance, (palette, sx, sy, sz, runs) -> new SchematicData(palette, sx, sy, sz, decode(runs, sx * sy * sz))));

    public static final StreamCodec<FriendlyByteBuf, SchematicData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                buf.writeCollection(data.palette, FriendlyByteBuf::writeUtf);
                buf.writeVarInt(data.sizeX);
                buf.writeVarInt(data.sizeY);
                buf.writeVarInt(data.sizeZ);
                buf.writeVarIntArray(data.runs());
            },
            buf -> {
                List<String> palette = buf.readList(FriendlyByteBuf::readUtf);
                int sx = buf.readVarInt();
                int sy = buf.readVarInt();
                int sz = buf.readVarInt();
                return new SchematicData(palette, sx, sy, sz, decode(buf.readVarIntArray(), sx * sy * sz));
            });

    private final List<String> palette;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private final int[] blocks;
    private BlockState[] states;
    private Map<Item, Integer> materials;
    private int[] filled;

    public SchematicData(List<String> palette, int sizeX, int sizeY, int sizeZ, int[] blocks) {
        this.palette = List.copyOf(palette);
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.blocks = blocks;
    }

    private static int[] decode(int[] runs, int volume) {
        int[] blocks = new int[volume];
        int index = 0;
        for (int i = 0; i + 1 < runs.length && index < volume; i += 2) {
            int end = Math.min(volume, index + runs[i + 1]);
            Arrays.fill(blocks, index, end, runs[i]);
            index = end;
        }
        return blocks;
    }

    private int[] runs() {
        List<Integer> runs = new ArrayList<>();
        int i = 0;
        while (i < blocks.length) {
            int value = blocks[i];
            int start = i;
            while (i < blocks.length && blocks[i] == value) i++;
            runs.add(value);
            runs.add(i - start);
        }
        return runs.stream().mapToInt(Integer::intValue).toArray();
    }

    public static String encode(BlockState state) {
        return BlockStateParser.serialize(state);
    }

    public static BlockState decode(String encoded) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), encoded, false).blockState();
        } catch (Exception e) {
            return Blocks.AIR.defaultBlockState();
        }
    }

    public List<String> palette() {
        return palette;
    }

    public int sizeX() {
        return sizeX;
    }

    public int sizeY() {
        return sizeY;
    }

    public int sizeZ() {
        return sizeZ;
    }

    public int index(int x, int y, int z) {
        return (y * sizeZ + z) * sizeX + x;
    }

    public BlockPos local(int index) {
        int x = index % sizeX;
        int z = (index / sizeX) % sizeZ;
        int y = index / (sizeX * sizeZ);
        return new BlockPos(x, y, z);
    }

    public BlockState state(int index) {
        if (states == null) {
            states = new BlockState[palette.size()];
            for (int i = 0; i < palette.size(); i++) states[i] = decode(palette.get(i));
        }
        return states[blocks[index]];
    }

    public int[] filled() {
        if (filled == null) {
            filled = IntStream.range(0, blocks.length).filter(i -> blocks[i] != 0 && !state(i).isAir()).toArray();
        }
        return filled;
    }

    public int blockCount() {
        return filled().length;
    }

    public Map<Item, Integer> materials() {
        if (materials == null) {
            Map<Item, Integer> counts = new LinkedHashMap<>();
            for (int i : filled()) {
                ItemStack cost = cost(state(i));
                if (cost != null && !cost.isEmpty()) counts.merge(cost.getItem(), cost.getCount(), Integer::sum);
            }
            List<Map.Entry<Item, Integer>> sorted = new ArrayList<>(counts.entrySet());
            sorted.sort((a, b) -> b.getValue() - a.getValue());
            materials = new LinkedHashMap<>();
            for (Map.Entry<Item, Integer> entry : sorted) materials.put(entry.getKey(), entry.getValue());
        }
        return materials;
    }

    public static ItemStack cost(BlockState state) {
        FluidState fluid = state.getFluidState();
        if (state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.LAVA) {
            if (!fluid.isSource()) return null;
            return new ItemStack(fluid.getType() == Fluids.WATER ? Items.WATER_BUCKET : Items.LAVA_BUCKET);
        }
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            return ItemStack.EMPTY;
        }
        if (state.hasProperty(BlockStateProperties.BED_PART) && state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD) {
            return ItemStack.EMPTY;
        }
        Item item = state.getBlock().asItem();
        if (item == Items.AIR) return null;
        int count = 1;
        if (state.hasProperty(BlockStateProperties.SLAB_TYPE) && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE) count = 2;
        if (state.hasProperty(BlockStateProperties.CANDLES)) count = state.getValue(BlockStateProperties.CANDLES);
        if (state.hasProperty(BlockStateProperties.PICKLES)) count = state.getValue(BlockStateProperties.PICKLES);
        if (state.hasProperty(BlockStateProperties.LAYERS) && state.is(Blocks.SNOW)) count = state.getValue(BlockStateProperties.LAYERS);
        return new ItemStack(item, count);
    }

    public BlockPos world(int index, SchematicPlacement placement) {
        return StructureTemplate.transform(local(index), placement.mirror() ? Mirror.FRONT_BACK : Mirror.NONE,
                Rotation.values()[placement.rotation() & 3], BlockPos.ZERO).offset(placement.anchor());
    }

    public BlockState worldState(int index, SchematicPlacement placement) {
        BlockState state = state(index);
        if (placement.mirror()) state = state.mirror(Mirror.FRONT_BACK);
        return state.rotate(Rotation.values()[placement.rotation() & 3]);
    }

    public BlockPos[] bounds(SchematicPlacement placement) {
        Mirror mirror = placement.mirror() ? Mirror.FRONT_BACK : Mirror.NONE;
        Rotation rotation = Rotation.values()[placement.rotation() & 3];
        BlockPos a = StructureTemplate.transform(BlockPos.ZERO, mirror, rotation, BlockPos.ZERO).offset(placement.anchor());
        BlockPos b = StructureTemplate.transform(new BlockPos(sizeX - 1, sizeY - 1, sizeZ - 1), mirror, rotation, BlockPos.ZERO).offset(placement.anchor());
        return new BlockPos[]{BlockPos.min(a, b), BlockPos.max(a, b)};
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof SchematicData data && sizeX == data.sizeX && sizeY == data.sizeY && sizeZ == data.sizeZ
                && palette.equals(data.palette) && Arrays.equals(blocks, data.blocks);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * palette.hashCode() + sizeX * 961 + sizeY * 31 + sizeZ) + Arrays.hashCode(blocks);
    }
}
