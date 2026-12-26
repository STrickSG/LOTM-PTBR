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

public record OpenAquaticLifePacket(List<String> designs) implements CustomPacketPayload {
   public static final Type<OpenAquaticLifePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_aquatic_life"));
   public static final StreamCodec<FriendlyByteBuf, OpenAquaticLifePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), OpenAquaticLifePacket::designs, OpenAquaticLifePacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenAquaticLifePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> ClientHandler.openAquaticLife(packet.designs()));
   }
}
