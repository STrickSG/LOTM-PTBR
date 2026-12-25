package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.beyonders.acting.method.client.TroubleMarkerRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TroubleMarkerPacket(int entityId, int markerType) implements CustomPacketPayload {
   public static final Type<TroubleMarkerPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "trouble_marker"));
   public static final StreamCodec<FriendlyByteBuf, TroubleMarkerPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, TroubleMarkerPacket::entityId, ByteBufCodecs.VAR_INT, TroubleMarkerPacket::markerType, TroubleMarkerPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(TroubleMarkerPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> TroubleMarkerRenderer.set(packet.entityId(), packet.markerType()));
   }
}
