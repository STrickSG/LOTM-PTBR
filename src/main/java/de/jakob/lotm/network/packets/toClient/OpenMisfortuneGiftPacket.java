package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenMisfortuneGiftPacket(boolean prepare, int bits, boolean together, int cap) implements CustomPacketPayload {
    public static final Type<OpenMisfortuneGiftPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_misfortune_gift"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenMisfortuneGiftPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeBoolean(packet.prepare());
                buf.writeVarInt(packet.bits());
                buf.writeBoolean(packet.together());
                buf.writeVarInt(packet.cap());
            },
            buf -> new OpenMisfortuneGiftPacket(buf.readBoolean(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenMisfortuneGiftPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) {
                ClientHandler.openMisfortuneGift(packet);
            }
        });
    }
}
