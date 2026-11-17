package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.paragon.handler.ArtifactDesigns;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RenameArtifactDesignPacket(int index, String name) implements CustomPacketPayload {
    public static final int MAX_LENGTH = 32;

    public static final Type<RenameArtifactDesignPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "rename_artifact_design"));

    public static final StreamCodec<ByteBuf, RenameArtifactDesignPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RenameArtifactDesignPacket::index,
            ByteBufCodecs.STRING_UTF8, RenameArtifactDesignPacket::name,
            RenameArtifactDesignPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RenameArtifactDesignPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) ArtifactDesigns.rename(player, packet.index(), packet.name());
        });
    }
}
