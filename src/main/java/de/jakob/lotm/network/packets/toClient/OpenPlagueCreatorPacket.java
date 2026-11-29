package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.rendering.demoness.DemonessClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record OpenPlagueCreatorPacket(int budget, int slotsLeft, boolean wounds) implements CustomPacketPayload {

    public static final Type<OpenPlagueCreatorPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "open_plague_creator"));

    public static final StreamCodec<FriendlyByteBuf, OpenPlagueCreatorPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenPlagueCreatorPacket::budget,
            ByteBufCodecs.VAR_INT, OpenPlagueCreatorPacket::slotsLeft,
            ByteBufCodecs.BOOL, OpenPlagueCreatorPacket::wounds,
            OpenPlagueCreatorPacket::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenPlagueCreatorPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> DemonessClientState.openPlagueCreator(packet.budget(), packet.slotsLeft(), packet.wounds()));
    }
}
