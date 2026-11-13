package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DarknessSwordSurgeVisualPayload(int entityId, int phase) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DarknessSwordSurgeVisualPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "darkness_sword_surge_visual"));

    public static final StreamCodec<ByteBuf, DarknessSwordSurgeVisualPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DarknessSwordSurgeVisualPayload::entityId,
            ByteBufCodecs.VAR_INT, DarknessSwordSurgeVisualPayload::phase,
            DarknessSwordSurgeVisualPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DarknessSwordSurgeVisualPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHandler.handleDarknessSwordSurge(payload.entityId(), payload.phase()));
    }
}
