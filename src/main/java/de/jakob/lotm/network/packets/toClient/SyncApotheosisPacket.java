package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncApotheosisPacket(int entityId, int ticks, int total, String pathway, String name, int state,
                                   double anchorX, double anchorY, double anchorZ) implements CustomPacketPayload {

    public static final Type<SyncApotheosisPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_apotheosis"));

    public static final StreamCodec<FriendlyByteBuf, SyncApotheosisPacket> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId());
                buf.writeVarInt(p.ticks());
                buf.writeVarInt(p.total());
                buf.writeUtf(p.pathway());
                buf.writeUtf(p.name());
                buf.writeVarInt(p.state());
                buf.writeDouble(p.anchorX());
                buf.writeDouble(p.anchorY());
                buf.writeDouble(p.anchorZ());
            },
            buf -> new SyncApotheosisPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(), buf.readUtf(),
                    buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncApotheosisPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) {
                ClientHandler.handleApotheosisPacket(packet);
            }
        });
    }
}
