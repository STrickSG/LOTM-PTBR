package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record OpenFateKeeperPacket(List<String> lines) implements CustomPacketPayload {
    public static final Type<OpenFateKeeperPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_fate_keeper"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenFateKeeperPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.lines().size());
                for (String line : packet.lines()) buf.writeUtf(line);
            },
            buf -> {
                int size = buf.readVarInt();
                List<String> lines = new ArrayList<>();
                for (int i = 0; i < size; i++) lines.add(buf.readUtf());
                return new OpenFateKeeperPacket(lines);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenFateKeeperPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) {
                ClientHandler.openFateKeeper(packet.lines());
            }
        });
    }
}
