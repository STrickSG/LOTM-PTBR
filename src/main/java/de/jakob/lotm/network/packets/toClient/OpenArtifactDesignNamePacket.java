package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenArtifactDesignNamePacket(int index, String name) implements CustomPacketPayload {
    public static final Type<OpenArtifactDesignNamePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_artifact_design_name"));

    public static final StreamCodec<ByteBuf, OpenArtifactDesignNamePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenArtifactDesignNamePacket::index,
            ByteBufCodecs.STRING_UTF8, OpenArtifactDesignNamePacket::name,
            OpenArtifactDesignNamePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenArtifactDesignNamePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().getReceptionSide().isClient()) ClientHandler.openArtifactDesignNameScreen(packet.index(), packet.name());
        });
    }
}
