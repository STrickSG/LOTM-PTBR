package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.rendering.ascension.AscensionClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AscensionVisualPacket(int entityId, String pathway, int sequence, int duration, int phase) implements CustomPacketPayload {

    public static final int START = 0;
    public static final int SUCCESS = 1;
    public static final int FAILURE = 2;
    public static final int CANCEL = 3;

    public static final Type<AscensionVisualPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "ascension_visual"));

    public static final StreamCodec<ByteBuf, AscensionVisualPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AscensionVisualPacket::entityId,
            ByteBufCodecs.STRING_UTF8, AscensionVisualPacket::pathway,
            ByteBufCodecs.VAR_INT, AscensionVisualPacket::sequence,
            ByteBufCodecs.VAR_INT, AscensionVisualPacket::duration,
            ByteBufCodecs.VAR_INT, AscensionVisualPacket::phase,
            AscensionVisualPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AscensionVisualPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> AscensionClient.handle(packet));
    }
}
