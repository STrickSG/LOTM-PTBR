package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenDefinitionScreenPacket(CompoundTag data) implements CustomPacketPayload {
   public static final Type<OpenDefinitionScreenPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_definition_screen"));
   public static final StreamCodec<FriendlyByteBuf, OpenDefinitionScreenPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.COMPOUND_TAG, OpenDefinitionScreenPacket::data, OpenDefinitionScreenPacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenDefinitionScreenPacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientHandler.openDefinitionScreen(packet.data());
         }
      });
   }
}
