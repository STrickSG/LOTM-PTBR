package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.util.data.ClientEyeOfOrderCache;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record EyeOfOrderGlowPacket(List<Integer> entityIds, List<Integer> colors) implements CustomPacketPayload {

    public static final Type<EyeOfOrderGlowPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "eye_of_order_glow"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EyeOfOrderGlowPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), EyeOfOrderGlowPacket::entityIds,
                    ByteBufCodecs.INT.apply(ByteBufCodecs.list()), EyeOfOrderGlowPacket::colors,
                    EyeOfOrderGlowPacket::new
            );

    public static EyeOfOrderGlowPacket off() {
        return new EyeOfOrderGlowPacket(List.of(), List.of());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EyeOfOrderGlowPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> ClientEyeOfOrderCache.update(packet.entityIds(), packet.colors()));
    }
}
