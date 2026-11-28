package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.artifacts.ArtifactForging;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ArtifactForgingResultPacket(float rhythm, float heat) implements CustomPacketPayload {
    public static final Type<ArtifactForgingResultPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "artifact_forging_result"));

    public static final StreamCodec<FriendlyByteBuf, ArtifactForgingResultPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ArtifactForgingResultPacket::rhythm,
            ByteBufCodecs.FLOAT, ArtifactForgingResultPacket::heat,
            ArtifactForgingResultPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ArtifactForgingResultPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ArtifactForging.finish(player, packet.rhythm(), packet.heat());
            }
        });
    }
}
