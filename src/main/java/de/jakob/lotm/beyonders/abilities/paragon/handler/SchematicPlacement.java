package de.jakob.lotm.beyonders.abilities.paragon.handler;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record SchematicPlacement(String dimension, BlockPos anchor, int rotation, boolean mirror) {
    public static final Codec<SchematicPlacement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(SchematicPlacement::dimension),
            BlockPos.CODEC.fieldOf("anchor").forGetter(SchematicPlacement::anchor),
            Codec.INT.fieldOf("rotation").forGetter(SchematicPlacement::rotation),
            Codec.BOOL.fieldOf("mirror").forGetter(SchematicPlacement::mirror)
    ).apply(instance, SchematicPlacement::new));

    public static final StreamCodec<ByteBuf, SchematicPlacement> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SchematicPlacement::dimension,
            BlockPos.STREAM_CODEC, SchematicPlacement::anchor,
            ByteBufCodecs.VAR_INT, SchematicPlacement::rotation,
            ByteBufCodecs.BOOL, SchematicPlacement::mirror,
            SchematicPlacement::new
    );

    public SchematicPlacement withAnchor(BlockPos anchor) {
        return new SchematicPlacement(dimension, anchor, rotation, mirror);
    }

    public SchematicPlacement rotated(int turns) {
        return new SchematicPlacement(dimension, anchor, (rotation + turns) & 3, mirror);
    }

    public SchematicPlacement mirrored() {
        return new SchematicPlacement(dimension, anchor, rotation, !mirror);
    }
}
