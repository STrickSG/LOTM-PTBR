package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.handlers.FearAuraClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record FearAuraDelayPacket(int delayTicks) implements CustomPacketPayload {
    public static final Type<FearAuraDelayPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "fear_aura_delay"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FearAuraDelayPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, FearAuraDelayPacket::delayTicks, FearAuraDelayPacket::new);
    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {return TYPE;}
    public static void handle(FearAuraDelayPacket packet, IPayloadContext context) {context.enqueueWork(() -> FearAuraClientHandler.setDelay(packet.delayTicks()));}
}