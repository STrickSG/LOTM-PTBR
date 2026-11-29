package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenArtifactForgingPacket(long seed, float threshold) implements CustomPacketPayload {
    public static final Type<OpenArtifactForgingPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_artifact_forging"));

    public static final StreamCodec<FriendlyByteBuf, OpenArtifactForgingPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, OpenArtifactForgingPacket::seed,
            ByteBufCodecs.FLOAT, OpenArtifactForgingPacket::threshold,
            OpenArtifactForgingPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenArtifactForgingPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) {
                ClientHandler.openArtifactForging(packet.seed(), packet.threshold());
            }
        });
    }
}
