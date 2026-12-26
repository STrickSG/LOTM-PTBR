package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenCalamitiesPacket(List<Boolean> enabled, List<Integer> chances) implements CustomPacketPayload {
   public static final Type<OpenCalamitiesPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_calamities"));
   public static final StreamCodec<FriendlyByteBuf, OpenCalamitiesPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.BOOL.apply(ByteBufCodecs.list()),
      OpenCalamitiesPacket::enabled,
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      OpenCalamitiesPacket::chances,
      OpenCalamitiesPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenCalamitiesPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientHandler.openCalamities(packet.enabled(), packet.chances()));
   }
}
