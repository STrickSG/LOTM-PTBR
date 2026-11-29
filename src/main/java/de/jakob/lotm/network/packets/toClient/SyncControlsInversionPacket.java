package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.ClientCorruptionCache;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncControlsInversionPacket(int durationTicks) implements CustomPacketPayload {

    public static final Type<SyncControlsInversionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "sync_controls_inversion"));
    public static final StreamCodec<ByteBuf, SyncControlsInversionPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SyncControlsInversionPacket::durationTicks, SyncControlsInversionPacket::new);
    @Override
    public Type<? extends CustomPacketPayload> type() {return TYPE;}
    public static void handle(SyncControlsInversionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) ClientCorruptionCache.invertControlsFor(packet.durationTicks());
        });
    }
}