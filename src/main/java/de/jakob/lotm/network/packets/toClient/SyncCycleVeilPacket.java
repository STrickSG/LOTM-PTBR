package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SyncCycleVeilPacket(List<Double> packed, List<Integer> members) implements CustomPacketPayload {
    public static final Type<SyncCycleVeilPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_cycle_veil"));

    public static final StreamCodec<ByteBuf, SyncCycleVeilPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeInt(packet.packed().size());
                for (double value : packet.packed()) buf.writeDouble(value);
                buf.writeInt(packet.members().size());
                for (int id : packet.members()) buf.writeInt(id);
            },
            buf -> {
                int count = buf.readInt();
                ArrayList<Double> packed = new ArrayList<>(count);
                for (int i = 0; i < count; i++) packed.add(buf.readDouble());
                int memberCount = buf.readInt();
                ArrayList<Integer> members = new ArrayList<>(memberCount);
                for (int i = 0; i < memberCount; i++) members.add(buf.readInt());
                return new SyncCycleVeilPacket(packed, members);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncCycleVeilPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) ClientHandler.setCycleSpheres(packet.packed(), packet.members());
        });
    }
}
