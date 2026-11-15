package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.ConnectionOfFateAbility;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record ConnectionOfFateActionPacket(int action, UUID markId, UUID holderId, int slot, UUID entityId, int amount) implements CustomPacketPayload {
    public static final Type<ConnectionOfFateActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "connection_of_fate_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConnectionOfFateActionPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeVarInt(packet.action());
                buf.writeUUID(packet.markId());
                buf.writeUUID(packet.holderId());
                buf.writeVarInt(packet.slot());
                buf.writeUUID(packet.entityId());
                buf.writeVarInt(packet.amount());
            },
            buf -> new ConnectionOfFateActionPacket(buf.readVarInt(), buf.readUUID(), buf.readUUID(), buf.readVarInt(), buf.readUUID(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ConnectionOfFateActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ConnectionOfFateAbility.act(player, packet.action(), packet.markId(), packet.holderId(), packet.slot(), packet.entityId(), packet.amount());
            }
        });
    }
}
