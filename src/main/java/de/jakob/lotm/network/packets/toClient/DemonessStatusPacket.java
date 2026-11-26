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

public record DemonessStatusPacket(int entityId, int kind, int ticks, int amount) implements CustomPacketPayload {

    public static final Type<DemonessStatusPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "demoness_status"));

    public static final StreamCodec<FriendlyByteBuf, DemonessStatusPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DemonessStatusPacket::entityId,
            ByteBufCodecs.VAR_INT, DemonessStatusPacket::kind,
            ByteBufCodecs.VAR_INT, DemonessStatusPacket::ticks,
            ByteBufCodecs.VAR_INT, DemonessStatusPacket::amount,
            DemonessStatusPacket::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DemonessStatusPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> DemonessClientState.apply(packet.entityId(), packet.kind(), packet.ticks(), packet.amount()));
    }
}
