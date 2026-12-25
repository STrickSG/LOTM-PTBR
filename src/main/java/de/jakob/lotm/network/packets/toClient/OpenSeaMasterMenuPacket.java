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

public record OpenSeaMasterMenuPacket(int mode, List<String> ids, List<String> labels, List<String> extras) implements CustomPacketPayload {
   public static final Type<OpenSeaMasterMenuPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_sea_master_menu"));
   public static final StreamCodec<FriendlyByteBuf, OpenSeaMasterMenuPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      OpenSeaMasterMenuPacket::mode,
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
      OpenSeaMasterMenuPacket::ids,
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
      OpenSeaMasterMenuPacket::labels,
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
      OpenSeaMasterMenuPacket::extras,
      OpenSeaMasterMenuPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenSeaMasterMenuPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().getReceptionSide().isClient()) {
            ClientHandler.openSeaMasterMenu(packet.mode(), packet.ids(), packet.labels(), packet.extras());
         }
      });
   }
}
