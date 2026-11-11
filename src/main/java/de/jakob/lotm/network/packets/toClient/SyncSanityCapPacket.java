package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncSanityCapPacket(float penalty) implements CustomPacketPayload {
    public static final Type<SyncSanityCapPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_sanity_cap"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncSanityCapPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, SyncSanityCapPacket::penalty, SyncSanityCapPacket::new);
    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(SyncSanityCapPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> ClientHandler.handleSanityCapPacket(packet.penalty()));
    }
}