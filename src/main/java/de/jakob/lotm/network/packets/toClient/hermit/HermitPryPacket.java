package de.jakob.lotm.network.packets.toClient.hermit;

import de.jakob.lotm.LOTMCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record HermitPryPacket(int entityId, byte emotion, int aura, byte flags) implements CustomPacketPayload {

    public static final Type<HermitPryPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hermit_pry"));

    public static final StreamCodec<ByteBuf, HermitPryPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HermitPryPacket::entityId,
            ByteBufCodecs.BYTE, HermitPryPacket::emotion,
            ByteBufCodecs.INT, HermitPryPacket::aura,
            ByteBufCodecs.BYTE, HermitPryPacket::flags,
            HermitPryPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HermitPryPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) de.jakob.lotm.rendering.hermit.HermitClient.onPry(packet);
        });
    }
}
