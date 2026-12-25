package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record DodgeStartedPacket(int untargetableTicks, int cooldownTicks) implements CustomPacketPayload {
   public static final Type<DodgeStartedPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "dodge_started"));
   public static final StreamCodec<ByteBuf, DodgeStartedPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, DodgeStartedPacket::untargetableTicks, ByteBufCodecs.VAR_INT, DodgeStartedPacket::cooldownTicks, DodgeStartedPacket::new
   );

   @NotNull
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(DodgeStartedPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientHandler.handleDodgeStarted(packet.untargetableTicks(), packet.cooldownTicks()));
   }
}
