package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenRhythmGamePacket(int notes) implements CustomPacketPayload {
   public static final Type<OpenRhythmGamePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_rhythm_game"));
   public static final StreamCodec<FriendlyByteBuf, OpenRhythmGamePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, OpenRhythmGamePacket::notes, OpenRhythmGamePacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenRhythmGamePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().getReceptionSide().isClient()) {
            ClientHandler.openRhythmGame(packet.notes());
         }
      });
   }
}
