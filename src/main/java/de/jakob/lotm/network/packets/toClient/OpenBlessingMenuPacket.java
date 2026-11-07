package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenBlessingMenuPacket(int kind, int sequence, int casterSequence, int luck) implements CustomPacketPayload {
    public static final Type<OpenBlessingMenuPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_blessing_menu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenBlessingMenuPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.kind());
                buf.writeVarInt(packet.sequence());
                buf.writeVarInt(packet.casterSequence());
                buf.writeVarInt(packet.luck());
            },
            buf -> new OpenBlessingMenuPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenBlessingMenuPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) {
                ClientHandler.openBlessingMenu(packet);
            }
        });
    }
}
