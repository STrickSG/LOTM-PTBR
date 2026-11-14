package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.rendering.hanged_man.HangedManSenseOverlay;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record HangedManSensePayload(List<Mark> marks, int duration) implements CustomPacketPayload {

    public static final int KIND_AURA = 0;
    public static final int KIND_PRESENCE = 1;

    public record Mark(int entityId, int kind, int sequence) {
        public static final StreamCodec<ByteBuf, Mark> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Mark::entityId,
                ByteBufCodecs.VAR_INT, Mark::kind,
                ByteBufCodecs.VAR_INT, Mark::sequence,
                Mark::new);
    }

    public static final CustomPacketPayload.Type<HangedManSensePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hanged_man_sense"));

    public static final StreamCodec<ByteBuf, HangedManSensePayload> STREAM_CODEC = StreamCodec.composite(
            Mark.STREAM_CODEC.apply(ByteBufCodecs.list()), HangedManSensePayload::marks,
            ByteBufCodecs.VAR_INT, HangedManSensePayload::duration,
            HangedManSensePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HangedManSensePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> HangedManSenseOverlay.receive(payload.marks(), payload.duration()));
    }
}
