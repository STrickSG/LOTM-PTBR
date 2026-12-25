package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.artifacts.ArtifactForging;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ArtifactForgingResultPacket(int[] hits, int[] strikes) implements CustomPacketPayload {
    public static final Type<ArtifactForgingResultPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "artifact_forging_result"));

    public static final StreamCodec<FriendlyByteBuf, ArtifactForgingResultPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                write(buf, packet.hits());
                write(buf, packet.strikes());
            },
            buf -> new ArtifactForgingResultPacket(read(buf), read(buf))
    );

    private static void write(FriendlyByteBuf buf, int[] values) {
        buf.writeVarInt(values.length);
        for (int value : values) buf.writeInt(value);
    }

    private static int[] read(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > 16) throw new DecoderException("Too many forging values: " + count);
        int[] values = new int[count];
        for (int i = 0; i < count; i++) values[i] = buf.readInt();
        return values;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ArtifactForgingResultPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ArtifactForging.finish(player, packet.hits(), packet.strikes());
            }
        });
    }
}
