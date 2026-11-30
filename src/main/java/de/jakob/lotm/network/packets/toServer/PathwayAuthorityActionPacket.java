package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.PathwayAuthority;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PathwayAuthorityActionPacket(String abilityId, int action) implements CustomPacketPayload {
    public static final Type<PathwayAuthorityActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "pathway_authority_action"));

    public static final StreamCodec<FriendlyByteBuf, PathwayAuthorityActionPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, PathwayAuthorityActionPacket::abilityId,
            ByteBufCodecs.INT, PathwayAuthorityActionPacket::action,
            PathwayAuthorityActionPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PathwayAuthorityActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) PathwayAuthority.act(player, packet.abilityId(), packet.action());
        });
    }
}
