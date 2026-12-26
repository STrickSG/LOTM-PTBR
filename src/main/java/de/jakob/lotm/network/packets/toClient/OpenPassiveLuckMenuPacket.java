package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenPassiveLuckMenuPacket(boolean dodge, boolean disasters, int fortune, boolean luckOff, int order, int sequence, int dodges) implements CustomPacketPayload {
    public static final Type<OpenPassiveLuckMenuPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_passive_luck_menu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPassiveLuckMenuPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeBoolean(packet.dodge());
                buf.writeBoolean(packet.disasters());
                buf.writeVarInt(packet.fortune());
                buf.writeBoolean(packet.luckOff());
                buf.writeVarInt(packet.order());
                buf.writeVarInt(packet.sequence());
                buf.writeVarInt(packet.dodges());
            },
            buf -> new OpenPassiveLuckMenuPacket(
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenPassiveLuckMenuPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) {
                ClientHandler.openPassiveLuckMenu(packet);
            }
        });
    }
}
