package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenLightConeWorldPacket(int face, int[] enemy, int[] ally, boolean active, int activeSeconds, int lockSeconds) implements CustomPacketPayload {
    public static final Type<OpenLightConeWorldPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_light_cone_world"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenLightConeWorldPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.face());
                buf.writeVarIntArray(packet.enemy());
                buf.writeVarIntArray(packet.ally());
                buf.writeBoolean(packet.active());
                buf.writeVarInt(packet.activeSeconds());
                buf.writeVarInt(packet.lockSeconds());
            },
            buf -> new OpenLightConeWorldPacket(
                    buf.readVarInt(),
                    buf.readVarIntArray(),
                    buf.readVarIntArray(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readVarInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenLightConeWorldPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) {
                ClientHandler.openLightConeWorld(packet);
            }
        });
    }
}
