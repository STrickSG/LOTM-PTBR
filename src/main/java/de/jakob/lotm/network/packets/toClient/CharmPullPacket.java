package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CharmPullPacket(int entityId, float strength, boolean lock) implements CustomPacketPayload {
    public static final Type<CharmPullPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "charm_pull"));

    public static final StreamCodec<FriendlyByteBuf, CharmPullPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CharmPullPacket::entityId,
            ByteBufCodecs.FLOAT, CharmPullPacket::strength,
            ByteBufCodecs.BOOL, CharmPullPacket::lock,
            CharmPullPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CharmPullPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) ClientHandler.charmPull(packet.entityId(), packet.strength(), packet.lock());
        });
    }
}
