package de.jakob.lotm.network.packets.toClient;

import de.jakob.lotm.network.packets.handlers.ClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenMatterCreationPacket() implements CustomPacketPayload {
   public static final Type<OpenMatterCreationPacket> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("lotmcraft", "open_matter_creation"));
   public static final StreamCodec<FriendlyByteBuf, OpenMatterCreationPacket> STREAM_CODEC = StreamCodec.unit(new OpenMatterCreationPacket());

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public static void handle(OpenMatterCreationPacket packet, IPayloadContext context) {
      context.enqueueWork(ClientHandler::openMatterCreation);
   }
}
