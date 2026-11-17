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
import java.util.UUID;

public record OpenConnectionOfFatePacket(List<OpenConnectionOfFatePacket.MarkLine> lines) implements CustomPacketPayload {
    public static final Type<OpenConnectionOfFatePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_connection_of_fate"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenConnectionOfFatePacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.lines().size());
                for (MarkLine line : packet.lines()) line.write(buf);
            },
            buf -> {
                int size = buf.readVarInt();
                List<MarkLine> lines = new ArrayList<>(size);
                for (int i = 0; i < size; i++) lines.add(MarkLine.read(buf));
                return new OpenConnectionOfFatePacket(lines);
            }
    );

    public record MarkLine(UUID markId, UUID holderId, int slot, UUID entityId, String item, String holder, int x, int y, int z, String dimension) {
        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeUUID(markId);
            buf.writeUUID(holderId);
            buf.writeVarInt(slot);
            buf.writeUUID(entityId);
            buf.writeUtf(item);
            buf.writeUtf(holder);
            buf.writeVarInt(x);
            buf.writeVarInt(y);
            buf.writeVarInt(z);
            buf.writeUtf(dimension);
        }

        private static MarkLine read(RegistryFriendlyByteBuf buf) {
            return new MarkLine(buf.readUUID(), buf.readUUID(), buf.readVarInt(), buf.readUUID(), buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenConnectionOfFatePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) ClientHandler.openConnectionOfFate(packet.lines());
        });
    }
}
