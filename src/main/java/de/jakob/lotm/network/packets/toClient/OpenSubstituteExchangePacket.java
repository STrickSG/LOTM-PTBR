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

public record OpenSubstituteExchangePacket(CompoundTag data) implements CustomPacketPayload {
   public static final Type<OpenSubstituteExchangePacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_substitute_exchange"));
   public static final StreamCodec<FriendlyByteBuf, OpenSubstituteExchangePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.COMPOUND_TAG, OpenSubstituteExchangePacket::data, OpenSubstituteExchangePacket::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenSubstituteExchangePacket packet, IPayloadContext context) {
      context.enqueueWork(() -> {
         if (context.flow().isClientbound()) {
            ClientHandler.openSubstituteExchangeScreen(packet.data());
         }
      });
   }
}
