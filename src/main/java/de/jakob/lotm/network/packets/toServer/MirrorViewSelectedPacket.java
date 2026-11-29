package de.jakob.lotm.network.packets.toServer;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.demoness.MirrorEyesAbility;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MirrorViewSelectedPacket(int index) implements CustomPacketPayload {
    public static final Type<MirrorViewSelectedPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "mirror_view_selected"));

    public static final StreamCodec<FriendlyByteBuf, MirrorViewSelectedPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MirrorViewSelectedPacket::index,
            MirrorViewSelectedPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MirrorViewSelectedPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) MirrorEyesAbility.view(player, packet.index());
        });
    }
}
